package com.example.motomandados.data.push

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

// Pide al Worker de Cloudflare que avise de cambios en un pedido
class Avisos(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {

    // anteriorId: repartidor que deja de llevar el pedido.
    // Devuelve true si la notificación salió.
    suspend fun pedidoCambiado(pedidoId: String, anteriorId: String? = null): Boolean {
        val datos = JSONObject().put("pedidoId", pedidoId).putOpt("anteriorId", anteriorId)
        return enviar(datos)?.optBoolean("enviado") == true
    }

    // Solo el admin; el Worker cambia la contraseña con la cuenta de servicio
    suspend fun cambiarClave(uid: String, clave: String): Boolean {
        val datos = JSONObject().put("accion", "clave").put("uid", uid).put("clave", clave)
        return enviar(datos)?.optBoolean("cambiada") == true
    }

    private suspend fun enviar(datos: JSONObject): JSONObject? {
        if (URL_AVISOS.isBlank()) return null
        val token = auth.currentUser?.getIdToken(false)?.await()?.token ?: return null
        return withContext(Dispatchers.IO) {
            val conexion = URL(URL_AVISOS).openConnection() as HttpURLConnection
            try {
                conexion.requestMethod = "POST"
                conexion.connectTimeout = 10_000
                conexion.readTimeout = 10_000
                conexion.doOutput = true
                conexion.setRequestProperty("Authorization", "Bearer $token")
                conexion.setRequestProperty("Content-Type", "application/json")
                conexion.outputStream.use { it.write(datos.toString().toByteArray()) }
                val codigo = conexion.responseCode
                val flujo = if (codigo < 400) conexion.inputStream else conexion.errorStream
                val cuerpo = flujo?.bufferedReader()?.use { it.readText() }
                Log.d("Avisos", "Worker respondió $codigo $cuerpo")
                if (codigo < 400 && cuerpo != null) JSONObject(cuerpo) else null
            } finally {
                conexion.disconnect()
            }
        }
    }

    companion object {
        // Dirección del Worker, p. ej. "https://avisos.tu-usuario.workers.dev"
        const val URL_AVISOS = "https://white-heart-b0f0.sergio-rodriguez8447.workers.dev/"
    }
}