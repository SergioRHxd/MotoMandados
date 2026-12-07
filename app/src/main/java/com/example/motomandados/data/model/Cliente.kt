package com.example.motomandados.data.model

import java.text.Normalizer

data class Lugar(val direccion: String, val referencias: String = "")

data class Cliente(
    val id: String = "",
    val nombre: String,
    val telefono: String = "",
    // Lugar principal
    val direccion: String = "",
    val referencias: String = "",
    // Otros lugares de entrega, el más reciente primero
    val otros: List<Lugar> = emptyList()
) {
    val lugares: List<Lugar>
        get() = (listOf(Lugar(direccion, referencias)) + otros).filter { it.direccion.isNotBlank() }

    // Un lugar nuevo se agrega sin reemplazar los anteriores
    fun conLugar(lugar: String, notas: String): Cliente {
        val clave = lugar.normalizado()
        if (direccion.isBlank()) return copy(direccion = lugar, referencias = notas)
        if (direccion.normalizado() == clave) {
            return copy(referencias = notas.ifBlank { referencias })
        }
        val previo = otros.firstOrNull { it.direccion.normalizado() == clave }
        val nuevo = Lugar(lugar, notas.ifBlank { previo?.referencias.orEmpty() })
        return copy(otros = (listOf(nuevo) + otros.filter { it != previo }).take(4))
    }
}

// Sin acentos ni mayúsculas, para comparar y buscar
fun String.normalizado(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

fun String.soloDigitos(): String = filter { it.isDigit() }.takeLast(10)

// El teléfono manda; el nombre solo relaciona con clientes que aún no tienen teléfono
fun List<Cliente>.coincidente(nombre: String, telefono: String): Cliente? {
    val digitos = telefono.soloDigitos()
    val porTelefono =
        if (digitos.isEmpty()) null else firstOrNull { it.telefono.soloDigitos() == digitos }
    return porTelefono ?: firstOrNull {
        it.telefono.soloDigitos().isEmpty() && it.nombre.normalizado() == nombre.normalizado()
    }
}

fun List<Cliente>.buscar(texto: String): List<Cliente> {
    val nombre = texto.normalizado()
    if (nombre.isEmpty()) return this
    val digitos = texto.filter { it.isDigit() }
    return filter {
        it.nombre.normalizado().contains(nombre) ||
            (digitos.length >= 3 && it.telefono.filter(Char::isDigit).contains(digitos))
    }
}
