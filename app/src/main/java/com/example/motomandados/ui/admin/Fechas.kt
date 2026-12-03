package com.example.motomandados.ui.admin

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val local: Locale = Locale.forLanguageTag("es-MX")

// Cálculo de días con Calendar (sin java.time por el minSdk 24)
fun inicioDelDia(ms: Long): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = ms
    c.set(Calendar.HOUR_OF_DAY, 0)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

fun sumarDias(ms: Long, dias: Int): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = ms
    c.add(Calendar.DAY_OF_YEAR, dias)
    return c.timeInMillis
}

// La semana empieza en lunes
fun inicioDeSemana(ms: Long): Long {
    val c = Calendar.getInstance()
    c.firstDayOfWeek = Calendar.MONDAY
    c.timeInMillis = inicioDelDia(ms)
    c.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    return c.timeInMillis
}

fun Long.hora(): String = SimpleDateFormat("h:mm a", local).format(Date(this))

fun Long.fechaCorta(): String =
    SimpleDateFormat("d MMM", local).format(Date(this)).replace(".", "")

fun Long.fechaRelativa(): String {
    val hoy = inicioDelDia(System.currentTimeMillis())
    return when (inicioDelDia(this)) {
        hoy -> "hoy ${hora()}"
        sumarDias(hoy, -1) -> "ayer ${hora()}"
        else -> "${fechaCorta()} ${hora()}"
    }
}

fun Long.etiquetaDia(): String {
    val hoy = inicioDelDia(System.currentTimeMillis())
    return when (this) {
        hoy -> "Hoy, ${fechaCorta()}"
        sumarDias(hoy, -1) -> "Ayer, ${fechaCorta()}"
        else -> SimpleDateFormat("EEE d MMM", local).format(Date(this)).replace(".", "")
            .replaceFirstChar { it.uppercase() }
    }
}
