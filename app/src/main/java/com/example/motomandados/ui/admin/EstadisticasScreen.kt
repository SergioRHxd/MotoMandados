package com.example.motomandados.ui.admin

import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.motomandados.data.model.TipoPedido
import com.example.motomandados.ui.common.AppViewModelFactory
import com.example.motomandados.ui.common.EstadoVacio
import com.example.motomandados.ui.common.IconoAbajo
import com.example.motomandados.ui.common.IconoAdelante
import com.example.motomandados.ui.common.IconoAtras
import com.example.motomandados.ui.common.IconoFlechaAbajo
import com.example.motomandados.ui.common.IconoFlechaArriba
import com.example.motomandados.ui.common.comoPesos
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Borde
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.CafeSuave
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde
import java.util.Calendar
import java.util.Locale
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow

private val VerdeFondo = Color(0xFFEAF3DF)
private val VerdeTexto = Color(0xFF4F7A1F)
private val Neutro = Color(0xFFF7F5E6)
private val Pista = Color(0xFFEFEBD9)
private val MESES = listOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic")

// Panel de estadísticas: día, semana o mes, con comparación y gráficos
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstadisticasScreen(
    viewModel: EstadisticasViewModel = viewModel(factory = AppViewModelFactory)
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val medida by viewModel.medida.collectAsStateWithLifecycle()
    var eligiendoMes by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Segmentado(ui.modo, viewModel::cambiarModo)
        Selector(
            etiqueta = ui.etiqueta,
            puedeAvanzar = ui.puedeAvanzar,
            onAtras = { viewModel.mover(-1) },
            onAdelante = { viewModel.mover(1) },
            onElegir = { eligiendoMes = true }
        )
        when {
            ui.error -> EstadoVacio("No se pudieron cargar las estadísticas.")
            ui.cargando -> Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) {
                CircularProgressIndicator(color = Verde)
            }
            else -> Contenido(ui, medida, viewModel::elegirMedida)
        }
        Spacer(Modifier.height(8.dp))
    }

    if (eligiendoMes) {
        SelectorMes(
            viewModel = viewModel,
            inicio = ui.inicio,
            onElegir = { anio, mes ->
                viewModel.irAMes(anio, mes)
                eligiendoMes = false
            },
            onCerrar = { eligiendoMes = false }
        )
    }
}

@Composable
private fun Contenido(ui: EstadisticasUi, medida: Medida, onMedida: (Medida) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Principal(ui)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val peso = Modifier.weight(1f)
            Cifra("Envíos", "${ui.envios}", peso)
            Cifra("Cancelados", "${ui.cancelados}", peso)
            Cifra("Por cobrar", ui.porCobrar.comoPesos(), peso)
        }
        if (ui.envios == 0) {
            EstadoVacio("Sin envíos entregados en este periodo.")
        } else Detalle(ui, medida, onMedida)
    }
}

@Composable
private fun Detalle(ui: EstadisticasUi, medida: Medida, onMedida: (Medida) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Tarjeta(ui.tituloBarras) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Envíos", medida == Medida.ENVIOS) { onMedida(Medida.ENVIOS) }
                Chip("Ganancia", medida == Medida.GANANCIA) { onMedida(Medida.GANANCIA) }
            }
            Spacer(Modifier.height(8.dp))
            GraficaBarras(ui.barras, medida)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val peso = Modifier.weight(1f)
            Dato(ui.tarjetaTitulo, ui.tarjetaValor, ui.tarjetaNota, peso)
            Dato("Hora pico", ui.horaPico, ui.horaNota, peso)
        }
        if (ui.modo != ModoStats.DIA) {
            Tarjeta("Cuándo se pide más") { MapaCalor(ui.calor) }
        }
        if (ui.tipos.isNotEmpty()) {
            Tarjeta("Por tipo de pedido") { PorTipo(ui.tipos, ui.envios) }
        }
        if (ui.repartidores.isNotEmpty()) {
            Tarjeta("Por repartidor") {
                val tope = ui.repartidores.maxOf { it.envios }
                ui.repartidores.forEach {
                    FilaBarra(
                        it.nombre,
                        it.envios.toFloat() / tope,
                        "${it.envios} · ${it.ganancia.comoPesos()}"
                    )
                }
                Text(
                    buildString {
                        append("Envíos y ganancia.")
                        if (ui.notaCancelados.isNotEmpty()) append(" ${ui.notaCancelados}.")
                    },
                    fontSize = 11.sp,
                    color = CafeSuave,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        if (ui.efectivo + ui.transferencia > 0) {
            Tarjeta("Forma de pago") { FormaDePago(ui.efectivo, ui.transferencia) }
        }
        if (ui.clientes.isNotEmpty()) {
            Tarjeta("Clientes frecuentes") {
                val tope = ui.clientes.maxOf { it.envios }
                ui.clientes.forEach { FilaBarra(it.nombre, it.envios.toFloat() / tope, "${it.envios}") }
            }
        }
    }
}

@Composable
private fun Segmentado(actual: ModoStats, onCambiar: (ModoStats) -> Unit) {
    Surface(color = GrisCalido, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(3.dp)) {
            ModoStats.values().forEach { modo ->
                val activo = modo == actual
                Box(
                    Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (activo) Amarillo else Color.Transparent)
                        .clickable { onCambiar(modo) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        modo.etiqueta,
                        fontSize = 14.sp,
                        fontWeight = if (activo) FontWeight.Medium else FontWeight.Normal,
                        color = if (activo) Cafe else CafeSuave
                    )
                }
            }
        }
    }
}

