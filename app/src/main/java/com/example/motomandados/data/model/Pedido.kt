package com.example.motomandados.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class EstadoPedido(val etiqueta: String) {
    SIN_ASIGNAR("sin asignar"),
    ASIGNADO("asignado"),
    EN_CAMINO("en camino"),
    ENTREGADO("entregado");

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

val REPARTIDORES = listOf("Chuy", "Beto", "Lalo")

@Entity(tableName = "pedidos")
data class Pedido(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val tipo: TipoPedido,
    val cliente: String,
    val direccion: String,
    val telefono: String,
    val detalle: String,
    val estado: EstadoPedido = EstadoPedido.SIN_ASIGNAR,
    val repartidor: String? = null
)
