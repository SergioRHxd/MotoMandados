// Worker de Cloudflare: avisa al repartidor de cambios en sus pedidos
// y permite al admin cambiarle la contraseña.
// Secreto requerido: SERVICE_ACCOUNT (JSON de la cuenta de servicio de Firebase).

const JWKS = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
const ALCANCES =
  "https://www.googleapis.com/auth/datastore https://www.googleapis.com/auth/firebase.messaging " +
  "https://www.googleapis.com/auth/identitytoolkit";

let jwks = null;
let acceso = null;

const aBytes = (b64u) =>
  Uint8Array.from(atob(b64u.replace(/-/g, "+").replace(/_/g, "/")), (c) => c.charCodeAt(0));

const aB64u = (datos) => {
  const bytes = datos instanceof ArrayBuffer ? new Uint8Array(datos) : datos;
  let texto = "";
  for (const b of bytes) texto += String.fromCharCode(b);
  return btoa(texto).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
};

const json = (datos, status = 200) =>
  new Response(JSON.stringify(datos), { status, headers: { "Content-Type": "application/json" } });

// Verifica el token de sesión de Firebase y devuelve el uid
async function verificarSesion(cabecera, proyecto) {
  const token = (cabecera || "").replace(/^Bearer /, "");
  const [h, p, f] = token.split(".");
  if (!h || !p || !f) throw new Error("token");
  const cabeza = JSON.parse(new TextDecoder().decode(aBytes(h)));
  const datos = JSON.parse(new TextDecoder().decode(aBytes(p)));

  if (!jwks || jwks.expira < Date.now()) {
    const r = await fetch(JWKS);
    jwks = { llaves: (await r.json()).keys, expira: Date.now() + 3600_000 };
  }
  const jwk = jwks.llaves.find((k) => k.kid === cabeza.kid);
  if (!jwk || cabeza.alg !== "RS256") throw new Error("llave");
  const llave = await crypto.subtle.importKey(
    "jwk", jwk, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]
  );
  const valido = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5", llave, aBytes(f), new TextEncoder().encode(`${h}.${p}`)
  );
  const ahora = Math.floor(Date.now() / 1000);
  if (!valido || datos.aud !== proyecto || datos.iss !== `https://securetoken.google.com/${proyecto}`
      || datos.exp < ahora || !datos.sub) throw new Error("sesion");
  return datos.sub;
}

// Token de acceso de la cuenta de servicio (se reutiliza hasta que expira)
async function tokenDeServicio(cuenta) {
  if (acceso && acceso.expira > Date.now() + 60_000) return acceso.valor;
  const ahora = Math.floor(Date.now() / 1000);
  const enc = (o) => aB64u(new TextEncoder().encode(JSON.stringify(o)));
  const cuerpo = `${enc({ alg: "RS256", typ: "JWT" })}.${enc({
    iss: cuenta.client_email, scope: ALCANCES, aud: "https://oauth2.googleapis.com/token",
    iat: ahora, exp: ahora + 3600,
  })}`;
  const pem = cuenta.private_key.replace(/-----[^-]+-----/g, "").replace(/\s/g, "");
  const llave = await crypto.subtle.importKey(
    "pkcs8", Uint8Array.from(atob(pem), (c) => c.charCodeAt(0)),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]
  );
  const firma = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", llave, new TextEncoder().encode(cuerpo));
  const r = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: `${cuerpo}.${aB64u(firma)}`,
    }),
  });
  const datos = await r.json();
  if (!datos.access_token) throw new Error("oauth");
  acceso = { valor: datos.access_token, expira: Date.now() + datos.expires_in * 1000 };
  return acceso.valor;
}

async function leerDoc(proyecto, token, ruta) {
  const r = await fetch(
    `https://firestore.googleapis.com/v1/projects/${proyecto}/databases/(default)/documents/${ruta}`,
    { headers: { Authorization: `Bearer ${token}` } }
  );
  return r.ok ? r.json() : null;
}

