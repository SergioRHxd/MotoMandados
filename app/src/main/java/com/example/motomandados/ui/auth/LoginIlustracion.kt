package com.example.motomandados.ui.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.Crema
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde

// Tonos propios de la ilustración
private val Oliva = Color(0xFF878F3A)
private val Salvia = Color(0xFFA3B58C)
private val Bruma = Color(0xFF97AA96)
private val VerdeOscuro = Color(0xFF6F9A3C)
private val Piel = Color(0xFFE8B48C)

const val DURACION_ENTRADA = 2600

// Avance (0..1) de un tramo de la animación, en milisegundos
fun tramo(t: Float, desde: Int, hasta: Int): Float =
    FastOutSlowInEasing.transform(((t - desde) / (hasta - desde)).coerceIn(0f, 1f))

private val trazos = HashMap<String, Path>()

private fun trazo(d: String) = trazos.getOrPut(d) { PathParser().parsePathString(d).toPath() }

private fun DrawScope.pintar(d: String, color: Color, alpha: Float = 1f) =
    drawPath(trazo(d), color, alpha)

private fun DrawScope.linea(d: String, color: Color, grosor: Float, alpha: Float = 1f) =
    drawPath(
        trazo(d), color, alpha,
        Stroke(grosor, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

private class Categoria(
    val nombre: String,
    val fondo: Color,
    val icono: Color,
    val texto: Color,
    val trazo: String
)

private val categorias = listOf(
    Categoria("Compras", Verde, Blanco, Cafe, "M4 8h16l-2 12H6z M8 8a4 4 0 0 1 8 0"),
    Categoria("Comida", Rojo, Crema, Blanco, "M6 3v6a2.5 2.5 0 0 0 5 0V3 M8.5 3v18 M17 21V3c-3 2-4 6-3 11h3"),
    Categoria("Salud", Crema, Rojo, Cafe, "M9 4h6v5h5v6h-5v5H9v-5H4V9h5z"),
    Categoria("Pagos", Verde, Blanco, Cafe, "M5 3h14v18H5z M9 8h7 M9 12h7 M9 16h7 M7.5 8h0 M7.5 12h0 M7.5 16h0")
)

// Encabezado dibujado sobre una rejilla de 1174 x 1000 que se escala al ancho
@Composable
fun LoginIlustracion(tiempo: State<Float>, modifier: Modifier = Modifier) {
    val barra = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val medidor = rememberTextMeasurer()

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val extra = barra * 0.5f
        val alto = this.maxWidth * (1000f / 1174f) + extra

        // Los textos se miden una sola vez, en unidades de la rejilla
        val densidad = LocalDensity.current
        val textos = remember(medidor, densidad) {
            fun medir(texto: String, tam: Float, peso: FontWeight, color: Color): TextLayoutResult =
                with(densidad) {
                    medidor.measure(
                        texto,
                        TextStyle(
                            color = color,
                            fontSize = tam.toSp(),
                            fontWeight = peso
                        ),
                        softWrap = false
                    )
                }
            ::medir
        }
        val moto = remember(textos) { textos("Moto", 126f, FontWeight.Light, Cafe) }
        val mandados = remember(textos) { textos("Mandados", 126f, FontWeight.Bold, Cafe) }
        val lugar = remember(textos) { textos("Amatitán y alrededores", 43f, FontWeight.Normal, Cafe) }
        val etiquetas = remember(textos) {
            categorias.map { textos(it.nombre, 28f, FontWeight.Medium, it.texto) }
        }

        Canvas(
            Modifier
                .fillMaxWidth()
                .height(alto)
                .semantics { contentDescription = "Moto Mandados, Amatitán y alrededores" }
        ) {
            val t = tiempo.value
            val k = size.width / 1174f
            scale(k, pivot = Offset.Zero) {
                translate(-133f, extra.toPx() / k - 57f) {
                    paisaje(tramo(t, 0, 900))
                    chips(t, etiquetas)

                    // Título
                    val a = tramo(t, 250, 850)
                    val x = 235f - 60f * (1 - a)
                    fun escribir(r: TextLayoutResult, base: Float) =
                        drawText(r, topLeft = Offset(x, base - r.firstBaseline), alpha = a)
                    escribir(moto, 648f)
                    escribir(mandados, 785f)
                    escribir(lugar, 884f)

                    camino(tramo(t, 1100, 2300))
                    agave(tramo(t, 600, 1300))
                    repartidor(tramo(t, 1200, 2500))
                }
            }
        }
    }
}

// Cielo, sol que sale detrás de los cerros y cerros
private fun DrawScope.paisaje(sol: Float) {
    pintar("M133 -300H1307V995C1200 1030 1100 1060 1000 1058C850 1055 700 1030 500 1022C350 1018 230 1035 133 1062Z", Amarillo)
    pintar("M133 390C300 360 450 320 560 260C640 215 780 200 850 228C900 248 940 262 975 272C1080 240 1200 215 1307 213V450H133Z", Bruma)
    translate(top = 150f * (1 - sol)) {
        pintar("M593 292a126 126 0 1 1 252 0a126 126 0 1 1 -252 0z", Rojo)
    }
    pintar("M133 292C200 250 270 232 330 240C420 252 500 330 640 360V450H133Z", Oliva)
    pintar("M175 450C300 420 350 350 470 312C560 286 640 320 740 316C860 310 950 285 1040 255C1150 218 1240 215 1307 213V450Z", Salvia)
    pintar("M560 450C700 428 820 380 940 330C1050 285 1120 272 1180 273C1230 274 1270 282 1307 290V450Z", Rojo)
}

// Tipos de mandado, caen uno tras otro
private fun DrawScope.chips(t: Float, etiquetas: List<TextLayoutResult>) {
    categorias.forEachIndexed { i, c ->
        val a = tramo(t, 400 + i * 130, 950 + i * 130)
        if (a == 0f) return@forEachIndexed
        translate(660f + i * 162f, 490f - 70f * (1 - a)) {
            drawRoundRect(
                c.fondo,
                size = Size(150f, 112f),
                cornerRadius = CornerRadius(46f),
                alpha = a
            )
            translate(50f, 12f) {
                scale(50f / 24f, pivot = Offset.Zero) { linea(c.trazo, c.icono, 2f, a) }
            }
            val r = etiquetas[i]
            drawText(r, topLeft = Offset(75f - r.size.width / 2f, 95f - r.firstBaseline), alpha = a)
        }
    }
}

// Ola verde y ruta punteada que se va trazando
private fun DrawScope.camino(avance: Float) {
    pintar("M133 960C200 915 300 915 380 925C520 945 700 975 850 965C1000 955 1150 910 1307 866V995C1200 1030 1100 1060 1000 1058C850 1055 700 1030 500 1022C350 1018 230 1035 133 1062Z", Verde)
    pintar("M214 981a23 23 0 1 1 46 0a23 23 0 1 1 -46 0z", Crema)
    clipRect(left = 133f, top = 880f, right = 270f + 780f * avance, bottom = 1060f) {
        drawPath(
            trazo("M275 968C330 950 400 950 480 955C600 968 700 990 830 988C920 986 970 965 1035 945"),
            Cafe,
            style = Stroke(7f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 19f)))
        )
    }
}

