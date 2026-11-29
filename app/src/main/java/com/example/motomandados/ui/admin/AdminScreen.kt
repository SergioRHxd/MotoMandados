package com.example.motomandados.ui.admin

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
import com.example.motomandados.ui.common.Pildora
import com.example.motomandados.ui.common.PildoraEstado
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

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 16.dp)) {
        Text("Pedidos activos", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val sinAsignar = lista.count { it.estado == EstadoPedido.SIN_ASIGNAR }
            val enCamino = lista.count { it.estado == EstadoPedido.EN_CAMINO }
            Pildora("$sinAsignar sin asignar", Rojo, Blanco)
            Pildora("$enCamino en camino", Verde, Cafe)
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = onNuevoPedido, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("+ Nuevo pedido")
        }

        if (!state.cargando && lista.isEmpty()) {
            Text(
                if (state.error) "No se pudieron cargar los pedidos."
                else "No hay pedidos activos por ahora.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 40.dp)
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(lista, key = { it.id }) { pedido ->
                ItemPedido(pedido, onAsignar = { pedidoAAsignar = pedido.id })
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

@Composable
private fun ItemPedido(pedido: Pedido, onAsignar: () -> Unit) {
    TarjetaPedido(padding = 14.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                pedido.tipo.etiqueta.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            PildoraEstado(pedido.estado, pedido.repartidorNombre)
        }
        Text(pedido.cliente, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp))
        Text(
            "📍 ${pedido.direccion}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
