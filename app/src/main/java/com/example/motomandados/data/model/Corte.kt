package com.example.motomandados.data.model

// Cifras de un día tal como quedaron al cerrar el corte; importes en centavos
data class CorteGuardado(
    val ganancia: Long,
    val gastos: Long,
    val envios: Int,
    val cobrado: Long,
    val efectivo: Long,
    val transferencia: Long,
    val cerradoEn: Long = 0
)
