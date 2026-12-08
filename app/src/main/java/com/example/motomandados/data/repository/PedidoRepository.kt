package com.example.motomandados.data.repository

import com.example.motomandados.data.model.CorteGuardado
import com.google.firebase.firestore.FieldPath
import com.example.motomandados.data.model.CajaAbierta
import com.example.motomandados.data.model.Gasto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.Repartidor
import com.example.motomandados.data.model.TipoPedido
import com.example.motomandados.data.model.Turno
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

    // Solo los pedidos pendientes del repartidor
    fun deRepartidor(uid: String): Flow<List<Pedido>> = observar(
        pedidos
            .whereEqualTo("repartidorId", uid)
            .whereIn("estado", listOf(EstadoPedido.ASIGNADO.name, EstadoPedido.EN_CAMINO.name))
    ) { it.aPedido() }

    // Requiere el índice compuesto repartidorId + entregadoEn
    fun entregadosDeRepartidor(uid: String, desde: Long, hasta: Long): Flow<List<Pedido>> =
        observar(
            pedidos
                .whereEqualTo("repartidorId", uid)
                .whereGreaterThanOrEqualTo("entregadoEn", Timestamp(Date(desde)))
                .whereLessThan("entregadoEn", Timestamp(Date(hasta)))
        ) { it.aPedido() }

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
        db.collection("usuarios").whereIn("rol", listOf("REPARTIDOR", "ADMIN"))
    ) { doc ->
        // El admin cuenta solo si activó el modo repartidor
        val reparte = doc.getString("rol") == "REPARTIDOR" || doc.getBoolean("conRuta") == true
        if (doc.getBoolean("activo") != true || !reparte) null
        else Repartidor(
            doc.id,
            doc.getString("nombre").orEmpty(),
            doc.getString("telefono").orEmpty()
        )
    }

    // ---------- Caja ----------

    // Consultas solo con igualdades: no requieren índice compuesto
    fun turnoAbierto(uid: String): Flow<Turno?> = observar(
        turnos.whereEqualTo("repartidorId", uid).whereEqualTo("abierta", true)
    ) { it.aTurno() }.map { lista -> lista.maxByOrNull { it.abiertoEn } }

    fun turnosAbiertos(): Flow<List<Turno>> =
        observar(turnos.whereEqualTo("abierta", true)) { it.aTurno() }

    fun turnosAbiertosEntre(desde: Long, hasta: Long): Flow<List<Turno>> = observar(
        turnos
            .whereGreaterThanOrEqualTo("abiertoEn", Timestamp(Date(desde)))
            .whereLessThan("abiertoEn", Timestamp(Date(hasta)))
    ) { it.aTurno() }

    fun delTurno(uid: String, turnoId: String): Flow<List<Pedido>> = observar(
        pedidos.whereEqualTo("repartidorId", uid).whereEqualTo("turnoId", turnoId)
    ) { it.aPedido() }

    // Cajas abiertas con los pedidos de cada una
    @OptIn(ExperimentalCoroutinesApi::class)
    fun cajasAbiertas(): Flow<List<CajaAbierta>> = turnosAbiertos().flatMapLatest { abiertos ->
        if (abiertos.isEmpty()) flowOf(emptyList())
        else observar(
            // Firestore admite hasta 30 valores en whereIn
            pedidos.whereIn("turnoId", abiertos.map { it.id }.take(30))
        ) { it.aPedido() }.map { lista ->
            abiertos.map { turno -> CajaAbierta(turno, lista.filter { it.turnoId == turno.id }) }
        }
    }

    fun abrirCaja(repartidor: Repartidor, fondo: Long) {
        turnos.add(
            mapOf(
                "repartidorId" to repartidor.id,
                "repartidorNombre" to repartidor.nombre,
                "fondo" to fondo,
                "aportes" to 0L,
                "gastos" to emptyList<Any>(),
                "abierta" to true,
                "abiertoEn" to FieldValue.serverTimestamp()
            )
        ).vigilar()
    }

    fun darDinero(turnoId: String, importe: Long) {
        turnos.document(turnoId).update("aportes", FieldValue.increment(importe)).vigilar()
    }

    fun registrarGasto(turnoId: String, concepto: String, importe: Long) {
        // La hora evita que dos gastos iguales se fundan en uno
        val gasto = mapOf(
            "concepto" to concepto,
            "importe" to importe,
            "en" to System.currentTimeMillis()
        )
        turnos.document(turnoId).update("gastos", FieldValue.arrayUnion(gasto)).vigilar()
    }

    fun cerrarCaja(turnoId: String, esperado: Long, entregado: Long, observaciones: String) {
        turnos.document(turnoId).update(
            mapOf(
                "abierta" to false,
                "cerradoEn" to FieldValue.serverTimestamp(),
                "esperado" to esperado,
                "entregado" to entregado,
                "observaciones" to observaciones
            )
        ).vigilar()
    }

    fun corregirCompra(pedidoId: String, importe: Long) {
        pedidos.document(pedidoId).update("compraPagada", importe).vigilar()
    }

    // ---------- Corte del día ----------

    // Como consulta para recibir lista vacía cuando el día aún no tiene corte
    fun corteGuardado(clave: String): Flow<CorteGuardado?> = observar(
        db.collection("cortes").whereEqualTo(FieldPath.documentId(), clave)
    ) { it.aCorte() }.map { it.firstOrNull() }

    fun guardarCorte(clave: String, corte: CorteGuardado) {
        db.collection("cortes").document(clave).set(
            mapOf(
                "ganancia" to corte.ganancia,
                "gastos" to corte.gastos,
                "envios" to corte.envios,
                "cobrado" to corte.cobrado,
                "efectivo" to corte.efectivo,
                "transferencia" to corte.transferencia,
                "cerradoEn" to FieldValue.serverTimestamp()
            )
        ).vigilar()
    }

    suspend fun obtener(id: String): Pedido? = pedidos.document(id).get().await().aPedido()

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
        "origen" to pedido.origen,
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

    // El repartidor confirma si cobró y cómo le pagaron
    fun entregar(id: String, pagado: Boolean, formaPago: FormaPago) {
        val cambios = mutableMapOf<String, Any>(
            "estado" to EstadoPedido.ENTREGADO.name,
            "entregadoEn" to FieldValue.serverTimestamp(),
            "pagado" to pagado,
            "formaPago" to formaPago.name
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
            origen = getString("origen").orEmpty(),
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
        fondo = getLong("fondo") ?: 0,
        aportes = getLong("aportes") ?: 0,
        gastos = (get("gastos") as? List<*>).orEmpty().mapNotNull { dato ->
            val gasto = dato as? Map<*, *> ?: return@mapNotNull null
            Gasto(
                concepto = gasto["concepto"] as? String ?: "",
                importe = (gasto["importe"] as? Number)?.toLong() ?: 0,
                en = (gasto["en"] as? Number)?.toLong() ?: 0
            )
        },
        abierta = getBoolean("abierta") == true,
        abiertoEn = marca("abiertoEn"),
        cerradoEn = marca("cerradoEn"),
        esperado = getLong("esperado") ?: 0,
        entregado = getLong("entregado") ?: 0,
        observaciones = getString("observaciones").orEmpty()
    )

    private fun DocumentSnapshot.aCorte(): CorteGuardado = CorteGuardado(
        ganancia = getLong("ganancia") ?: 0,
        gastos = getLong("gastos") ?: 0,
        envios = getLong("envios")?.toInt() ?: 0,
        cobrado = getLong("cobrado") ?: 0,
        efectivo = getLong("efectivo") ?: 0,
        transferencia = getLong("transferencia") ?: 0,
        cerradoEn = marca("cerradoEn")
    )

    private fun DocumentSnapshot.marca(campo: String): Long =
        getTimestamp(campo, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0
}
