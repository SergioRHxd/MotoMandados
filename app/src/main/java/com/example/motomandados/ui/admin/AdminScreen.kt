package com.example.motomandados.ui.admin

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
    viewModel: AdminViewModel = viewModel(factory = AppViewModelFactory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pedidoAAsignar by rememberSaveable { mutableStateOf<String?>(null) }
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
                    onAsignar = { pedidoAAsignar = pedido.id },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    pedidoAAsignar?.let { id ->
        DialogoAsignar(
            repartidores = state.repartidores,
            onElegir = { repartidor ->
                viewModel.asignar(id, repartidor)
                pedidoAAsignar = null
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
private fun ItemPedido(pedido: Pedido, onAsignar: () -> Unit, modifier: Modifier) {
    TarjetaPedido(modifier) {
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
        Text(pedido.direccion, fontSize = 12.sp, color = suave)
        if (pedido.repartidorId == null) {
            TextButton(onClick = onAsignar, contentPadding = PaddingValues(0.dp)) {
                Text("Asignar repartidor →")
            }
        }
    }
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
