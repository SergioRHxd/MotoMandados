package com.example.motomandados.ui.repartidor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.ui.common.AppViewModelFactory
import com.example.motomandados.ui.common.EstadoVacio
import com.example.motomandados.ui.common.TarjetaPedido
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde

@Composable
fun RepartidorScreen(viewModel: RepartidorViewModel = viewModel(factory = AppViewModelFactory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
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
                    onAvanzar = { viewModel.avanzar(pedido) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun DetallePedido(pedido: Pedido, onAvanzar: () -> Unit, modifier: Modifier) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val enCamino = pedido.estado == EstadoPedido.EN_CAMINO
    val fondo by animateColorAsState(if (enCamino) Rojo else Verde, tween(400), label = "fondo")
    val texto by animateColorAsState(if (enCamino) Blanco else Cafe, tween(400), label = "texto")

    TarjetaPedido(modifier) {
        Text(pedido.tipo.etiqueta.uppercase(), fontSize = 11.sp, color = suave)
        Text(pedido.cliente, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text("${pedido.direccion} · ${pedido.telefono}", fontSize = 12.sp, color = suave)
        if (pedido.detalle.isNotBlank()) {
            Text(pedido.detalle, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        }
        Avance(pedido.estado)
        Button(
            onClick = onAvanzar,
            colors = ButtonDefaults.buttonColors(containerColor = fondo, contentColor = texto),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(40.dp)
        ) {
            AnimatedContent(
                targetState = enCamino,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(150)) },
                label = "accion"
            ) { Text(if (it) "✓  Marcar entregado" else "Salir en camino  →", fontSize = 13.sp) }
        }
    }
}

// Barra de avance: Asignado, En camino, Entregado
@Composable
private fun Avance(estado: EstadoPedido) {
    val pasos = listOf("Asignado", "En camino", "Entregado")
    val completos = when (estado) {
        EstadoPedido.SIN_ASIGNAR -> 0
        EstadoPedido.ASIGNADO -> 1
        EstadoPedido.EN_CAMINO -> 2
        EstadoPedido.ENTREGADO -> 3
        EstadoPedido.CANCELADO -> 0
    }
    val activo = if (estado == EstadoPedido.ASIGNADO) Amarillo else Verde

    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        pasos.forEachIndexed { indice, nombre ->
            val color by animateColorAsState(
                targetValue = if (indice < completos) activo else GrisCalido,
                animationSpec = tween(600),
                label = nombre
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(color, RoundedCornerShape(4.dp))
                )
                Text(nombre, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
