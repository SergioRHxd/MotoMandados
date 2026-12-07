package com.example.motomandados.data.model

data class Gasto(val concepto: String, val importe: Long, val en: Long)

// Caja de un repartidor: abierta hasta que el admin la cierra
data class Turno(
    val id: String,
    val repartidorId: String,
    val repartidorNombre: String,
    val fondo: Long,
    val aportes: Long = 0,
    val gastos: List<Gasto> = emptyList(),
    val abierta: Boolean = true,
    val abiertoEn: Long = 0,
    val cerradoEn: Long = 0,
    // Se fijan al cerrar
    val esperado: Long = 0,
    val entregado: Long = 0,
    val observaciones: String = ""
)

data class CajaAbierta(val turno: Turno, val pedidos: List<Pedido>)

// Dinero del repartidor en el turno; importes en centavos
data class ResumenCaja(
    val turno: Turno? = null,
    val compras: Long = 0,
    val cobradoProductos: Long = 0,
    val cobradoEnvios: Long = 0,
    val transferencia: Long = 0,
    val faltaPago: Long = 0,
    val porCobrar: Long = 0,
    val envios: Long = 0,
    // Compras estimadas de pedidos asignados que aún no paga
    val comprometido: Long = 0,
    val entregas: Int = 0
) {
    val conCaja: Boolean get() = turno != null
    // Fondo inicial más lo que se le dio después
    val fondo: Long get() = (turno?.fondo ?: 0) + (turno?.aportes ?: 0)
    val gastos: Long get() = turno?.gastos?.sumOf { it.importe } ?: 0
    val cobrado: Long get() = cobradoProductos + cobradoEnvios
    val enMano: Long get() = fondo - compras + cobrado - gastos
    val alCerrar: Long get() = enMano + porCobrar
    val disponible: Long get() = enMano - comprometido
}

// pedidosTurno: los que se pagaron con la caja del turno; asignados: aún sin comprar
fun calcularCaja(turno: Turno?, pedidosTurno: List<Pedido>, asignados: List<Pedido>): ResumenCaja {
    val vigentes = pedidosTurno.filter { it.estado != EstadoPedido.CANCELADO }
    val efectivo = vigentes.filter { it.formaPago == FormaPago.EFECTIVO }
    val enEfectivo = efectivo.filter { it.cobradoAlEntregar }
    val entregados = vigentes.filter { it.estado == EstadoPedido.ENTREGADO }
    return ResumenCaja(
        turno = turno,
        // Una compra hecha cuenta aunque el pedido se cancele después
        compras = pedidosTurno.sumOf { it.compraPagada ?: 0 },
        cobradoProductos = enEfectivo.sumOf { it.compra },
        cobradoEnvios = enEfectivo.sumOf { it.costoEnvio },
        transferencia = vigentes
            .filter { it.formaPago == FormaPago.TRANSFERENCIA && it.cobradoAlEntregar }
            .sumOf { it.total },
        faltaPago = entregados.filter { !it.pagado }.sumOf { it.total },
        porCobrar = efectivo.filter { !it.pagado }.sumOf { it.total },
        envios = vigentes.sumOf { it.costoEnvio },
        comprometido = asignados
            .filter { it.estado == EstadoPedido.ASIGNADO && it.compraPagada == null }
            .sumOf { it.costoCompra },
        entregas = entregados.size
    )
}
