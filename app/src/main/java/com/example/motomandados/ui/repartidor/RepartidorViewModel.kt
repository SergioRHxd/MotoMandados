package com.example.motomandados.ui.repartidor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.repository.PedidoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RepartidorUiState(val cargando: Boolean = true, val pedido: Pedido? = null)

class RepartidorViewModel(private val repository: PedidoRepository) : ViewModel() {
    // Fijo hasta que exista inicio de sesión
    private val miNombre = "Chuy"

    val uiState = repository.pedidos
        .map { lista ->
            RepartidorUiState(
                cargando = false,
                pedido = lista.firstOrNull {
                    it.repartidor == miNombre && it.estado != EstadoPedido.ENTREGADO
                }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RepartidorUiState())

    fun avanzar(pedido: Pedido) {
        viewModelScope.launch { repository.avanzar(pedido) }
    }
}
