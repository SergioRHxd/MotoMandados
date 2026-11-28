package com.example.motomandados.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta
val Navy900 = Color(0xFF0B132B)
val Navy800 = Color(0xFF1C2541)
val Slate = Color(0xFF3A506B)
val Teal = Color(0xFF5BC0BE)

// Complementos: texto y alerta de "sin asignar"
val TextoClaro = Color(0xFFEAF0F7)
val TextoSuave = Color(0xFFA9B8CC)
val Alerta = Color(0xFFFF7A7A)

private val Colores = darkColorScheme(
    primary = Teal,
    onPrimary = Navy900,
    primaryContainer = Slate,
    onPrimaryContainer = TextoClaro,
    secondary = Slate,
    onSecondary = TextoClaro,
    secondaryContainer = Slate,
    onSecondaryContainer = TextoClaro,
    background = Navy900,
    onBackground = TextoClaro,
    surface = Navy900,
    onSurface = TextoClaro,
    surfaceVariant = Navy800,
    onSurfaceVariant = TextoSuave,
    surfaceContainer = Navy800,
    surfaceContainerHigh = Navy800,
    surfaceContainerHighest = Navy800,
    outline = Slate,
    outlineVariant = Slate,
    error = Alerta,
    onError = Navy900
)

@Composable
fun MotoMandadosTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colores, content = content)
}
