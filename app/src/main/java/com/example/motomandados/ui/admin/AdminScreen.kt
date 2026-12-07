package com.example.motomandados.ui.admin

import androidx.compose.ui.platform.LocalContext
import com.example.motomandados.ui.common.enviarWhatsApp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.produceState
import com.example.motomandados.ui.common.comoPesos
import com.example.motomandados.ui.theme.Crema
import kotlinx.coroutines.delay
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import com.example.motomandados.ui.theme.Amarillo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.Repartidor
import com.example.motomandados.ui.common.AppViewModelFactory
import com.example.motomandados.ui.common.EstadoPunto
import com.example.motomandados.ui.common.EstadoVacio
import com.example.motomandados.ui.common.TarjetaPedido
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde

@Composable
fun AdminScreen(
    onNuevoPedido: () -> Unit,
    onEditar: (String) -> Unit,
    viewModel: AdminViewModel = viewModel(factory = AppViewModelFactory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var seleccionado by rememberSaveable { mutableStateOf<String?>(null) }
    var pedidoAAsignar by rememberSaveable { mutableStateOf<String?>(null) }
    var pedidoACancelar by rememberSaveable { mutableStateOf<String?>(null) }
    var pedidoAEntregar by rememberSaveable { mutableStateOf<String?>(null) }
    val avisoFallido by viewModel.avisoFallido.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var filtro by rememberSaveable { mutableStateOf<EstadoPedido?>(null) }
    val lista = state.pedidos
    val visibles = lista.filter { filtro == null || it.estado == filtro }
    // Actualiza el tiempo de espera de las tarjetas
    val ahora by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            @Composable
            fun contador(estado: EstadoPedido, etiqueta: String, fondo: Color, texto: Color) {
                Contador(
                    total = lista.count { it.estado == estado },
                    etiqueta = etiqueta,
                    fondo = fondo,
                    texto = texto,
                    activo = filtro == estado,
                    onClick = { filtro = if (filtro == estado) null else estado },
                    modifier = Modifier.weight(1f)
                )
            }
            contador(EstadoPedido.SIN_ASIGNAR, "Sin asignar", Rojo, Blanco)
            contador(EstadoPedido.ASIGNADO, "Asignados", Amarillo, Cafe)
            contador(EstadoPedido.EN_CAMINO, "En camino", Verde, Cafe)
        }
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = onNuevoPedido,
            colors = ButtonDefaults.buttonColors(containerColor = Amarillo, contentColor = Cafe),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.fillMaxWidth().height(32.dp)
        ) {
            Text("+ Nuevo pedido", fontSize = 14.sp)
        }

        filtro?.let { estado ->
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Mostrando: ${estado.etiqueta}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "Ver todos",
                    fontSize = 12.sp,
                    color = Rojo,
                    modifier = Modifier.clickable { filtro = null }.padding(4.dp)
                )
            }
        }

        if (!state.cargando && visibles.isEmpty()) {
            EstadoVacio(
                when {
                    state.error -> "No se pudieron cargar los pedidos."
                    lista.isEmpty() -> "No hay pedidos activos por ahora."
                    else -> "No hay pedidos en este estado."
                }
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visibles, key = { it.id }) { pedido ->
                ItemPedido(
                    pedido,
                    ahora = ahora,
                    seleccionado = seleccionado == pedido.id,
                    onClick = { seleccionado = pedido.id },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    // Si el pedido deja de estar activo, el panel se cierra solo
    // Se oculta mientras se elige repartidor
    lista.firstOrNull { it.id == seleccionado && pedidoAAsignar == null && pedidoAEntregar == null }?.let { pedido ->
        PanelPedido(
            pedido = pedido,
            onAsignar = { pedidoAAsignar = pedido.id },
            onEntregar = { pedidoAEntregar = pedido.id },
            onEditar = {
                seleccionado = null
                onEditar(pedido.id)
            },
            onCancelar = { pedidoACancelar = pedido.id },
            onCorregir = { viewModel.corregirCompra(pedido.id, it) },
            onCerrar = { seleccionado = null }
        )
    }

    lista.firstOrNull { it.id == pedidoAEntregar }?.let { pedido ->
        PanelEntrega(
            pedido,
            onEntregar = { pagado, forma ->
                viewModel.entregar(pedido.id, pagado, forma)
                pedidoAEntregar = null
                seleccionado = null
            },
            onCerrar = { pedidoAEntregar = null }
        )
    }

    avisoFallido?.let { aviso ->
        AlertDialog(
            onDismissRequest = { viewModel.cerrarAviso() },
            title = { Text("No se envió el aviso") },
            text = {
                val hecho = if (aviso.cancelado) "quedó cancelado" else "quedó asignado a ${aviso.repartidor}"
                val quien = if (aviso.cancelado) "a ${aviso.repartidor} " else ""
                Text("El pedido sí $hecho, pero ${quien}no le llegó la notificación.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        context.enviarWhatsApp(aviso.telefono, aviso.mensaje)
                        viewModel.cerrarAviso()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Verde, contentColor = Cafe)
                ) { Text("Avisar por WhatsApp") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cerrarAviso() }) { Text("Cerrar") }
            }
        )
    }

    pedidoACancelar?.let { id ->
        DialogoCancelar(
            onConfirmar = { motivo ->
                viewModel.cancelar(id, motivo)
                pedidoACancelar = null
                seleccionado = null
            },
            onCerrar = { pedidoACancelar = null }
        )
    }

    lista.firstOrNull { it.id == pedidoAAsignar }?.let { pedido ->
        PanelAsignar(
            pedido = pedido,
            repartidores = state.repartidores,
            activos = lista,
            onElegir = { repartidor ->
                viewModel.asignar(pedido.id, repartidor)
                pedidoAAsignar = null
                seleccionado = null
            },
            onCerrar = { pedidoAAsignar = null }
        )
    }
}

