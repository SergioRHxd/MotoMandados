package com.example.motomandados.ui.repartidor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import com.example.motomandados.ui.common.PildoraEstado
import com.example.motomandados.ui.common.TarjetaPedido

@Composable
fun RepartidorScreen(viewModel: RepartidorViewModel = viewModel(factory = AppViewModelFactory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Tus pedidos", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        state.pedidos.forEach { pedido ->
            DetallePedido(pedido, onAvanzar = { viewModel.avanzar(pedido) })
            Spacer(Modifier.height(12.dp))
        }
        if (!state.cargando && state.pedidos.isEmpty()) {
            Text(
                if (state.error) "No se pudieron cargar los pedidos."
                else "Sin pedidos asignados por ahora.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 40.dp)
            )
        }
    }
}

@Composable
private fun DetallePedido(pedido: Pedido, onAvanzar: () -> Unit) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    TarjetaPedido(padding = 20.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                pedido.tipo.etiqueta.uppercase(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            PildoraEstado(pedido.estado)
        }
        Text(
            pedido.cliente,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(pedido.detalle, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        Text("📍 ${pedido.direccion}", fontSize = 14.sp, color = suave)
        Text(
            "📞 ${pedido.telefono}",
            fontSize = 14.sp,
            color = suave,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onAvanzar, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(
                if (pedido.estado == EstadoPedido.ASIGNADO) "Marcar en camino"
                else "Marcar como entregado"
            )
        }
    }
}
