package com.example.motomandados.data.model

import java.text.Normalizer

data class Cliente(
    val id: String = "",
    val nombre: String,
    val telefono: String = "",
    val direccion: String = "",
    val referencias: String = ""
)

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
