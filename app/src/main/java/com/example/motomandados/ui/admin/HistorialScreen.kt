package com.example.motomandados.ui.admin

import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import com.example.motomandados.ui.common.compartirTexto
import androidx.compose.foundation.layout.ColumnScope
import com.example.motomandados.data.model.Turno
import com.example.motomandados.ui.common.IconoChat
import com.example.motomandados.ui.common.IconoPdf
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import android.widget.Toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
private val VerdeFondo = Color(0xFFEAF3DF)

@Composable
fun HistorialScreen(
    viewModel: HistorialViewModel = viewModel(factory = AppViewModelFactory)
) {
    // Abre en "Todos"
    var seccion by rememberSaveable { mutableIntStateOf(1) }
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

        val semana = filtro.periodo == Periodo.SEMANA
        if (semana) {
            ResumenSemana(estado.pedidos)
        } else {
            val titulo = when (filtro.periodo) {
                Periodo.HOY -> "Hoy"
                Periodo.AYER -> "Ayer"
                else -> filtro.dia.fechaCorta()
            }
            Text(
                "$titulo · ${cuantosPedidos(estado.pedidos.size)}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp)
            )
        }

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
            if (semana) {
                estado.pedidos.groupBy { inicioDelDia(it.creadoEn) }.forEach { (dia, lista) ->
                    item(key = "dia-$dia") { EncabezadoDia(dia, lista) }
                    items(lista, key = { it.id }) { pedido ->
                        FilaHistorial(pedido, onClick = { abierto = pedido.id }, Modifier.animateItem())
                    }
                }
            } else {
                items(estado.pedidos, key = { it.id }) { pedido ->
                    FilaHistorial(pedido, onClick = { abierto = pedido.id }, Modifier.animateItem())
                }
            }
        }
    }

    val turnosAbiertos by viewModel.turnosAbiertos.collectAsStateWithLifecycle()
    estado.pedidos.firstOrNull { it.id == abierto }?.let { pedido ->
        PanelHistorial(
            pedido,
            visual = visualDe(pedido),
            onCobrar = { porCobrar = pedido.id },
            onCorregir = if ((pedido.estado == EstadoPedido.ENTREGADO ||
                    pedido.estado == EstadoPedido.CANCELADO) &&
                pedido.compraPagada != null &&
                pedido.turnoId?.let { it in turnosAbiertos } == true
            ) {
                { viewModel.corregirCompra(pedido.id, it) }
            } else null,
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
            val cancelado = pedido.estado == EstadoPedido.CANCELADO
            Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
                Text(pedido.cliente, fontSize = 15.sp)
                Text(
                    "${pedido.repartidorNombre ?: "Sin asignar"} · ${pedido.creadoEn.hora()}",
                    fontSize = 12.sp,
                    color = suave
                )
                if (!cancelado) {
                    Text(
                        "Compra ${pedido.compra.comoPesos()} · Total ${pedido.total.comoPesos()}",
                        fontSize = 12.sp,
                        color = suave
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Envío", fontSize = 11.sp, color = suave)
                Text(
                    if (cancelado) "—" else pedido.costoEnvio.comoPesos(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
                Pastilla(etiqueta, fondo, texto)
            }
        }
    }
}

private fun cuantosPedidos(n: Int) = "$n ${if (n == 1) "pedido" else "pedidos"}"

// Envíos de pedidos entregados, estén cobrados o no
private fun enviosEntregados(lista: List<Pedido>): Long =
    lista.filter { it.estado == EstadoPedido.ENTREGADO }.sumOf { it.costoEnvio }

@Composable
private fun ResumenSemana(pedidos: List<Pedido>) {
    Surface(
        color = VerdeFondo,
        contentColor = Cafe,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Envíos de los últimos 7 días", fontSize = 13.sp)
                Text(cuantosPedidos(pedidos.size), fontSize = 12.sp, color = CafeSuave)
            }
            Text(enviosEntregados(pedidos).comoPesos(), fontSize = 22.sp)
        }
    }
}

