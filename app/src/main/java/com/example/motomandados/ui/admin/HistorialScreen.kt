package com.example.motomandados.ui.admin

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import com.example.motomandados.ui.common.Insignia
import android.app.DatePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.ui.common.AppViewModelFactory
import com.example.motomandados.ui.common.EstadoVacio
import com.example.motomandados.ui.common.IconoCheck
import com.example.motomandados.ui.common.IconoDerecha
import com.example.motomandados.ui.common.IconoIzquierda
import com.example.motomandados.ui.common.TarjetaPedido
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

private val AmarilloSuave = Color(0xFFFDF2BC)
private val VerdeSuave = Verde.copy(alpha = 0.28f)
private val RojoSuave = Rojo.copy(alpha = 0.10f)

@Composable
fun HistorialScreen(
    viewModel: HistorialViewModel = viewModel(factory = AppViewModelFactory)
) {
    var seccion by rememberSaveable { mutableIntStateOf(0) }
    val porCobrar by viewModel.porCobrar.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Segmentos(
            etiquetas = listOf("Por cobrar", "Todos", "Corte"),
            seleccion = seccion,
            insignia = porCobrar.pedidos.size,
            onElegir = { seccion = it },
            modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)
        )
        when (seccion) {
            0 -> PorCobrar(porCobrar, onCobrar = viewModel::cobrar)
            1 -> Todos(viewModel)
            else -> Corte(viewModel, pendiente = porCobrar.total)
        }
    }
}

