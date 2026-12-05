package com.example.motomandados.data.repository

import com.example.motomandados.data.model.ClienteFrecuente
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.Repartidor
import com.example.motomandados.data.model.TipoPedido
import com.example.motomandados.data.model.Turno
import com.example.motomandados.data.model.claveDia
import com.example.motomandados.data.model.idTurno
import com.google.firebase.firestore.DocumentReference
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.Timestamp
import java.util.Date
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

// Las escrituras no se esperan: sin conexión quedan en cola y se envían después
class PedidoRepository(
    private val alFallar: () -> Unit,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val pedidos = db.collection("pedidos")
    private val turnos = db.collection("turnos")

    fun activos(): Flow<List<Pedido>> = observar(
        pedidos.whereIn(
            "estado",
            listOf(
                EstadoPedido.SIN_ASIGNAR.name,
                EstadoPedido.ASIGNADO.name,
                EstadoPedido.EN_CAMINO.name
            )
        )
    ) { it.aPedido() }

    fun deRepartidor(uid: String): Flow<List<Pedido>> =
        observar(pedidos.whereEqualTo("repartidorId", uid)) { it.aPedido() }

    // Entregados que aún no se cobran
    fun porCobrar(): Flow<List<Pedido>> = observar(
        pedidos.whereEqualTo("estado", EstadoPedido.ENTREGADO.name).whereEqualTo("pagado", false)
    ) { it.aPedido() }

    fun creadosEntre(desde: Long, hasta: Long): Flow<List<Pedido>> = entre("creadoEn", desde, hasta)

    fun cobradosEntre(desde: Long, hasta: Long): Flow<List<Pedido>> = entre("cobradoEn", desde, hasta)

    fun entregadosEntre(desde: Long, hasta: Long): Flow<List<Pedido>> = entre("entregadoEn", desde, hasta)

    fun canceladosEntre(desde: Long, hasta: Long): Flow<List<Pedido>> = entre("canceladoEn", desde, hasta)

    // Pedidos que salieron en camino (compra pagada) en el rango
    fun compradosEntre(desde: Long, hasta: Long): Flow<List<Pedido>> = entre("enCaminoEn", desde, hasta)

    // Rango [desde, hasta) sobre un solo campo: no requiere índice compuesto
    private fun entre(campo: String, desde: Long, hasta: Long): Flow<List<Pedido>> = observar(
        pedidos
            .whereGreaterThanOrEqualTo(campo, Timestamp(Date(desde)))
            .whereLessThan(campo, Timestamp(Date(hasta)))
    ) { it.aPedido() }

    fun repartidores(): Flow<List<Repartidor>> = observar(
        db.collection("usuarios").whereEqualTo("rol", "REPARTIDOR")
    ) { doc ->
        if (doc.getBoolean("activo") != true) null
        else Repartidor(doc.id, doc.getString("nombre").orEmpty())
    }

    fun turno(id: String): Flow<Turno?> = callbackFlow {
        val registro = turnos.document(id).addSnapshotListener { doc, error ->
            if (error != null) close(error)
            else trySend(doc?.takeIf { it.exists() }?.aTurno())
        }
        awaitClose { registro.remove() }
    }

    fun turnosDelDia(ms: Long): Flow<List<Turno>> =
        observar(turnos.whereEqualTo("dia", claveDia(ms))) { it.aTurno() }

    // Abre o corrige la caja de hoy; se usará desde Repartidores
    fun abrirTurno(repartidor: Repartidor, cajaInicial: Long): Task<Void> =
        turnos.document(idTurno(repartidor.id)).set(
            mapOf(
                "repartidorId" to repartidor.id,
                "repartidorNombre" to repartidor.nombre,
                "dia" to claveDia(System.currentTimeMillis()),
                "cajaInicial" to cajaInicial,
                "abiertoEn" to FieldValue.serverTimestamp()
            )
        ).vigilar()

    // Directorio a partir de los pedidos más recientes; un cliente por teléfono o nombre
    suspend fun clientesRecientes(): List<ClienteFrecuente> =
        pedidos.orderBy("creadoEn", Query.Direction.DESCENDING).limit(300).get().await()
            .documents
            .mapNotNull { doc ->
                val nombre = doc.getString("cliente").orEmpty().trim()
                if (nombre.isEmpty()) null
                else ClienteFrecuente(
                    nombre = nombre,
                    telefono = doc.getString("telefono").orEmpty(),
                    direccion = doc.getString("direccion").orEmpty(),
                    referencias = doc.getString("referencias").orEmpty()
                )
            }
            .distinctBy { it.telefono.filter(Char::isDigit).ifEmpty { it.nombre.lowercase() } }

    suspend fun obtener(id: String): Pedido? = pedidos.document(id).get().await().aPedido()

    suspend fun obtenerCliente(id: String): ClienteFrecuente? {
        val doc = db.collection("clientes").document(id).get().await()
        if (!doc.exists()) return null
        val nombre = doc.getString("nombre").orEmpty().trim()
        if (nombre.isEmpty()) return null
        return ClienteFrecuente(
            nombre = nombre,
            telefono = doc.getString("telefono").orEmpty(),
            direccion = doc.getString("direccion").orEmpty(),
            referencias = doc.getString("referencias").orEmpty()
        )
    }

    // Con repartidor el pedido nace asignado
    fun agregar(pedido: Pedido, repartidor: Repartidor? = null): Task<DocumentReference> {
        val asignacion: Map<String, Any?> =
            if (repartidor == null) mapOf(
                "estado" to EstadoPedido.SIN_ASIGNAR.name,
                "repartidorId" to null,
                "repartidorNombre" to null
            ) else mapOf(
                "estado" to EstadoPedido.ASIGNADO.name,
                "repartidorId" to repartidor.id,
                "repartidorNombre" to repartidor.nombre,
                "asignadoEn" to FieldValue.serverTimestamp()
            )
        return pedidos.add(
            datos(pedido) + asignacion + mapOf(
                "pagado" to false,
                "creadoEn" to FieldValue.serverTimestamp()
            )
        ).vigilar()
    }

    // Solo cambia los datos capturados; conserva estado y repartidor
    fun editar(pedido: Pedido) {
        pedidos.document(pedido.id).update(datos(pedido)).vigilar()
    }

    fun cancelar(id: String, motivo: String): Task<Void> =
        pedidos.document(id).update(
            mapOf(
                "estado" to EstadoPedido.CANCELADO.name,
                "motivoCancelacion" to motivo,
                "canceladoEn" to FieldValue.serverTimestamp()
            )
        ).vigilar()

    private fun datos(pedido: Pedido): Map<String, Any?> = mapOf(
        "tipo" to pedido.tipo.name,
        "cliente" to pedido.cliente,
        "direccion" to pedido.direccion,
        "telefono" to pedido.telefono,
        "detalle" to pedido.detalle,
        "referencias" to pedido.referencias,
        "costoCompra" to pedido.costoCompra,
        "costoEnvio" to pedido.costoEnvio,
        "formaPago" to pedido.formaPago.name
    )

    // Devuelve la tarea para poder avisar al repartidor cuando el servidor confirme
    fun asignar(id: String, repartidor: Repartidor): Task<Void> =
        pedidos.document(id).update(
            mapOf(
                "repartidorId" to repartidor.id,
                "repartidorNombre" to repartidor.nombre,
                "estado" to EstadoPedido.ASIGNADO.name,
                "asignadoEn" to FieldValue.serverTimestamp(),
                // La compra la hará el nuevo repartidor con su caja
                "compraPagada" to FieldValue.delete(),
                "turnoId" to FieldValue.delete()
            )
        ).vigilar()

    // Las reglas de Firestore rechazan saltos de estado
    fun salirEnCamino(id: String, compraPagada: Long, turnoId: String) {
        pedidos.document(id).update(
            mapOf(
                "estado" to EstadoPedido.EN_CAMINO.name,
                "enCaminoEn" to FieldValue.serverTimestamp(),
                "compraPagada" to compraPagada,
                "turnoId" to turnoId
            )
        ).vigilar()
    }

    fun entregar(id: String, pagado: Boolean) {
        val cambios = mutableMapOf<String, Any>(
            "estado" to EstadoPedido.ENTREGADO.name,
            "entregadoEn" to FieldValue.serverTimestamp(),
            "pagado" to pagado
        )
        if (pagado) cambios["cobradoEn"] = FieldValue.serverTimestamp()
        pedidos.document(id).update(cambios).vigilar()
    }

    fun marcarCobrado(id: String) {
        pedidos.document(id).update(
            mapOf("pagado" to true, "cobradoEn" to FieldValue.serverTimestamp())
        ).vigilar()
    }

    private fun <T> Task<T>.vigilar(): Task<T> =
        addOnFailureListener { alFallar() }

    private fun <T : Any> observar(
        consulta: Query,
        convertir: (DocumentSnapshot) -> T?
    ): Flow<List<T>> = callbackFlow {
        val registro = consulta.addSnapshotListener { resultado, error ->
            if (error != null) close(error)
            else if (resultado != null) trySend(resultado.documents.mapNotNull(convertir))
        }
        awaitClose { registro.remove() }
    }

    private fun DocumentSnapshot.aPedido(): Pedido? {
        val tipo = TipoPedido.entries.firstOrNull { it.name == getString("tipo") } ?: return null
        val estado =
            EstadoPedido.entries.firstOrNull { it.name == getString("estado") } ?: return null
        val creado = getTimestamp("creadoEn", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return Pedido(
            id = id,
            tipo = tipo,
            cliente = getString("cliente").orEmpty(),
            direccion = getString("direccion").orEmpty(),
            telefono = getString("telefono").orEmpty(),
            detalle = getString("detalle").orEmpty(),
            estado = estado,
            repartidorId = getString("repartidorId"),
            repartidorNombre = getString("repartidorNombre"),
            creadoEn = creado?.toDate()?.time ?: 0,
            costoCompra = getLong("costoCompra") ?: 0,
            costoEnvio = getLong("costoEnvio") ?: 0,
            formaPago = FormaPago.entries.firstOrNull { it.name == getString("formaPago") }
                ?: FormaPago.EFECTIVO,
            referencias = getString("referencias").orEmpty(),
            pagado = getBoolean("pagado") == true,
            entregadoEn = marca("entregadoEn"),
            cobradoEn = marca("cobradoEn"),
            canceladoEn = marca("canceladoEn"),
            asignadoEn = marca("asignadoEn"),
            enCaminoEn = marca("enCaminoEn"),
            motivoCancelacion = getString("motivoCancelacion").orEmpty(),
            compraPagada = getLong("compraPagada"),
            turnoId = getString("turnoId")
        )
    }

    private fun DocumentSnapshot.aTurno(): Turno = Turno(
        id = id,
        repartidorId = getString("repartidorId").orEmpty(),
        repartidorNombre = getString("repartidorNombre").orEmpty(),
        dia = getString("dia").orEmpty(),
        cajaInicial = getLong("cajaInicial") ?: 0
    )

    private fun DocumentSnapshot.marca(campo: String): Long =
        getTimestamp(campo, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0
}
