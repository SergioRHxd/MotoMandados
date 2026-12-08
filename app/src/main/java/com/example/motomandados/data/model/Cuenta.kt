package com.example.motomandados.data.model

// Cuenta de un repartidor, activa o no
data class Cuenta(
    val id: String,
    val nombre: String,
    val usuario: String,
    val activo: Boolean,
    val telefono: String = "",
    // Admin que también reparte (modo repartidor)
    val admin: Boolean = false,
    val conRuta: Boolean = false
)
