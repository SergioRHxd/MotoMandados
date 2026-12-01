package com.example.motomandados.ui.common

import java.math.BigDecimal
import java.math.RoundingMode

// Los importes se guardan en centavos para evitar errores de redondeo
fun Long.comoPesos(): String = "$" + BigDecimal.valueOf(this, 2).toPlainString()

fun Long.comoCampo(): String = if (this == 0L) "" else BigDecimal.valueOf(this, 2).toPlainString()

// Vacío cuenta como cero; devuelve null si no es un importe válido
fun String.aCentavos(): Long? {
    val limpio = trim().removePrefix("$").replace(',', '.')
    if (limpio.isEmpty()) return 0
    if (!limpio.matches(Regex("""\d{1,7}(\.\d{0,2})?"""))) return null
    return BigDecimal(limpio).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
}