@Composable
private fun EncabezadoDia(dia: Long, lista: List<Pedido>) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            dia.encabezadoDia(),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(
            "${cuantosPedidos(lista.size)} · envíos ${enviosEntregados(lista).comoPesos()}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
    val cierre by viewModel.cierre.collectAsStateWithLifecycle()
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val esHoy = dia >= inicioDelDia(System.currentTimeMillis())
    var confirmar by rememberSaveable { mutableStateOf(false) }
    // Evita mostrar o guardar cifras del día anterior mientras cambia
    val listo = !corte.cargando && corte.dia == dia && cierre.dia == dia
    // Incluye a quien tiene caja aunque no haya cobrado
    val cobros = corte.cobrados.groupBy { it.repartidorNombre ?: "Sin repartidor" }
    val porRepartidor = (cobros.keys + corte.cajas.map { it.repartidorNombre })
        .map { nombre -> nombre to cobros[nombre].orEmpty() }
        .sortedByDescending { (_, lista) -> lista.sumOf { it.costoEnvio } }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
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
            item(key = "ganancia") { Ganancia(corte) }
            item(key = "desglose") {
                Column {
                    TarjetaCorte {
                        LineaCorte("Cobrado a clientes", corte.total.comoPesos())
                        LineaCorte("Efectivo", corte.efectivo.comoPesos())
                        LineaCorte("Transferencia", corte.transferencia.comoPesos())
                        LineaCorte("Por cobrar del día", corte.porCobrarDia.comoPesos())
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
            if (!corte.cargando && porRepartidor.isEmpty()) {
                item(key = "vacio") {
                    EstadoVacio(
                        if (corte.error) "No se pudo cargar el corte."
                        else "Sin cobros este día."
                    )
                }
            } else {
                item(key = "titulo") { TituloSeccion("Por repartidor") }
                item(key = "repartidores") {
                    TarjetaCorte(separacion = 12) {
                        porRepartidor.forEach { (nombre, lista) ->
                            FilaRepartidor(
                                nombre,
                                lista,
                                corte.cajas.filter { it.repartidorNombre == nombre }
                            )
                        }
                    }
                }
            }
            if (corte.cobrados.isNotEmpty()) {
                item(key = "titulo-envios") { TituloSeccion("Envíos del día") }
                item(key = "envios") {
                    TarjetaCorte {
                        corte.cobrados.sortedByDescending { it.cobradoEn }.forEachIndexed { i, pedido ->
                            if (i > 0) HorizontalDivider(color = GrisCalido)
                            FilaEnvio(pedido)
                        }
                    }
                }
            }
        }
        if (listo && !corte.error) {
            PieCorte(corte, cierre, onCerrar = { confirmar = true })
        }
    }

    if (confirmar && listo) {
        val actualizar = cierre.guardado != null
        val deCuando = if (esHoy) "de hoy" else "del ${dia.fechaCorta()}"
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("¿${if (actualizar) "Actualizar" else "Cerrar"} el corte $deCuando?") },
            text = {
                Text(
                    "Ganancia ${corte.ganancia.comoPesos()}, gastos ${corte.gastos.comoPesos()}, " +
                        "queda ${conSigno(corte.queda)}. El corte queda guardado con la fecha y hora."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.cerrarCorte(corte)
                    confirmar = false
                }) { Text(if (actualizar) "Actualizar corte" else "Cerrar corte", color = Cafe) }
            },
            dismissButton = {
                TextButton(onClick = { confirmar = false }) { Text("Cancelar", color = CafeSuave) }
            }
        )
    }
}

private fun conSigno(importe: Long): String =
    if (importe < 0) "− ${(-importe).comoPesos()}" else importe.comoPesos()

@Composable
private fun Ganancia(corte: CorteUi) {
    Surface(
        color = VerdeFondo,
        contentColor = Cafe,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Ganancia del día (envíos)", fontSize = 13.sp)
            Text(corte.ganancia.comoPesos(), fontSize = 40.sp)
            val envios = corte.cobrados.size
            Text(
                "$envios ${if (envios == 1) "envío" else "envíos"} · ${corte.cancelados} " +
                    if (corte.cancelados == 1) "cancelado" else "cancelados",
                fontSize = 12.sp,
                color = CafeSuave
            )
            HorizontalDivider(
                Modifier.padding(top = 10.dp, bottom = 4.dp),
                color = Verde.copy(alpha = 0.4f)
            )
            LineaCorte("Gastos", "− ${corte.gastos.comoPesos()}")
            LineaCorte("Queda al negocio", conSigno(corte.queda), destacada = true)
        }
    }
}

@Composable
private fun LineaCorte(etiqueta: String, valor: String, destacada: Boolean = false) {
    val peso = if (destacada) FontWeight.Medium else FontWeight.Normal
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            etiqueta,
            fontSize = 13.sp,
            fontWeight = peso,
            color = if (destacada) Cafe else CafeSuave,
            modifier = Modifier.weight(1f)
        )
        Text(valor, fontSize = 13.sp, fontWeight = peso, color = Cafe)
    }
}

@Composable
private fun TarjetaCorte(separacion: Int = 0, contenido: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = Blanco,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(separacion.dp),
            content = contenido
        )
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(texto, fontSize = 13.sp, color = Rojo, modifier = Modifier.padding(start = 4.dp))
}

@Composable
private fun FilaRepartidor(nombre: String, lista: List<Pedido>, cajas: List<Turno>) {
    // Lo que el repartidor cobró al entregar
    val cobrado = lista.filter { it.cobradoAlEntregar }.sumOf { it.total }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(nombre, fontSize = 16.sp)
                Text(
                    "${lista.size} ${if (lista.size == 1) "envío" else "envíos"}" +
                        " · cobró ${cobrado.comoPesos()}",
                    fontSize = 12.sp,
                    color = CafeSuave
                )
            }
            Text(lista.sumOf { it.costoEnvio }.comoPesos(), fontSize = 18.sp)
        }
        cajas.forEach { EstadoCaja(it) }
    }
}

