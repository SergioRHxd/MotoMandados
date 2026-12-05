package com.example.motomandados.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Caja que el admin entrega al repartidor al iniciar el día
data class Turno(
    val id: String,
    val repartidorId: String,
    val repartidorNombre: String,
    val dia: String,
    val cajaInicial: Long
)

fun claveDia(ms: Long): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(ms))

fun idTurno(uid: String, ms: Long = System.currentTimeMillis()): String = "${uid}_${claveDia(ms)}"

// Dinero del repartidor en el turno; importes en centavos
data class ResumenCaja(
    val cajaInicial: Long = 0,
    val compras: Long = 0,
    val cobrado: Long = 0,
    val porCobrar: Long = 0,
    val envios: Long = 0,
    // Compras estimadas de pedidos asignados que aún no paga
    val comprometido: Long = 0,
    val conCaja: Boolean = false
) {
    val enMano: Long get() = cajaInicial - compras + cobrado
    val alCerrar: Long get() = enMano + porCobrar
    val disponible: Long get() = enMano - comprometido
}

// pedidosTurno: los que se pagaron con la caja del turno; asignados: aún sin comprar
fun calcularCaja(turno: Turno?, pedidosTurno: List<Pedido>, asignados: List<Pedido>): ResumenCaja {
    val vigentes = pedidosTurno.filter { it.estado != EstadoPedido.CANCELADO }
    val efectivo = vigentes.filter { it.formaPago == FormaPago.EFECTIVO }
    return ResumenCaja(
        cajaInicial = turno?.cajaInicial ?: 0,
        // Una compra hecha cuenta aunque el pedido se cancele después
        compras = pedidosTurno.sumOf { it.compraPagada ?: 0 },
        cobrado = efectivo.filter { it.pagado }.sumOf { it.total },
        porCobrar = efectivo.filter { !it.pagado }.sumOf { it.total },
        envios = vigentes.sumOf { it.costoEnvio },
        comprometido = asignados
            .filter { it.estado == EstadoPedido.ASIGNADO && it.compraPagada == null }
            .sumOf { it.costoCompra },
        conCaja = turno != null
    )
}

// Cliente sugerido a partir de pedidos anteriores
data class ClienteFrecuente(
    val nombre: String,
    val telefono: String,
    val direccion: String,
    val referencias: String
)