const campo = (doc, nombre) => {
  const v = doc?.fields?.[nombre];
  return v ? Object.values(v)[0] : undefined;
};

// Envía la notificación al teléfono del repartidor
async function notificar(proyecto, token, repartidorId, titulo, cuerpo, pedidoId) {
  const repartidor = await leerDoc(proyecto, token, `usuarios/${repartidorId}`);
  const destino = campo(repartidor, "fcmToken");
  if (!destino || campo(repartidor, "activo") !== true) return false;
  const r = await fetch(`https://fcm.googleapis.com/v1/projects/${proyecto}/messages:send`, {
    method: "POST",
    headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
    body: JSON.stringify({
      message: {
        token: destino,
        notification: { title: titulo, body: cuerpo },
        data: { pedidoId },
        android: { priority: "HIGH", notification: { channel_id: "pedidos" } },
      },
    }),
  });
  return r.ok;
}

export default {
  async fetch(request, env) {
    if (request.method !== "POST") return json({ error: "método" }, 405);
    try {
      const cuenta = JSON.parse(env.SERVICE_ACCOUNT);
      const proyecto = cuenta.project_id;

      let uid;
      try {
        uid = await verificarSesion(request.headers.get("Authorization"), proyecto);
      } catch {
        return json({ error: "sesión inválida" }, 401);
      }

      const { accion, pedidoId, anteriorId, uid: destinoUid, clave } = await request.json();
      const esId = (v) => /^[A-Za-z0-9]{1,128}$/.test(v || "");

      const token = await tokenDeServicio(cuenta);

      // Solo un admin activo puede disparar avisos
      const quien = await leerDoc(proyecto, token, `usuarios/${uid}`);
      if (campo(quien, "rol") !== "ADMIN" || campo(quien, "activo") !== true) {
        return json({ error: "sin permiso" }, 403);
      }

      // Cambio de contraseña, solo para cuentas de repartidor
      if (accion === "clave") {
        if (!esId(destinoUid) || typeof clave !== "string" || clave.length < 6) {
          return json({ error: "datos" }, 400);
        }
        const cuentaDestino = await leerDoc(proyecto, token, `usuarios/${destinoUid}`);
        if (campo(cuentaDestino, "rol") !== "REPARTIDOR") return json({ error: "sin permiso" }, 403);
        const r = await fetch(
          `https://identitytoolkit.googleapis.com/v1/projects/${proyecto}/accounts:update`,
          {
            method: "POST",
            headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
            body: JSON.stringify({ localId: destinoUid, password: clave }),
          }
        );
        return json({ cambiada: r.ok }, r.ok ? 200 : 502);
      }

      // El destinatario actual y el estado salen del pedido guardado
      if (!esId(pedidoId)) return json({ error: "pedido" }, 400);
      const pedido = await leerDoc(proyecto, token, `pedidos/${pedidoId}`);
      const estado = campo(pedido, "estado");
      const repartidorId = campo(pedido, "repartidorId");
      const cliente = campo(pedido, "cliente") || "Cliente";
      const detalle = `${cliente} · ${campo(pedido, "direccion") || ""}`;
      const enviar = (quienRecibe, titulo, texto) =>
        notificar(proyecto, token, quienRecibe, titulo, texto, pedidoId);

      let enviado = false;
      if (estado === "CANCELADO" && repartidorId) {
        enviado = await enviar(repartidorId, "Pedido cancelado", detalle);
      } else if (estado === "ASIGNADO" && repartidorId) {
        enviado = await enviar(repartidorId, "Nuevo pedido", detalle);
        if (esId(anteriorId) && anteriorId !== repartidorId) {
          await enviar(anteriorId, "Pedido reasignado", `Ya no lleves el de ${cliente}`);
        }
      }
      return json({ enviado });
    } catch (e) {
      return json({ error: "fallo interno" }, 500);
    }
  },
};