// Agave que crece desde la maceta
private fun DrawScope.agave(avance: Float) {
    if (avance == 0f) return
    scale(avance, pivot = Offset(1132f, 905f)) {
        pintar("M1132 905Q1040 905 953 830Q1060 825 1132 905Z", VerdeOscuro)
        pintar("M1132 905Q1190 820 1283 817Q1225 900 1132 905Z", VerdeOscuro)
        pintar("M1132 905Q1030 860 985 735Q1090 780 1132 905Z", Verde)
        pintar("M1132 905Q1160 785 1263 715Q1230 850 1132 905Z", Verde)
        pintar("M1132 905Q1055 800 1060 665Q1135 765 1132 905Z", VerdeOscuro)
        pintar("M1132 905Q1125 760 1197 658Q1210 800 1132 905Z", VerdeOscuro)
        pintar("M1132 905Q1085 770 1130 628Q1180 770 1132 905Z", Verde)
        pintar("M1028 902a104 28 0 0 0 208 0z", Cafe)
    }
}

// Repartidor en moto: llega recorriendo la ruta
private fun DrawScope.repartidor(avance: Float) {
    if (avance == 0f) return
    val salto = kotlin.math.sin(avance * 25f) * 4f * (1 - avance)
    translate(-620f * (1 - avance), salto) {
        // Líneas de velocidad
        linea("M725 920H765 M712 934H760 M732 948H768", Cafe, 5f)
        // Caja de reparto y parrilla
        pintar("M772 866H822Q828 866 828 872V906Q828 912 822 912H778Q772 912 772 906Z", Rojo)
        pintar("M784 878H814V894H784Z", Crema)
        linea("M778 919H840", Cafe, 7f)
        // Carrocería
        pintar("M782 968C782 936 800 924 828 924H866L870 950H896L890 964H850C846 940 806 938 800 968Z", Rojo)
        pintar("M884 876H902L920 936L896 960H874L880 944Q898 930 884 876Z", Crema)
        pintar("M896 958C898 922 946 920 948 954L934 956C928 940 914 940 910 958Z", Rojo)
        linea("M890 878L878 866", Cafe, 6f)
        // Ruedas
        pintar("M792 968a23 23 0 1 1 46 0a23 23 0 1 1 -46 0z", Cafe)
        pintar("M904 957a23 23 0 1 1 46 0a23 23 0 1 1 -46 0z", Cafe)
        pintar("M805 968a10 10 0 1 1 20 0a10 10 0 1 1 -20 0z", Crema)
        pintar("M917 957a10 10 0 1 1 20 0a10 10 0 1 1 -20 0z", Crema)
        // Conductor
        linea("M846 912L876 916L870 946", Oliva, 17f)
        linea("M872 947H886", Cafe, 9f)
        pintar("M826 914L834 868Q846 854 862 868L858 914Z", Rojo)
        linea("M848 876L864 894L884 874", Piel, 9f)
        pintar("M838 846a14 14 0 1 1 28 0a14 14 0 1 1 -28 0z", Piel)
        pintar("M835 842C835 822 867 822 867 840L878 844H835Z", Rojo)
    }
}