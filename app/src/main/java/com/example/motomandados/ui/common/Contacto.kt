package com.example.motomandados.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

private fun Context.abrir(accion: String, uri: String) {
    try {
        startActivity(Intent(accion, Uri.parse(uri)))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "No hay una app para abrirlo", Toast.LENGTH_SHORT).show()
    }
}

fun Context.llamar(telefono: String) = abrir(Intent.ACTION_DIAL, "tel:${Uri.encode(telefono)}")

// Los números de 10 dígitos se toman como de México
fun Context.enviarWhatsApp(telefono: String, mensaje: String? = null) {
    val digitos = telefono.filter { it.isDigit() }
    val numero = if (digitos.length == 10) "52$digitos" else digitos
    val texto = mensaje?.let { "?text=${Uri.encode(it)}" }.orEmpty()
    abrir(Intent.ACTION_VIEW, "https://wa.me/$numero$texto")
}

// Abre WhatsApp con el texto listo; si no está instalado, el selector del sistema
fun Context.compartirTexto(texto: String) {
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    try {
        startActivity(Intent(envio).setPackage("com.whatsapp"))
    } catch (e: ActivityNotFoundException) {
        try {
            startActivity(Intent.createChooser(envio, null))
        } catch (e2: ActivityNotFoundException) {
            Toast.makeText(this, "No hay una app para compartir", Toast.LENGTH_SHORT).show()
        }
    }
}

fun Context.verEnMapa(direccion: String) =
    abrir(Intent.ACTION_VIEW, "geo:0,0?q=${Uri.encode("$direccion, Amatitán, Jalisco")}")
