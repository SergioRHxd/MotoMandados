package com.example.motomandados.ui.common

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.motomandados.ui.theme.MotoMandadosTheme

// Configuración común: barras del sistema, tema y márgenes seguros.
// Con bordeABorde la pantalla dibuja bajo las barras y maneja sus márgenes.
fun ComponentActivity.setPantalla(
    bordeABorde: Boolean = false,
    content: @Composable () -> Unit
) {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.DKGRAY)
    )
    setContent {
        MotoMandadosTheme {
            Scaffold { padding ->
                val margen = if (bordeABorde) PaddingValues(0.dp) else padding
                Box(Modifier.fillMaxSize().padding(margen)) { content() }
            }
        }
    }
}
