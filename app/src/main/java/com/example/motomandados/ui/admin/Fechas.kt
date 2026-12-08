package com.example.motomandados.ui.admin

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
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

// Identificador del corte de un día
fun claveDia(ms: Long): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(ms))

// Encabezado de un día dentro de la semana
fun Long.encabezadoDia(): String {
    val hoy = inicioDelDia(System.currentTimeMillis())
    val texto = SimpleDateFormat("EEEE d MMM", local).format(Date(this)).replace(".", "")
    return when (this) {
        hoy -> "Hoy · $texto"
        sumarDias(hoy, -1) -> "Ayer · $texto"
        else -> texto.replaceFirstChar { it.uppercase() }
    }
}

// Día de hoy; se vuelve a calcular cada minuto para seguir la medianoche
fun diaActual(): Flow<Long> = flow {
    while (true) {
        emit(inicioDelDia(System.currentTimeMillis()))
        delay(60_000)
    }
}.distinctUntilChanged()

fun Long.diaLargo(): String = SimpleDateFormat("EEEE d MMM", local).format(Date(this)).replace(".", "")

// Primer día del mes de una fecha
fun inicioDeMes(ms: Long): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = inicioDelDia(ms)
    c.set(Calendar.DAY_OF_MONTH, 1)
    return c.timeInMillis
}

fun sumarMeses(ms: Long, meses: Int): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = inicioDeMes(ms)
    c.add(Calendar.MONTH, meses)
    return c.timeInMillis
}

// Primer día de un mes dado (mes de 0 a 11)
fun primerDia(anio: Int, mes: Int): Long {
    val c = Calendar.getInstance()
    c.timeInMillis = 0
    c.set(anio, mes, 1, 0, 0, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

fun Long.mesAnio(): String = SimpleDateFormat("MMMM yyyy", local).format(Date(this))
    .replaceFirstChar { it.uppercase() }

fun Long.nombreMes(): String = SimpleDateFormat("MMMM", local).format(Date(this))