@Composable
private fun Selector(
    etiqueta: String,
    puedeAvanzar: Boolean,
    onAtras: () -> Unit,
    onAdelante: () -> Unit,
    onElegir: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Flecha(IconoAtras, "Anterior", true, onAtras)
        Surface(
            onClick = onElegir,
            color = Blanco,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Borde),
            modifier = Modifier.weight(1f).height(38.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(etiqueta, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Icon(IconoAbajo, null, tint = CafeSuave, modifier = Modifier.padding(start = 6.dp).size(16.dp))
            }
        }
        Flecha(IconoAdelante, "Siguiente", puedeAvanzar, onAdelante)
    }
}

@Composable
private fun Flecha(icono: ImageVector, descripcion: String, activa: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = activa,
        shape = CircleShape,
        color = GrisCalido,
        modifier = Modifier.size(36.dp).alpha(if (activa) 1f else 0.4f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icono, descripcion, tint = Cafe, modifier = Modifier.size(18.dp))
        }
    }
}

// Ganancia del periodo con su tendencia
@Composable
private fun Principal(ui: EstadisticasUi) {
    val delta = if (ui.previa > 0) (ui.ganancia - ui.previa) * 100 / ui.previa else null
    Surface(color = VerdeFondo, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ganancia (envíos)", fontSize = 13.sp)
                Text(
                    ui.ganancia.comoPesos(),
                    fontSize = if (anchoPantalla() < 360) 24.sp else 30.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
                when {
                    delta != null -> Row(
                        Modifier.padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sube = delta >= 0
                        val color = if (sube) VerdeTexto else Rojo
                        Icon(
                            if (sube) IconoFlechaArriba else IconoFlechaAbajo,
                            null,
                            tint = color,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "${kotlin.math.abs(delta)}% ${if (sube) "más" else "menos"} que ${ui.nombrePrevio}",
                            fontSize = 12.sp,
                            color = color,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                    ui.ganancia > 0 -> Text(
                        "Sin datos de ${ui.nombrePrevio}",
                        fontSize = 12.sp,
                        color = VerdeTexto
                    )
                    else -> Unit
                }
            }
            Tendencia(
                ui.barras.map { it.ganancia },
                Modifier.width(if (anchoPantalla() < 360) 70.dp else 110.dp).height(46.dp)
            )
        }
    }
}

// Línea de ganancia acumulada dentro del periodo
@Composable
private fun Tendencia(valores: List<Long>, modifier: Modifier) {
    Canvas(modifier) {
        val trazo = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val color = Color(0xFF5E8A2A)
        var acumulado = 0L
        val serie = valores.map { acumulado += it; acumulado }
        val tope = serie.lastOrNull() ?: 0L
        if (serie.size < 2 || tope == 0L) {
            drawLine(color, Offset(0f, size.height * 0.8f), Offset(size.width, size.height * 0.8f), 2.5.dp.toPx(), StrokeCap.Round)
            return@Canvas
        }
        val ruta = Path()
        serie.forEachIndexed { i, v ->
            val x = size.width * i / (serie.size - 1)
            val y = size.height * (0.9f - 0.8f * v / tope)
            if (i == 0) ruta.moveTo(x, y) else ruta.lineTo(x, y)
        }
        drawPath(ruta, color, style = trazo)
    }
}

@Composable
private fun Tarjeta(titulo: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = Blanco,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                titulo,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Rojo,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            content()
        }
    }
}