// El número se desliza al cambiar
@Composable
private fun Contador(
    total: Int,
    etiqueta: String,
    fondo: Color,
    texto: Color,
    activo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Surface(
        onClick = onClick,
        border = if (activo) BorderStroke(2.dp, Cafe) else null,
        modifier = modifier,
        color = fondo,
        contentColor = texto,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = total,
                transitionSpec = {
                    (slideInVertically { it } + fadeIn()) togetherWith
                        (slideOutVertically { -it } + fadeOut())
                },
                label = etiqueta
            ) { Text("$it", fontSize = 24.sp) }
            Text(etiqueta, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ItemPedido(
    pedido: Pedido,
    ahora: Long,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    TarjetaPedido(modifier, seleccionada = seleccionado, onClick = onClick) {
        val suave = MaterialTheme.colorScheme.onSurfaceVariant
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                pedido.tipo.etiqueta.uppercase(),
                fontSize = 11.sp,
                color = suave,
                modifier = Modifier.weight(1f)
            )
            EstadoPunto(pedido.estado, pedido.repartidorNombre)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(pedido.cliente, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Outlined.Place, contentDescription = null, Modifier.size(14.dp), tint = suave)
                    Text(pedido.direccion, fontSize = 12.sp, color = suave)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (pedido.total > 0) {
                    Text(pedido.total.comoPesos(), fontSize = 17.sp, fontWeight = FontWeight.Medium)
                }
                val minutos = (ahora - pedido.creadoEn).coerceAtLeast(0) / 60_000
                val urge = pedido.estado == EstadoPedido.SIN_ASIGNAR && minutos >= 15
                Text(
                    when {
                        minutos < 1 -> "ahora"
                        minutos < 60 -> "hace $minutos min"
                        minutos < 1_440 -> "hace ${minutos / 60} h"
                        else -> pedido.creadoEn.fechaCorta()
                    },
                    fontSize = 11.sp,
                    color = if (urge) Rojo else suave,
                    fontWeight = if (urge) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun DialogoCancelar(onConfirmar: (String) -> Unit, onCerrar: () -> Unit) {
    var motivo by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Cancelar pedido") },
        text = {
            OutlinedTextField(
                value = motivo,
                onValueChange = { motivo = it },
                label = { Text("Motivo") }
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirmar(motivo.trim()) },
                enabled = motivo.isNotBlank()
            ) { Text("Cancelar pedido") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Volver") }
        }
    )
}

// Repartidores con su carga actual
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PanelAsignar(
    pedido: Pedido,
    repartidores: List<Repartidor>,
    activos: List<Pedido>,
    onElegir: (Repartidor) -> Unit,
    onCerrar: () -> Unit
) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Crema
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.padding(bottom = 6.dp)) {
                Text("Asignar a", fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text("${pedido.cliente} · ${pedido.direccion}", fontSize = 12.sp, color = suave)
            }
            if (repartidores.isEmpty()) Text("No hay repartidores activos.", color = suave)
            repartidores.forEach { repartidor ->
                val suyos = activos.filter { it.repartidorId == repartidor.id }
                FilaAsignar(
                    nombre = repartidor.nombre,
                    pendientes = suyos.size,
                    enCamino = suyos.any { it.estado == EstadoPedido.EN_CAMINO },
                    actual = pedido.repartidorId == repartidor.id,
                    onClick = { onElegir(repartidor) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilaAsignar(
    nombre: String,
    pendientes: Int,
    enCamino: Boolean,
    actual: Boolean,
    onClick: () -> Unit
) {
    val cuantos = if (pendientes == 1) "1 pedido" else "$pendientes pedidos"
    val carga = when {
        enCamino -> "En camino · $cuantos"
        pendientes > 0 -> "Asignado · $cuantos"
        else -> "Libre"
    }
    val libre = pendientes == 0
    Surface(
        onClick = onClick,
        enabled = !actual,
        color = Blanco,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(Amarillo, CircleShape), contentAlignment = Alignment.Center) {
                Text(nombre.take(1).uppercase(), fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(nombre, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Surface(
                    color = if (libre) Color(0xFFEAF3DF) else Color(0xFFFFF3B8),
                    contentColor = if (libre) Color(0xFF4F7A1F) else Color(0xFF6B5300),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(carga, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }
            Text(
                if (actual) "Lo lleva" else "›",
                fontSize = if (actual) 12.sp else 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
