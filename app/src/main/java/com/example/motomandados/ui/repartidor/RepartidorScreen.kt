package com.example.motomandados.ui.repartidor

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableIntStateOf
import com.example.motomandados.ui.admin.Cifra
import com.example.motomandados.ui.admin.Segmentos
import com.example.motomandados.ui.admin.hora
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.ResumenCaja
import com.example.motomandados.ui.common.AppViewModelFactory
import com.example.motomandados.ui.common.EstadoVacio
import com.example.motomandados.ui.common.IconoChat
import com.example.motomandados.ui.common.aCentavos
import com.example.motomandados.ui.common.comoCampo
import com.example.motomandados.ui.common.comoPesos
import com.example.motomandados.ui.common.enviarWhatsApp
import com.example.motomandados.ui.common.llamar
import com.example.motomandados.ui.common.verEnMapa
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.CafeSuave
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde

private val Salvia = Color(0xFFF1F5E7)
private val AmarilloSuave = Color(0xFFFDF2BC)
private val VerdeSuave = Color(0xFFEAF3DF)

@Composable
fun RepartidorScreen(viewModel: RepartidorViewModel = viewModel(factory = AppViewModelFactory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var porCobrar by rememberSaveable { mutableStateOf<String?>(null) }
    var porSalir by rememberSaveable { mutableStateOf<String?>(null) }
    var seccion by rememberSaveable { mutableIntStateOf(0) }
    val miDia by viewModel.miDia.collectAsStateWithLifecycle()
    var elegido by rememberSaveable { mutableStateOf<String?>(null) }
    var tocado by rememberSaveable { mutableStateOf(false) }
    // Hasta que se toca algo, se abre solo el pedido que va en camino
    val abierto =
        if (tocado) elegido
        else state.pedidos.firstOrNull { it.estado == EstadoPedido.EN_CAMINO }?.id

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Segmentos(
            etiquetas = listOf("Pendientes", "Mi día"),
            seleccion = seccion,
            insignia = 0,
            onElegir = { seccion = it },
            modifier = Modifier.padding(top = 8.dp)
        )
        if (seccion == 1) {
            MiDia(miDia, Modifier.weight(1f))
        } else {
            // Las tarjetas se reacomodan y desvanecen al entregar
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.caja?.let { caja ->
                    item(key = "caja") {
                        if (caja.conCaja) TarjetaCaja(caja) else CajaCerrada()
                    }
                }
                item(key = "titulo") {
                    Row(Modifier.padding(start = 2.dp, top = 4.dp)) {
                        Text(
                            "Pedidos",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Rojo,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${miDia.entregas.size} " +
                                (if (miDia.entregas.size == 1) "entregado" else "entregados") +
                                " · ${state.pedidos.size} " +
                                (if (state.pedidos.size == 1) "pendiente" else "pendientes"),
                            fontSize = 12.sp,
                            color = CafeSuave
                        )
                    }
                }
                if (!state.cargando && state.pedidos.isEmpty()) {
                    item(key = "vacio") {
                        EstadoVacio(
                            if (state.error) "No se pudieron cargar los pedidos."
                            else "Sin pedidos asignados por ahora."
                        )
                    }
                }
                items(state.pedidos, key = { it.id }) { pedido ->
                    DetallePedido(
                        pedido,
                        abierto = abierto == pedido.id,
                        puedeSalir = state.caja?.conCaja == true,
                        onAlternar = {
                            tocado = true
                            elegido = if (abierto == pedido.id) null else pedido.id
                        },
                        onAccion = {
                            when (pedido.estado) {
                                EstadoPedido.ASIGNADO -> porSalir = pedido.id
                                EstadoPedido.EN_CAMINO -> porCobrar = pedido.id
                                else -> Unit
                            }
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    // Si el pedido se cancela mientras tanto, el panel se cierra solo
    state.pedidos.firstOrNull { it.id == porCobrar }?.let { pedido ->
        PanelCobro(
            pedido,
            enMano = state.caja?.takeIf { it.conCaja }?.enMano,
            onEntregar = { pagado, forma ->
                porCobrar = null
                viewModel.entregar(pedido, pagado, forma)
            },
            onCerrar = { porCobrar = null }
        )
    }

    state.pedidos.firstOrNull { it.id == porSalir }?.let { pedido ->
        PanelSalida(
            pedido,
            enMano = state.caja?.enMano ?: 0,
            onSalir = { pagado ->
                porSalir = null
                viewModel.salirEnCamino(pedido, pagado)
            },
            onCerrar = { porSalir = null }
        )
    }
}

// Cerrado muestra lo esencial; la pestaña despliega el resto
@Composable
private fun DetallePedido(
    pedido: Pedido,
    abierto: Boolean,
    puedeSalir: Boolean,
    onAlternar: () -> Unit,
    onAccion: () -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val enCamino = pedido.estado == EstadoPedido.EN_CAMINO
    // Asignado y sin compra registrada: los importes son estimados
    val porComprar = pedido.estado == EstadoPedido.ASIGNADO && pedido.compraPagada == null
    val fondoEstado by animateColorAsState(
        if (enCamino) Verde else Amarillo, tween(400), label = "estado"
    )
    val giro by animateFloatAsState(if (abierto) 180f else 0f, tween(300), label = "giro")

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Blanco,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp
    ) {
        Column(Modifier.animateContentSize()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Salvia)
                    .clickable(onClick = onAlternar)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Etiqueta(if (enCamino) "En camino" else "Asignado", fondoEstado)
                    Text(
                        pedido.tipo.etiqueta,
                        fontSize = 11.sp,
                        color = suave,
                        modifier = Modifier.padding(start = 8.dp).weight(1f)
                    )
                    if (pedido.total > 0) {
                        Text(
                            if (porComprar) "~" + pedido.total.corto() else pedido.total.comoPesos(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Row(
                    Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(pedido.cliente, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (pedido.origen.isBlank()) pedido.direccion
                            else "${pedido.origen} → ${pedido.direccion}",
                            fontSize = 12.sp,
                            color = suave,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (pedido.telefono.isNotBlank()) {
                        Redondo(Icons.Outlined.Phone, "Llamar", Blanco) {
                            context.llamar(pedido.telefono)
                        }
                        Redondo(IconoChat, "WhatsApp", Blanco) {
                            context.enviarWhatsApp(pedido.telefono)
                        }
                    }
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (abierto) "Cerrar detalle" else "Ver detalle",
                        tint = suave,
                        modifier = Modifier.rotate(giro)
                    )
                }
                if (porComprar && pedido.costoCompra > 0) {
                    Surface(
                        color = AmarilloSuave,
                        shape = CircleShape,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Text(
                            "Lleva ~${pedido.costoCompra.corto()} para la compra",
                            fontSize = 11.sp,
                            color = CafeSuave,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = abierto,
                enter = expandVertically(tween(300)) + fadeIn(tween(300)),
                exit = shrinkVertically(tween(250)) + fadeOut(tween(150))
            ) {
                Column(Modifier.padding(12.dp)) {
                    if (pedido.origen.isNotBlank()) {
                        // Ruta en orden: cada lugar abre el mapa
                        Parada(1, Amarillo, Cafe, "Recoger en", pedido.origen, pedido.detalle) {
                            context.verEnMapa(pedido.origen)
                        }
                        Parada(2, Rojo, Blanco, "Entregar en", pedido.direccion, pedido.referencias) {
                            context.verEnMapa(pedido.direccion)
                        }
                    } else {
                        // La dirección abre el mapa
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { context.verEnMapa(pedido.direccion) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Place,
                                contentDescription = "Ver en mapa",
                                modifier = Modifier.size(18.dp),
                                tint = Rojo
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    pedido.direccion,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = TextDecoration.Underline
                                )
                                if (pedido.referencias.isNotBlank()) {
                                    Text(pedido.referencias, fontSize = 12.sp, color = suave)
                                }
                            }
                        }
                        if (pedido.detalle.isNotBlank()) {
                            Text(
                                "Pedido",
                                fontSize = 11.sp,
                                color = suave,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                            Text(pedido.detalle, fontSize = 14.sp)
                        }
                    }
                    if (pedido.total > 0) Ticket(pedido)
                    Spacer(Modifier.height(12.dp))
                    BotonAccion(enCamino, activo = enCamino || puedeSalir, onClick = onAccion)
                }
            }
        }
    }
}

@Composable
private fun Parada(
    numero: Int,
    fondo: Color,
    color: Color,
    titulo: String,
    lugar: String,
    nota: String,
    onClick: () -> Unit
) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(22.dp).background(fondo, CircleShape),
            contentAlignment = Alignment.Center
        ) { Text("$numero", fontSize = 12.sp, color = color) }
        Column(Modifier.weight(1f)) {
            Text(titulo, fontSize = 11.sp, color = suave)
            Text(
                lugar,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = TextDecoration.Underline
            )
            if (nota.isNotBlank()) Text(nota, fontSize = 12.sp, color = suave)
        }
    }
}

@Composable
private fun Etiqueta(texto: String, fondo: Color) {
    Surface(color = fondo, contentColor = Cafe, shape = CircleShape) {
        Text(
            texto,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun Redondo(icono: ImageVector, descripcion: String, fondo: Color, onClick: () -> Unit) {
    Surface(color = fondo, shape = CircleShape) {
        IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
            Icon(icono, descripcion, Modifier.size(18.dp), tint = Cafe)
        }
    }
}

// Desglose con línea de corte, como un recibo
@Composable
private fun Ticket(pedido: Pedido) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.fillMaxWidth().padding(vertical = 10.dp).height(2.dp)) {
        drawLine(
            GrisCalido,
            Offset(0f, size.height / 2),
            Offset(size.width, size.height / 2),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
        )
    }
    val compra = if (pedido.compraPagada != null) "Pagaste en tienda" else "Compra aprox."
    listOf(compra to pedido.compra, "Envío" to pedido.costoEnvio).forEach { (nombre, valor) ->
        Row {
            Text(nombre, fontSize = 12.sp, color = suave, modifier = Modifier.weight(1f))
            Text(valor.comoPesos(), fontSize = 12.sp, color = suave)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (pedido.formaPago == FormaPago.EFECTIVO) "Cobrar en efectivo"
            else "Cobrar por transferencia",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(pedido.total.comoPesos(), fontSize = 26.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BotonAccion(enCamino: Boolean, activo: Boolean, onClick: () -> Unit) {
    val fondo by animateColorAsState(if (enCamino) Rojo else Verde, tween(400), label = "fondo")
    val texto by animateColorAsState(if (enCamino) Blanco else Cafe, tween(400), label = "texto")

    Button(
        onClick = onClick,
        enabled = activo,
        colors = ButtonDefaults.buttonColors(
            containerColor = fondo,
            contentColor = texto,
            disabledContainerColor = GrisCalido,
            disabledContentColor = CafeSuave
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(46.dp)
    ) {
        AnimatedContent(
            targetState = enCamino,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(150)) },
            label = "accion"
        ) { entregar ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (entregar) {
                    Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (entregar) "Marcar entregado" else "Salir en camino  →", fontSize = 14.sp)
            }
        }
    }
}

// Confirma el cobro y cómo pagó el cliente
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PanelCobro(
    pedido: Pedido,
    enMano: Long?,
    onEntregar: (Boolean, FormaPago) -> Unit,
    onCerrar: () -> Unit
) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val forma = RoundedCornerShape(14.dp)
    var pago by rememberSaveable(pedido.id) { mutableStateOf(pedido.formaPago) }
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Blanco
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Cobrar a ${pedido.cliente}", fontSize = 13.sp, color = suave)
            Text(pedido.total.comoPesos(), fontSize = 48.sp, fontWeight = FontWeight.Light)
            Surface(color = AmarilloSuave, shape = CircleShape) {
                Text(
                    "Compra ${pedido.compra.comoPesos()} + " +
                        "Envío ${pedido.costoEnvio.comoPesos()}",
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
            Text(
                "¿Cómo te pagó?",
                fontSize = 12.sp,
                color = suave,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp)
            )
            Segmentos(
                etiquetas = FormaPago.entries.map { it.etiqueta },
                seleccion = pago.ordinal,
                insignia = 0,
                onElegir = { pago = FormaPago.entries[it] },
                modifier = Modifier
            )
            // Solo el efectivo entra a su caja
            if (pago == FormaPago.EFECTIVO && enMano != null) {
                Text(
                    "Tu caja: ${enMano.comoPesos()} → ${(enMano + pedido.total).comoPesos()}",
                    fontSize = 12.sp,
                    color = suave,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            Button(
                onClick = { onEntregar(true, pago) },
                colors = ButtonDefaults.buttonColors(containerColor = Verde, contentColor = Cafe),
                shape = forma,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(48.dp)
            ) {
                Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cobrado y entregado")
            }
            OutlinedButton(
                onClick = { onEntregar(false, pago) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rojo),
                shape = forma,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)
            ) { Text("Entregado, falta el pago") }
            TextButton(
                onClick = onCerrar,
                colors = ButtonDefaults.textButtonColors(contentColor = suave)
            ) { Text("Cancelar") }
        }
    }
}

// Resumen de lo entregado hoy
@Composable
private fun MiDia(estado: MiDiaUi, modifier: Modifier) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    // Entregas agrupadas por caja, de la más antigua a la más reciente
    val cajas = estado.entregas.groupBy { it.turnoId }.values
        .sortedBy { grupo -> grupo.minOf { it.entregadoEn } }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "envios") {
            Surface(
                color = VerdeSuave,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Envíos de hoy", fontSize = 13.sp)
                    Text("${estado.entregas.size}", fontSize = 44.sp)
                    Text(
                        "Envíos cobrados ${estado.enviosCobrados.comoPesos()}",
                        fontSize = 13.sp,
                        color = CafeSuave
                    )
                }
            }
        }
        item(key = "cifras") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tercio = Modifier.weight(1f)
                Cifra("Efectivo", estado.efectivo.comoPesos(), Amarillo, Cafe, tercio)
                Cifra("Transferencia", estado.transferencia.comoPesos(), Verde, Cafe, tercio)
                Cifra("Falta pago", estado.faltaPago.comoPesos(), Rojo, Blanco, tercio)
            }
        }
        if (!estado.cargando && estado.entregas.isEmpty()) {
            item(key = "vacio") {
                EstadoVacio(
                    if (estado.error) "No se pudo cargar tu día."
                    else "Todavía no hay entregas hoy."
                )
            }
        }
        cajas.forEachIndexed { n, lista ->
        // Con más de una caja en el día, cada grupo lleva su encabezado
        if (cajas.size > 1) item(key = "caja$n") {
            Text(
                "Caja ${n + 1} · ${lista.size} ${if (lista.size == 1) "entrega" else "entregas"}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Rojo,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }
        items(lista, key = { it.id }) { pedido ->
            val (etiqueta, fondo, color) = when {
                !pedido.pagado -> Triple("Falta pago", Rojo.copy(alpha = 0.10f), Rojo)
                !pedido.cobradoAlEntregar -> Triple("Pagado después", GrisCalido, CafeSuave)
                pedido.formaPago == FormaPago.EFECTIVO -> Triple("Efectivo", AmarilloSuave, Cafe)
                else -> Triple("Transferencia", Verde.copy(alpha = 0.28f), Cafe)
            }
            Surface(
                color = Blanco,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(pedido.cliente, fontSize = 15.sp)
                        Text(pedido.entregadoEn.hora(), fontSize = 12.sp, color = suave)
                        Surface(
                            color = fondo,
                            contentColor = color,
                            shape = CircleShape,
                            modifier = Modifier.padding(top = 3.dp)
                        ) {
                            Text(
                                etiqueta,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Envío", fontSize = 11.sp, color = suave)
                        Text(
                            pedido.costoEnvio.comoPesos(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text("Compra ${pedido.compra.comoPesos()}", fontSize = 12.sp, color = suave)
                        Text("Total ${pedido.total.comoPesos()}", fontSize = 12.sp, color = suave)
                    }
                }
            }
        }
        }
    }
}

// Dinero que trae el repartidor y cómo se llegó a esa cifra
@Composable
private fun TarjetaCaja(caja: ResumenCaja) {
    Surface(
        color = Blanco,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Dinero en mano", fontSize = 13.sp, color = CafeSuave)
            AnimatedContent(targetState = caja.enMano, label = "enMano") {
                Text(it.comoPesos(), fontSize = 40.sp, fontWeight = FontWeight.Light)
            }
            Linea("Fondo", caja.fondo.comoPesos())
            Linea("Compras pagadas", "− ${caja.compras.comoPesos()}")
            Linea("Cobrado", "+ ${caja.cobrado.comoPesos()}")
            if (caja.gastos > 0) Linea("Gastos", "− ${caja.gastos.comoPesos()}")
            Row(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Mini("Por cobrar", caja.porCobrar, AmarilloSuave, Modifier.weight(1f))
                Mini("Envíos del día", caja.envios, VerdeSuave, Modifier.weight(1f))
            }
            Row(Modifier.padding(top = 10.dp)) {
                Text(
                    "Al cerrar entregas",
                    fontSize = 13.sp,
                    color = CafeSuave,
                    modifier = Modifier.weight(1f)
                )
                Text(caja.alCerrar.comoPesos(), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun CajaCerrada() {
    Surface(
        color = Blanco,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Caja cerrada", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(
                "Pide al admin que la abra para salir en camino.",
                fontSize = 12.sp,
                color = CafeSuave,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun Linea(nombre: String, valor: String) {
    Row(Modifier.padding(top = 3.dp)) {
        Text(nombre, fontSize = 13.sp, color = CafeSuave, modifier = Modifier.weight(1f))
        Text(valor, fontSize = 13.sp)
    }
}

@Composable
private fun Mini(nombre: String, valor: Long, fondo: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(nombre, fontSize = 11.sp, color = CafeSuave)
        Text(valor.comoPesos(), fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

// Registra lo que realmente pagó en la tienda antes de salir
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PanelSalida(
    pedido: Pedido,
    enMano: Long,
    onSalir: (Long) -> Unit,
    onCerrar: () -> Unit
) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    // Vacío a propósito: el repartidor escribe lo que pagó (0 si no hubo compra)
    var monto by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    val pagado = monto.text.takeIf { it.isNotBlank() }?.aCentavos()
    val foco = remember { FocusRequester() }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Blanco
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("¿Cuánto pagaste?", fontSize = 13.sp, color = suave)
            Text("${pedido.cliente} · ${pedido.tipo.etiqueta}", fontSize = 12.sp, color = suave)
            BasicTextField(
                value = monto,
                onValueChange = { monto = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Light,
                    color = Cafe,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.padding(top = 10.dp).width(220.dp).focusRequester(foco),
                decorationBox = { campo ->
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("$", fontSize = 44.sp, fontWeight = FontWeight.Light)
                            Box(Modifier.weight(1f)) { campo() }
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(if (pagado == null) GrisCalido else Rojo)
                        )
                    }
                }
            )
            // Dentro de la hoja: el campo ya está montado cuando se pide el foco
            LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }
            if (pedido.costoCompra > 0) {
                Text(
                    "Estimado por el admin: ${pedido.costoCompra.comoPesos()}",
                    fontSize = 12.sp,
                    color = suave,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Row(
                Modifier.padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(color = GrisCalido, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        "En mano ${enMano.comoPesos()}",
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Text("→", fontSize = 13.sp)
                Surface(color = AmarilloSuave, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        (enMano - (pagado ?: 0)).comoPesos(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
            Text(
                buildAnnotatedString {
                    append("Cobrarás ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                        append(((pagado ?: 0) + pedido.costoEnvio).comoPesos())
                    }
                    withStyle(SpanStyle(color = suave)) {
                        append(" (compra + envío ${pedido.costoEnvio.corto()})")
                    }
                },
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
            Button(
                onClick = { pagado?.let(onSalir) },
                enabled = pagado != null,
                colors = ButtonDefaults.buttonColors(containerColor = Verde, contentColor = Cafe),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp).height(48.dp)
            ) { Text("Recogí, salir en camino  →") }
            TextButton(
                onClick = onCerrar,
                colors = ButtonDefaults.textButtonColors(contentColor = suave)
            ) { Text("Cancelar") }
        }
    }
}

private fun Long.corto(): String = comoPesos().removeSuffix(".00")