// Ancho de pantalla en dp para ajustar tamaños de texto
@Composable
private fun anchoPantalla(): Int = LocalConfiguration.current.screenWidthDp

@Composable
private fun Cifra(titulo: String, valor: String, modifier: Modifier) {
    val chico = anchoPantalla() < 360
    Surface(color = Blanco, shape = RoundedCornerShape(14.dp), shadowElevation = 2.dp, modifier = modifier) {
        Column(Modifier.padding(if (chico) 10.dp else 12.dp)) {
            Text(titulo, fontSize = 12.sp, color = CafeSuave, maxLines = 1)
            Text(
                valor,
                fontSize = if (chico) 16.sp else 20.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun Dato(titulo: String, valor: String, nota: String, modifier: Modifier) {
    Surface(color = Blanco, shape = RoundedCornerShape(14.dp), shadowElevation = 2.dp, modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(titulo, fontSize = 12.sp, color = CafeSuave)
            Text(valor, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
            Text(nota, fontSize = 12.sp, color = CafeSuave, maxLines = 1)
        }
    }
}

@Composable
private fun Chip(texto: String, activo: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (activo) Amarillo else GrisCalido
    ) {
        Text(
            texto,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (activo) Cafe else CafeSuave,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

// Techo redondo para el eje vertical
private fun techoBonito(x: Double): Double {
    if (x <= 0) return 4.0
    val potencia = 10.0.pow(floor(log10(x)))
    val n = x / potencia
    val m = when {
        n <= 1 -> 1.0
        n <= 2 -> 2.0
        n <= 5 -> 5.0
        else -> 10.0
    }
    return m * potencia
}

private fun marcaEje(v: Double): String =
    if (v % 1.0 == 0.0) "${v.toLong()}" else String.format(Locale.US, "%.1f", v)

@Composable
private fun GraficaBarras(barras: List<Barra>, medida: Medida) {
    val valores = barras.map { if (medida == Medida.ENVIOS) it.envios.toDouble() else it.ganancia / 100.0 }
    val maxV = valores.maxOrNull() ?: 0.0
    val techo = techoBonito(maxV)
    val mejor = if (maxV > 0) valores.indexOf(maxV) else -1
    var elegido by remember(barras, medida) { mutableIntStateOf(-1) }
    val marcado = if (elegido >= 0) elegido else mejor
    val promedio = if (valores.isEmpty()) 0.0 else valores.average()
    val densidad = LocalDensity.current
    val tam = with(densidad) { 10.sp.toPx() }
    val eje = remember(tam) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF6B5A47.toInt(); textSize = tam }
    }
    val centro = remember(tam) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF6B5A47.toInt(); textSize = tam; textAlign = Paint.Align.CENTER
        }
    }
    val rojo = remember(tam) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF980404.toInt(); textSize = tam; textAlign = Paint.Align.RIGHT
        }
    }
    val tinta = remember(tam) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2B1D12.toInt(); textSize = tam }
    }

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(190.dp)
            .pointerInput(barras.size) {
                detectTapGestures { p ->
                    val izq = 30.dp.toPx()
                    if (barras.isNotEmpty() && p.x >= izq) {
                        val slot = (size.width - izq) / barras.size
                        val i = ((p.x - izq) / slot).toInt().coerceIn(0, barras.size - 1)
                        elegido = if (elegido == i) -1 else i
                    }
                }
            }
    ) {
        val izq = 30.dp.toPx()
        val abajo = 20.dp.toPx()
        val arriba = 8.dp.toPx()
        val alto = size.height - abajo - arriba
        val libre = size.width - izq
        val lienzo = drawContext.canvas.nativeCanvas
        fun yDe(v: Double) = arriba + alto * (1 - (v / techo)).toFloat()

        for (k in 0..2) {
            val v = techo * k / 2
            val y = yDe(v)
            drawLine(GrisCalido, Offset(izq, y), Offset(size.width, y), 1.dp.toPx())
            lienzo.drawText(marcaEje(v), 0f, y + 4.dp.toPx(), eje)
        }

        val slot = libre / barras.size
        val ancho = slot * 0.62f
        valores.forEachIndexed { i, v ->
            if (v > 0) {
                val x = izq + slot * i + (slot - ancho) / 2
                val tope = yDe(v)
                drawRoundRect(
                    if (i == marcado) Amarillo else Verde,
                    Offset(x, tope),
                    Size(ancho, arriba + alto - tope),
                    CornerRadius(min(ancho / 3, 4.dp.toPx()))
                )
            }
            val b = barras[i]
            val n = b.etiqueta.toIntOrNull() ?: 0
            val mostrar = when {
                barras.size <= 7 -> true
                barras.size == 24 -> n % 4 == 0
                else -> n == 1 || n % 5 == 0
            }
            if (mostrar) {
                lienzo.drawText(b.etiqueta, izq + slot * i + slot / 2, size.height - 4.dp.toPx(), centro)
            }
        }

        if (promedio > 0) {
            val y = yDe(promedio)
            drawLine(
                Rojo, Offset(izq, y), Offset(size.width, y), 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            )
            val texto = if (medida == Medida.ENVIOS) "Prom. ${String.format(Locale.US, "%.1f", promedio)}"
            else "Prom. ${String.format(Locale.US, "$%,.0f", promedio)}"
            lienzo.drawText(texto, size.width, y - 3.dp.toPx(), rojo)
        }

        if (marcado >= 0) {
            val b = barras[marcado]
            val texto = "${b.titulo} · ${b.envios} ${if (b.envios == 1) "envío" else "envíos"} · ${b.ganancia.comoPesos()}"
            val w = tinta.measureText(texto) + 16.dp.toPx()
            val h = 22.dp.toPx()
            val centroX = izq + slot * marcado + slot / 2
            val x = (centroX - w / 2).coerceIn(izq, (size.width - w).coerceAtLeast(izq))
            val y = (yDe(valores[marcado]) - h - 6.dp.toPx()).coerceAtLeast(0f)
            drawRoundRect(Blanco, Offset(x, y), Size(w, h), CornerRadius(8.dp.toPx()))
            drawRoundRect(Borde, Offset(x, y), Size(w, h), CornerRadius(8.dp.toPx()), style = Stroke(1.dp.toPx()))
            lienzo.drawText(texto, x + 8.dp.toPx(), y + h / 2 + 4.dp.toPx(), tinta)
        }
    }
}

