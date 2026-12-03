package com.example.motomandados.data.repository

import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.Repartidor
import com.example.motomandados.data.model.TipoPedido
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

    suspend fun obtener(id: String): Pedido? = pedidos.document(id).get().await().aPedido()

    fun agregar(pedido: Pedido) {
        pedidos.add(
            datos(pedido) + mapOf(
                "estado" to EstadoPedido.SIN_ASIGNAR.name,
                "repartidorId" to null,
                "repartidorNombre" to null,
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
                "asignadoEn" to FieldValue.serverTimestamp()
            )
        ).vigilar()

    // Las reglas de Firestore rechazan saltos de estado
    fun salirEnCamino(id: String) {
        pedidos.document(id).update(
            mapOf(
                "estado" to EstadoPedido.EN_CAMINO.name,
                "enCaminoEn" to FieldValue.serverTimestamp()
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
            motivoCancelacion = getString("motivoCancelacion").orEmpty()
        )
    }

    private fun DocumentSnapshot.marca(campo: String): Long =
        getTimestamp(campo, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0
}
