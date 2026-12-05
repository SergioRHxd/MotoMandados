package com.example.motomandados.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

// Iconos de línea que no vienen en el paquete básico
private fun trazo(nombre: String, datos: String): ImageVector =
    ImageVector.Builder(nombre, 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = PathParser().parsePathString(datos).toNodes(),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ).build()

val IconoChat by lazy { trazo("chat", "M21 12a9 9 0 0 1-13 8l-5 1 1-5a9 9 0 1 1 17-4z") }

val IconoLista by lazy {
    trazo("lista", "M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01")
}

val IconoReloj by lazy { trazo("reloj", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7v5l3 2") }

val IconoPersonas by lazy {
    trazo(
        "personas",
        "M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zM2.5 20c0-3.5 3-6 6.5-6s6.5 2.5 6.5 6" +
            "M16 4.5a3.5 3.5 0 0 1 0 6.5M18 14.5c2 .7 3.5 2.5 3.5 5.5"
    )
}

val IconoIzquierda by lazy { trazo("izquierda", "M15 5l-7 7 7 7") }

val IconoDerecha by lazy { trazo("derecha", "M9 5l7 7-7 7") }

val IconoCheck by lazy { trazo("check", "M5 12.5l4.5 4.5L19 7.5") }

val IconoDirectorio by lazy {
    trazo(
        "directorio",
        "M6 3h12a1 1 0 0 1 1 1v16a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1z" +
            "M12 7.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5zM8 17c0-3 8-3 8 0"
    )
}

val IconoBandera by lazy { trazo("bandera", "M5 21V4h11l-2 4 2 4H5") }