@Composable
internal fun Segmentos(
    etiquetas: List<String>,
    seleccion: Int,
    insignia: Int,
    onElegir: (Int) -> Unit,
    modifier: Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GrisCalido)
            .padding(3.dp)
    ) {
        etiquetas.forEachIndexed { i, etiqueta ->
            val activo = i == seleccion
            val fondo by animateColorAsState(if (activo) Amarillo else Color.Transparent, label = etiqueta)
            Box(
                Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(fondo)
                    .clickable { onElegir(i) },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        etiqueta,
                        fontSize = 13.sp,
                        fontWeight = if (activo) FontWeight.Medium else FontWeight.Normal,
                        color = if (activo) Cafe else CafeSuave
                    )
                    if (i == 0 && insignia > 0) {
                        Insignia(insignia, Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}

// ---------- Por cobrar ----------

@Composable
private fun PorCobrar(estado: PorCobrarUi, onCobrar: (String) -> Unit) {
    var porCobrar by rememberSaveable { mutableStateOf<String?>(null) }
    val grupos = estado.pedidos.groupBy { it.repartidorNombre ?: "Sin repartidor" }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "resumen") {
            Surface(
                color = Amarillo,
                contentColor = Cafe,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Pendiente de cobro", fontSize = 13.sp)
                    Text(estado.total.comoPesos(), fontSize = 32.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "${estado.pedidos.size} " +
                            (if (estado.pedidos.size == 1) "pedido entregado sin pago"
                            else "pedidos entregados sin pago"),
                        fontSize = 13.sp
                    )
                }
            }
        }
        if (!estado.cargando && estado.pedidos.isEmpty()) {
            item(key = "vacio") {
                EstadoVacio(
                    if (estado.error) "No se pudo cargar lo pendiente."
                    else "No hay cobros pendientes."
                )
            }
        }
        grupos.forEach { (nombre, lista) ->
            item(key = "grupo-$nombre") {
                Text(
                    "$nombre · ${lista.sumOf { it.total }.comoPesos()}",
                    fontSize = 13.sp,
                    color = Rojo,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }
            items(lista, key = { it.id }) { pedido ->
                FilaPorCobrar(
                    pedido,
                    onCobrar = { porCobrar = pedido.id },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    estado.pedidos.firstOrNull { it.id == porCobrar }?.let { pedido ->
        DialogoCobrado(
            pedido,
            onConfirmar = {
                onCobrar(pedido.id)
                porCobrar = null
            },
            onCerrar = { porCobrar = null }
        )
    }
}

@Composable
private fun DialogoCobrado(pedido: Pedido, onConfirmar: () -> Unit, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Marcar cobrado") },
        text = { Text("${pedido.cliente} · ${pedido.total.comoPesos()}") },
        confirmButton = {
            TextButton(onClick = onConfirmar) { Text("Cobrado", color = Cafe) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar", color = CafeSuave) }
        }
    )
}

@Composable
private fun FilaPorCobrar(pedido: Pedido, onCobrar: () -> Unit, modifier: Modifier) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    TarjetaPedido(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(pedido.cliente, fontSize = 16.sp)
                Text(
                    "${pedido.repartidorNombre.orEmpty()} · ${pedido.entregadoEn.fechaRelativa()}",
                    fontSize = 12.sp,
                    color = suave
                )
            }
            Text(pedido.total.comoPesos(), fontSize = 18.sp)
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Borde)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pastilla(pedido.formaPago.etiqueta, AmarilloSuave, Cafe)
            Text(
                "Compra ${pedido.compra.comoPesos()} · Envío ${pedido.costoEnvio.comoPesos()}",
                fontSize = 12.sp,
                color = suave,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            )
            Button(
                onClick = onCobrar,
                colors = ButtonDefaults.buttonColors(containerColor = Verde, contentColor = Cafe),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Icon(IconoCheck, null, Modifier.size(16.dp))
                Text("Cobrado", fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

// ---------- Todos ----------

@Composable
private fun Todos(viewModel: HistorialViewModel) {
    val filtro by viewModel.filtro.collectAsStateWithLifecycle()
    val estado by viewModel.historial.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var abierto by rememberSaveable { mutableStateOf<String?>(null) }
    var porCobrar by rememberSaveable { mutableStateOf<String?>(null) }

    fun elegirDia() {
        val c = Calendar.getInstance().apply { timeInMillis = filtro.dia }
        DatePickerDialog(
            contexto,
            { _, a, m, d ->
                val elegido = Calendar.getInstance().apply { clear(); set(a, m, d) }
                viewModel.elegirDia(elegido.timeInMillis)
            },
            c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)
        ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Periodo.entries.forEach { periodo ->
                val activo = filtro.periodo == periodo
                val texto =
                    if (periodo == Periodo.DIA && activo) filtro.dia.fechaCorta() else periodo.etiqueta
                Chip(texto, activo, Verde, Cafe) {
                    if (periodo == Periodo.DIA) elegirDia() else viewModel.elegirPeriodo(periodo)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Chip("Todos", filtro.repartidorId == null, Cafe, Blanco) {
                viewModel.elegirRepartidor(null)
            }
            estado.repartidores.forEach { repartidor ->
                Chip(repartidor.nombre, filtro.repartidorId == repartidor.id, Cafe, Blanco) {
                    viewModel.elegirRepartidor(repartidor.id)
                }
            }
        }

        val titulo = when (filtro.periodo) {
            Periodo.HOY -> "Hoy"
            Periodo.AYER -> "Ayer"
            Periodo.SEMANA -> "Esta semana"
            Periodo.DIA -> filtro.dia.fechaCorta()
        }
        val n = estado.pedidos.size
        Text(
            "$titulo · $n ${if (n == 1) "pedido" else "pedidos"}",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp)
        )

        if (!estado.cargando && estado.pedidos.isEmpty()) {
            EstadoVacio(
                if (estado.error) "No se pudo cargar el historial."
                else "No hay pedidos en este periodo."
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(estado.pedidos, key = { it.id }) { pedido ->
                FilaHistorial(pedido, onClick = { abierto = pedido.id }, Modifier.animateItem())
            }
        }
    }

    estado.pedidos.firstOrNull { it.id == abierto }?.let { pedido ->
        PanelHistorial(
            pedido,
            visual = visualDe(pedido),
            onCobrar = { porCobrar = pedido.id },
            onCerrar = { abierto = null }
        )
    }
    estado.pedidos.firstOrNull { it.id == porCobrar }?.let { pedido ->
        DialogoCobrado(
            pedido,
            onConfirmar = {
                viewModel.cobrar(pedido.id)
                porCobrar = null
            },
            onCerrar = { porCobrar = null }
        )
    }
}

@Composable
private fun FilaHistorial(pedido: Pedido, onClick: () -> Unit, modifier: Modifier) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val (punto, etiqueta, fondo, texto) = visualDe(pedido)
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        color = Blanco,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 1.dp
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).background(punto, CircleShape))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(pedido.cliente, fontSize = 15.sp)
                Text(
                    "${pedido.repartidorNombre ?: "Sin asignar"} · ${pedido.creadoEn.hora()}",
                    fontSize = 12.sp,
                    color = suave
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (pedido.estado == EstadoPedido.CANCELADO) "—" else pedido.total.comoPesos(),
                    fontSize = 15.sp
                )
                Spacer(Modifier.height(2.dp))
                Pastilla(etiqueta, fondo, texto)
            }
        }
    }
}

internal data class Visual(val punto: Color, val etiqueta: String, val fondo: Color, val texto: Color)

private fun visualDe(pedido: Pedido): Visual = when {
    pedido.estado == EstadoPedido.ENTREGADO && pedido.pagado ->
        Visual(Verde, "Pagado", VerdeSuave, Cafe)
    pedido.estado == EstadoPedido.ENTREGADO ->
        Visual(Rojo, "Falta pago", RojoSuave, Rojo)
    pedido.estado == EstadoPedido.CANCELADO ->
        Visual(Color(0xFFB9B2A0), "Cancelado", GrisCalido, CafeSuave)
    else -> Visual(
        Amarillo,
        pedido.estado.etiqueta.replaceFirstChar { it.uppercase() },
        AmarilloSuave,
        Cafe
    )
}

// ---------- Corte ----------

@Composable
private fun Corte(viewModel: HistorialViewModel, pendiente: Long) {
    val dia by viewModel.diaCorte.collectAsStateWithLifecycle()
    val corte by viewModel.corte.collectAsStateWithLifecycle()
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val esHoy = dia >= inicioDelDia(System.currentTimeMillis())
    val porRepartidor = corte.cobrados
        .groupBy { it.repartidorNombre ?: "Sin repartidor" }
        .map { (nombre, lista) -> Triple(nombre, lista.sumOf { it.total }, lista) }
        .sortedByDescending { it.second }
    val mayor = porRepartidor.maxOfOrNull { it.second } ?: 1L

    LazyColumn(
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "dia") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Flecha(IconoIzquierda, "Día anterior", true) { viewModel.moverCorte(-1) }
                Text(
                    dia.etiquetaDia(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Flecha(IconoDerecha, "Día siguiente", !esHoy) { viewModel.moverCorte(1) }
            }
        }
        item(key = "total") {
            Surface(
                color = Blanco,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Cobrado", fontSize = 13.sp, color = suave)
                    Text(corte.total.comoPesos(), fontSize = 36.sp)
                    Text(
                        "${corte.entregas} ${if (corte.entregas == 1) "entrega" else "entregas"}" +
                            " · ${corte.cancelados} " +
                            (if (corte.cancelados == 1) "cancelado" else "cancelados"),
                        fontSize = 13.sp,
                        color = suave
                    )
                }
            }
        }
        item(key = "desglose") {
            Column {
                // Las tres tarjetas conservan la misma altura
                Row(
                    Modifier.height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val igual = Modifier.weight(1f).fillMaxHeight()
                    Cifra("Efectivo", corte.efectivo.comoPesos(), Amarillo, Cafe, igual)
                    Cifra("Transferencia", corte.transferencia.comoPesos(), Verde, Cafe, igual)
                    Cifra("Por cobrar del día", corte.porCobrarDia.comoPesos(), Rojo, Blanco, igual)
                }
                Text(
                    "Deuda total acumulada: ${pendiente.comoPesos()}",
                    fontSize = 12.sp,
                    color = suave,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, end = 4.dp)
                )
            }
        }
        if (!corte.cargando && corte.cobrados.isEmpty()) {
            item(key = "vacio") {
                EstadoVacio(
                    if (corte.error) "No se pudo cargar el corte."
                    else "Sin cobros este día."
                )
            }
        } else {
            item(key = "titulo") {
                Text("Por repartidor", fontSize = 13.sp, color = Rojo, modifier = Modifier.padding(start = 4.dp))
            }
            item(key = "repartidores") {
                Surface(
                    color = Blanco,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        porRepartidor.forEach { (nombre, total, lista) ->
                            val efectivo = lista
                                .filter { it.formaPago.name == "EFECTIVO" }
                                .sumOf { it.total }
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(nombre, fontSize = 16.sp)
                                        Text(
                                            "${lista.size} ${if (lista.size == 1) "cobro" else "cobros"}" +
                                                " · efectivo ${efectivo.comoPesos()}",
                                            fontSize = 12.sp,
                                            color = suave
                                        )
                                    }
                                    Text(total.comoPesos(), fontSize = 18.sp)
                                }
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(GrisCalido)
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth(total.toFloat() / mayor)
                                            .height(4.dp)
                                            .background(Verde)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Cifra(etiqueta: String, valor: String, fondo: Color, texto: Color, modifier: Modifier) {
    Surface(modifier = modifier, color = fondo, contentColor = texto, shape = RoundedCornerShape(14.dp)) {
        Column(
            Modifier.padding(vertical = 10.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(etiqueta, fontSize = 12.sp, textAlign = TextAlign.Center)
            Text(valor, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun Flecha(
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    descripcion: String,
    activa: Boolean,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(GrisCalido)
            .then(if (activa) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icono,
            descripcion,
            Modifier.size(18.dp),
            tint = if (activa) Cafe else CafeSuave.copy(alpha = 0.35f)
        )
    }
}

// ---------- Piezas comunes ----------

@Composable
private fun Chip(
    texto: String,
    activo: Boolean,
    colorActivo: Color,
    textoActivo: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (activo) colorActivo else Blanco,
        contentColor = if (activo) textoActivo else Cafe
    ) {
        Text(texto, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
    }
}

@Composable
private fun Pastilla(texto: String, fondo: Color, color: Color) {
    Surface(color = fondo, contentColor = color, shape = RoundedCornerShape(50)) {
        Text(texto, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}
