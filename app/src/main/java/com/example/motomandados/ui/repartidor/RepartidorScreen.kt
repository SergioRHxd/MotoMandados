package com.example.motomandados.ui.repartidor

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import com.example.motomandados.ui.common.AppViewModelFactory
import com.example.motomandados.ui.common.EstadoVacio
import com.example.motomandados.ui.common.IconoChat
import com.example.motomandados.ui.common.comoPesos
import com.example.motomandados.ui.common.enviarWhatsApp
import com.example.motomandados.ui.common.llamar
import com.example.motomandados.ui.common.verEnMapa
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde

private val Salvia = Color(0xFFF1F5E7)
private val AmarilloSuave = Color(0xFFFDF2BC)

@Composable
fun RepartidorScreen(viewModel: RepartidorViewModel = viewModel(factory = AppViewModelFactory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var porCobrar by rememberSaveable { mutableStateOf<String?>(null) }
    var elegido by rememberSaveable { mutableStateOf<String?>(null) }
    var tocado by rememberSaveable { mutableStateOf(false) }
    // Hasta que se toca algo, se abre solo el pedido que va en camino
    val abierto =
        if (tocado) elegido
        else state.pedidos.firstOrNull { it.estado == EstadoPedido.EN_CAMINO }?.id

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (!state.cargando && state.pedidos.isEmpty()) {
            EstadoVacio(
                if (state.error) "No se pudieron cargar los pedidos."
                else "Sin pedidos asignados por ahora."
            )
        }
        // Las tarjetas se reacomodan y desvanecen al entregar
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.pedidos, key = { it.id }) { pedido ->
                DetallePedido(
                    pedido,
                    abierto = abierto == pedido.id,
                    onAlternar = {
                        tocado = true
                        elegido = if (abierto == pedido.id) null else pedido.id
                    },
                    onAccion = {
                        when {
                            pedido.estado != EstadoPedido.EN_CAMINO -> viewModel.avanzar(pedido)
                            // Sin importe no hay nada que confirmar
                            pedido.total == 0L -> viewModel.entregar(pedido, pagado = true)
                            else -> porCobrar = pedido.id
                        }
                    },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    // Si el pedido se cancela mientras tanto, el panel se cierra solo
    state.pedidos.firstOrNull { it.id == porCobrar }?.let { pedido ->
        PanelCobro(
            pedido,
            onEntregar = { pagado ->
                porCobrar = null
                viewModel.entregar(pedido, pagado)
            },
            onCerrar = { porCobrar = null }
        )
    }
}

// Cerrado muestra lo esencial; la pestaña despliega el resto
@Composable
private fun DetallePedido(
    pedido: Pedido,
    abierto: Boolean,
    onAlternar: () -> Unit,
    onAccion: () -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val enCamino = pedido.estado == EstadoPedido.EN_CAMINO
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
                        Text(pedido.total.comoPesos(), fontSize = 18.sp, fontWeight = FontWeight.Medium)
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
                            pedido.direccion,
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
            }
            AnimatedVisibility(
                visible = abierto,
                enter = expandVertically(tween(300)) + fadeIn(tween(300)),
                exit = shrinkVertically(tween(250)) + fadeOut(tween(150))
            ) {
                Column(Modifier.padding(12.dp)) {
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
                    if (pedido.total > 0) Ticket(pedido)
                    Spacer(Modifier.height(12.dp))
                    BotonAccion(enCamino, onAccion)
                }
            }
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
    listOf("Compra" to pedido.costoCompra, "Envío" to pedido.costoEnvio).forEach { (nombre, valor) ->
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
private fun BotonAccion(enCamino: Boolean, onClick: () -> Unit) {
    val fondo by animateColorAsState(if (enCamino) Rojo else Verde, tween(400), label = "fondo")
    val texto by animateColorAsState(if (enCamino) Blanco else Cafe, tween(400), label = "texto")

    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = fondo, contentColor = texto),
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

// Confirma el cobro antes de cerrar el pedido
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PanelCobro(pedido: Pedido, onEntregar: (Boolean) -> Unit, onCerrar: () -> Unit) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val forma = RoundedCornerShape(14.dp)
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Blanco
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Cobrar a ${pedido.cliente}", fontSize = 13.sp, color = suave)
            Text(pedido.total.comoPesos(), fontSize = 48.sp, fontWeight = FontWeight.Light)
            Surface(color = AmarilloSuave, shape = CircleShape) {
                Text(
                    "${pedido.formaPago.etiqueta} · Compra ${pedido.costoCompra.comoPesos()} + " +
                        "Envío ${pedido.costoEnvio.comoPesos()}",
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
            Button(
                onClick = { onEntregar(true) },
                colors = ButtonDefaults.buttonColors(containerColor = Verde, contentColor = Cafe),
                shape = forma,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(48.dp)
            ) {
                Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cobrado y entregado")
            }
            OutlinedButton(
                onClick = { onEntregar(false) },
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
