package com.example.motomandados.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta
val Crema = Color(0xFFFFFDE1)
val Amarillo = Color(0xFFFBE580)
val Verde = Color(0xFF93BD57)
val Rojo = Color(0xFF980404)

// Complementos: texto, superficies y estados neutros
val Blanco = Color(0xFFFFFFFF)
val Cafe = Color(0xFF2B1D12)
val CafeSuave = Color(0xFF6B5A47)
val Borde = Color(0xFFEBE0A8)
val GrisCalido = Color(0xFFE9E5D8)

private val Colores = lightColorScheme(
    primary = Rojo,
    onPrimary = Blanco,
    primaryContainer = Amarillo,
    onPrimaryContainer = Cafe,
    secondary = Amarillo,
    onSecondary = Cafe,
    secondaryContainer = Amarillo,
    onSecondaryContainer = Cafe,
    tertiary = Verde,
    onTertiary = Cafe,
    background = Crema,
    onBackground = Cafe,
    surface = Crema,
    onSurface = Cafe,
    surfaceVariant = Blanco,
    onSurfaceVariant = CafeSuave,
    surfaceContainer = Blanco,
    surfaceContainerHigh = Blanco,
    surfaceContainerHighest = Blanco,
    outline = CafeSuave,
    outlineVariant = Borde,
    error = Rojo,
    onError = Blanco
)

@Composable
fun MotoMandadosTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colores, content = content)
}
