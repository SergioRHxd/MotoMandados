package com.example.motomandados.data.model

enum class EstadoPedido(val etiqueta: String) {
    SIN_ASIGNAR("sin asignar"),
    ASIGNADO("asignado"),
    EN_CAMINO("en camino"),
    ENTREGADO("entregado"),
    CANCELADO("cancelado");

    fun siguiente(): EstadoPedido? = when (this) {
        ASIGNADO -> EN_CAMINO
        EN_CAMINO -> ENTREGADO
        else -> null
    }
}

enum class TipoPedido(val etiqueta: String) {
    ABARROTES("Abarrotes"),
    COMIDA("Comida"),
    PAPELERIA("Papelería"),
    MEDICINA("Medicina"),
    PAGO_SERVICIO("Pago de servicio")
}

enum class FormaPago(val etiqueta: String) {
    EFECTIVO("Efectivo"),
    TRANSFERENCIA("Transferencia")
}

data class Repartidor(val id: String, val nombre: String, val telefono: String = "")

data class Pedido(
    val id: String = "",
    val tipo: TipoPedido,
    val cliente: String,
    val direccion: String,
    val telefono: String,
    val detalle: String,
    val estado: EstadoPedido = EstadoPedido.SIN_ASIGNAR,
    val repartidorId: String? = null,
    val repartidorNombre: String? = null,
    val creadoEn: Long = 0,
    // Importes en centavos
    val costoCompra: Long = 0,
    val costoEnvio: Long = 0,
    val formaPago: FormaPago = FormaPago.EFECTIVO,
    val referencias: String = "",
    // Dónde se compra o recoge; vacío si no aplica
    val origen: String = "",
    val pagado: Boolean = false,
    val entregadoEn: Long = 0,
    val cobradoEn: Long = 0,
    val canceladoEn: Long = 0,
    val asignadoEn: Long = 0,
    val enCaminoEn: Long = 0,
    val motivoCancelacion: String = "",
    // Lo que el repartidor pagó en la tienda y el turno con que lo pagó
    val compraPagada: Long? = null,
    val turnoId: String? = null
) {
    // El monto real sustituye al estimado en cuanto existe
    val compra: Long get() = compraPagada ?: costoCompra
    val total: Long get() = compra + costoEnvio

    // Cobrado al entregar, no después por el admin (ambas marcas salen de la misma escritura)
    val cobradoAlEntregar: Boolean
        get() = pagado && kotlin.math.abs(cobradoEn - entregadoEn) < 1_000
}