// Franjas del día por día de la semana; más intenso, más envíos
@Composable
private fun MapaCalor(calor: List<List<Int>>) {
    val tope = (calor.maxOfOrNull { it.maxOrNull() ?: 0 } ?: 0).coerceAtLeast(1)
    val franjas = listOf("Mañana", "Tarde", "Noche")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            Spacer(Modifier.width(54.dp))
            listOf("L", "M", "M", "J", "V", "S", "D").forEach {
                Text(
                    it,
                    fontSize = 11.sp,
                    color = CafeSuave,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        calor.forEachIndexed { f, fila ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(franjas[f], fontSize = 11.sp, color = CafeSuave, modifier = Modifier.width(54.dp))
                fila.forEach { v ->
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(2.dp)
                            .height(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (v == 0) Neutro else Verde.copy(alpha = 0.25f + 0.75f * v / tope)
                            ),
                        contentAlignment = Alignment.Center
                    ) { Text("$v", fontSize = 12.sp, color = if (v == 0) CafeSuave else Cafe) }
                }
            }
        }
    }
}

private fun colorTipo(tipo: TipoPedido): Color = when (tipo) {
    TipoPedido.COMIDA -> Verde
    TipoPedido.ABARROTES -> Amarillo
    TipoPedido.MEDICINA -> Rojo
    TipoPedido.PAPELERIA -> CafeSuave
    TipoPedido.PAGO_SERVICIO -> Borde
}