@Composable
private fun FilaEnvio(pedido: Pedido) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(pedido.cliente, fontSize = 14.sp)
            Text(
                "${pedido.repartidorNombre ?: "Sin repartidor"} · ${pedido.cobradoEn.hora()}" +
                    " · ${pedido.formaPago.etiqueta}",
                fontSize = 12.sp,
                color = CafeSuave
            )
        }
        Text(pedido.costoEnvio.comoPesos(), fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

// Botón fijo para cerrar o actualizar el corte del día
@Composable
private fun PieCorte(corte: CorteUi, cierre: CierreUi, onCerrar: () -> Unit) {
    val guardado = cierre.guardado
    val sinCambios = guardado != null && guardado.copy(cerradoEn = 0) == corte.paraGuardar()
    val modificador = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 10.dp)
    when {
        cierre.error || corte.sinCajas -> Aviso("No se pudo leer el corte. Revisa las reglas.", modificador)
        guardado != null && sinCambios -> {
            val cuando = if (inicioDelDia(guardado.cerradoEn) == corte.dia) guardado.cerradoEn.hora()
            else "${guardado.cerradoEn.fechaCorta()} ${guardado.cerradoEn.hora()}"
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var generando by remember { mutableStateOf(false) }
            Column(modificador) {
                Surface(
                    color = GrisCalido,
                    contentColor = Cafe,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "✓ Corte cerrado · $cuando",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { context.compartirTexto(resumenCorte(corte)) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Verde),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Verde.copy(alpha = 0.12f),
                            contentColor = Cafe
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(IconoChat, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("WhatsApp")
                    }
                    OutlinedButton(
                        onClick = {
                            if (!generando) {
                                generando = true
                                scope.launch {
                                    try {
                                        val archivo = withContext(Dispatchers.IO) {
                                            generarCortePdf(context, corte, guardado.cerradoEn)
                                        }
                                        context.compartirPdf(
                                            archivo,
                                            "Corte · ${corte.dia.diaLargo()}"
                                        )
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "No se pudo generar el PDF",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } finally {
                                        generando = false
                                    }
                                }
                            }
                        },
                        enabled = !generando,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Borde),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Amarillo.copy(alpha = 0.35f),
                            contentColor = Cafe
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(IconoPdf, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (generando) "Generando…" else "PDF")
                    }
                }
            }
        }
        guardado == null && corte.vacio -> Unit
        else -> Column(modificador) {
            val motivo = when {
                cierre.cajasAbiertas == 1 -> "Falta cerrar 1 caja."
                cierre.cajasAbiertas > 1 -> "Faltan cerrar ${cierre.cajasAbiertas} cajas."
                cierre.enCamino == 1 -> "Hay 1 pedido en camino."
                cierre.enCamino > 1 -> "Hay ${cierre.enCamino} pedidos en camino."
                else -> null
            }
            motivo?.let { Aviso(it, Modifier.fillMaxWidth().padding(bottom = 6.dp)) }
            Button(
                onClick = onCerrar,
                enabled = motivo == null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Rojo,
                    contentColor = Blanco,
                    disabledContainerColor = GrisCalido,
                    disabledContentColor = CafeSuave
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Text(if (guardado == null) "Cerrar corte" else "Actualizar corte")
            }
        }
    }
}

private fun resumenCorte(c: CorteUi): String =
    "Corte · ${c.dia.diaLargo()}\n" +
        "Envíos: ${c.cobrados.size}\n" +
        "Ganancia: ${c.ganancia.comoPesos()}\n" +
        "Gastos: ${c.gastos.comoPesos()}\n" +
        "Queda: ${conSigno(c.queda)}\n\n" +
        "Cobrado: ${c.total.comoPesos()}\n" +
        "Efectivo: ${c.efectivo.comoPesos()}\n" +
        "Transferencia: ${c.transferencia.comoPesos()}\n" +
        "Por cobrar: ${c.porCobrarDia.comoPesos()}"

@Composable
private fun Aviso(texto: String, modifier: Modifier) {
    Text(texto, fontSize = 12.sp, color = CafeSuave, textAlign = TextAlign.Center, modifier = modifier)
}

@Composable
private fun EstadoCaja(turno: Turno) {
    val diferencia = turno.entregado - turno.esperado
    val texto = when {
        turno.abierta -> "Caja abierta"
        diferencia < 0 -> "Caja cerrada · entregó ${turno.entregado.comoPesos()} · " +
            "faltaron ${(-diferencia).comoPesos()}"
        diferencia > 0 -> "Caja cerrada · entregó ${turno.entregado.comoPesos()} · " +
            "sobraron ${diferencia.comoPesos()}"
        else -> "Caja cerrada · entregó ${turno.entregado.comoPesos()} · completo"
    }
    Column(Modifier.padding(top = 5.dp)) {
        Text(
            texto,
            fontSize = 12.sp,
            color = if (!turno.abierta && diferencia < 0) Rojo else CafeSuave
        )
        if (turno.observaciones.isNotBlank()) {
            Text(turno.observaciones, fontSize = 12.sp, color = CafeSuave)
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
