package com.example.motomandados.ui.admin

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
    val lista = state.pedidos

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            fun cuantos(estado: EstadoPedido) = lista.count { it.estado == estado }
            Contador(cuantos(EstadoPedido.SIN_ASIGNAR), "Sin asignar", Rojo, Blanco, Modifier.weight(1f))
            Contador(cuantos(EstadoPedido.ASIGNADO), "Asignados", Amarillo, Cafe, Modifier.weight(1f))
            Contador(cuantos(EstadoPedido.EN_CAMINO), "En camino", Verde, Cafe, Modifier.weight(1f))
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

        if (!state.cargando && lista.isEmpty()) {
            EstadoVacio(
                if (state.error) "No se pudieron cargar los pedidos."
                else "No hay pedidos activos por ahora."
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(lista, key = { it.id }) { pedido ->
                ItemPedido(
                    pedido,
                    seleccionado = seleccionado == pedido.id,
                    onClick = { seleccionado = pedido.id },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    // Si el pedido deja de estar activo, el panel se cierra solo
    lista.firstOrNull { it.id == seleccionado }?.let { pedido ->
        PanelPedido(
            pedido = pedido,
            onAsignar = { pedidoAAsignar = pedido.id },
            onEditar = {
                seleccionado = null
                onEditar(pedido.id)
            },
            onCancelar = { pedidoACancelar = pedido.id },
            onCerrar = { seleccionado = null }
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

    pedidoAAsignar?.let { id ->
        DialogoAsignar(
            repartidores = state.repartidores,
            onElegir = { repartidor ->
                viewModel.asignar(id, repartidor)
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
    modifier: Modifier
) {
    Surface(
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
        Text(pedido.cliente, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Outlined.Place, contentDescription = null, Modifier.size(14.dp), tint = suave)
            Text(pedido.direccion, fontSize = 12.sp, color = suave)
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

@Composable
private fun DialogoAsignar(
    repartidores: List<Repartidor>,
    onElegir: (Repartidor) -> Unit,
    onCerrar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Asignar a") },
        text = {
            Column {
                if (repartidores.isEmpty()) Text("No hay repartidores activos.")
                repartidores.forEach { repartidor ->
                    TextButton(
                        onClick = { onElegir(repartidor) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(repartidor.nombre, fontSize = 16.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    )
}