@Composable
private fun PorTipo(tipos: List<Pair<TipoPedido, Int>>, total: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(110.dp)) {
                val grosor = 22.dp.toPx()
                val lado = size.width - grosor
                var inicio = -90f
                tipos.forEach { (tipo, n) ->
                    val barrido = 360f * n / total
                    drawArc(
                        colorTipo(tipo), inicio, barrido, false,
                        Offset(grosor / 2, grosor / 2), Size(lado, lado),
                        style = Stroke(grosor)
                    )
                    inicio += barrido
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$total", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("envíos", fontSize = 10.sp, color = CafeSuave)
            }
        }
        Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tipos.forEach { (tipo, n) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(colorTipo(tipo)))
                    Text(tipo.etiqueta, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(start = 8.dp))
                    Text("${n * 100 / total}%", fontSize = 13.sp, color = CafeSuave)
                }
            }
        }
    }
}

@Composable
private fun FilaBarra(nombre: String, fraccion: Float, derecha: String) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(nombre, fontSize = 13.sp, maxLines = 1, modifier = Modifier.width(96.dp))
        Box(
            Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Pista)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraccion.coerceIn(0.02f, 1f))
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Verde)
            )
        }
        Text(
            derecha,
            fontSize = 12.sp,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 8.dp).width(86.dp)
        )
    }
}

@Composable
private fun FormaDePago(efectivo: Long, transferencia: Long) {
    val total = (efectivo + transferencia).coerceAtLeast(1)
    Row(
        Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Amarillo)
    ) {
        if (efectivo > 0) Box(Modifier.weight(efectivo.toFloat()).height(12.dp).background(Verde))
        if (transferencia > 0) Box(Modifier.weight(transferencia.toFloat()).height(12.dp).background(Amarillo))
    }
    Spacer(Modifier.height(8.dp))
    listOf("Efectivo" to efectivo, "Transferencia" to transferencia).forEach { (nombre, monto) ->
        Row(Modifier.padding(vertical = 2.dp)) {
            Text(nombre, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("${monto * 100 / total}% · ${monto.comoPesos()}", fontSize = 13.sp, color = CafeSuave)
        }
    }
}

// Año con flechas y doce meses; el punto verde marca los que tienen pedidos
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorMes(
    viewModel: EstadisticasViewModel,
    inicio: Long,
    onElegir: (Int, Int) -> Unit,
    onCerrar: () -> Unit
) {
    val ahora = Calendar.getInstance()
    val anioHoy = ahora.get(Calendar.YEAR)
    val mesHoy = ahora.get(Calendar.MONTH)
    val actual = Calendar.getInstance().apply { timeInMillis = inicio }
    val anioSel = actual.get(Calendar.YEAR)
    val mesSel = actual.get(Calendar.MONTH)
    var anio by rememberSaveable { mutableStateOf(anioSel) }
    val meses by produceState<Set<Int>?>(null, anio) {
        value = null
        value = viewModel.mesesConPedidos(anio)
    }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Blanco
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Elegir mes", fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Flecha(IconoAtras, "Año anterior", true) { anio-- }
                Text("$anio", fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 12.dp))
                Flecha(IconoAdelante, "Año siguiente", anio < anioHoy) { anio++ }
            }
            Spacer(Modifier.height(14.dp))
            for (fila in 0..2) {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (col in 0..3) {
                        val mes = fila * 4 + col
                        val futuro = anio > anioHoy || (anio == anioHoy && mes > mesHoy)
                        val conPedidos = meses?.contains(mes) == true
                        val elegido = anio == anioSel && mes == mesSel
                        Surface(
                            onClick = { onElegir(anio, mes) },
                            enabled = !futuro,
                            shape = RoundedCornerShape(12.dp),
                            color = if (elegido) Amarillo else Neutro,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .alpha(if (futuro) 0.4f else 1f)
                        ) {
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    MESES[mes],
                                    fontSize = 14.sp,
                                    fontWeight = if (elegido) FontWeight.Medium else FontWeight.Normal,
                                    color = if (conPedidos || elegido) Cafe else CafeSuave.copy(alpha = 0.6f)
                                )
                                if (conPedidos) {
                                    Box(
                                        Modifier
                                            .padding(top = 3.dp)
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(Verde)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Text("El punto verde marca los meses con pedidos.", fontSize = 12.sp, color = CafeSuave)
            TextButton(
                onClick = { onElegir(anioHoy, mesHoy) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Ir a este mes", color = Rojo) }
        }
    }
}
