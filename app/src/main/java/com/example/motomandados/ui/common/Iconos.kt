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

val IconoFlechaArriba by lazy { trazo("arriba", "M12 19V5M6 11l6-6 6 6") }

val IconoFlechaAbajo by lazy { trazo("abajo2", "M12 5v14M6 13l6 6 6-6") }

val IconoAtras by lazy { trazo("atras", "M15 6l-6 6 6 6") }

val IconoAdelante by lazy { trazo("adelante", "M9 6l6 6-6 6") }

val IconoAbajo by lazy { trazo("abajo", "M6 9l6 6 6-6") }

val IconoPdf by lazy {
    trazo("pdf", "M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8zM14 3v5h5M9 13h6M9 17h4")
}

val IconoEstadisticas by lazy { trazo("estadisticas", "M5 20V10M12 20V4M19 20v-7") }

val IconoMoto by lazy {
    trazo(
        "moto",
        "M2.5 17a3 3 0 1 0 6 0a3 3 0 1 0-6 0M15.5 17a3 3 0 1 0 6 0a3 3 0 1 0-6 0" +
            "M5.5 17L9 11h5l4.5 6M9 11H6M14 11l2-5h3M9 17h5"
    )
}

val IconoPanel by lazy {
    trazo("panel", "M7 4h10a3 3 0 0 1 3 3v10a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3zM8 9h8M8 13h8M8 17h5")
}

val IconoBandera by lazy { trazo("bandera", "M5 21V4h11l-2 4 2 4H5") }
