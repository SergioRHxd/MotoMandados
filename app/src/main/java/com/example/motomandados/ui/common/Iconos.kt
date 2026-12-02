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

val IconoBandera by lazy { trazo("bandera", "M5 21V4h11l-2 4 2 4H5") }
