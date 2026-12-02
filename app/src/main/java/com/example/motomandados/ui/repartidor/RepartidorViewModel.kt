package com.example.motomandados.ui.repartidor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.repository.PedidoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class RepartidorUiState(
    val cargando: Boolean = true,
    val pedidos: List<Pedido> = emptyList(),
    val error: Boolean = false
)

class RepartidorViewModel(
    private val repository: PedidoRepository,
    uid: String
) : ViewModel() {
    // En camino primero; después, el más antiguo
    val uiState = repository.deRepartidor(uid)
        .map { lista ->
            RepartidorUiState(
                cargando = false,
                pedidos = lista
                    .filter {
                        it.estado != EstadoPedido.ENTREGADO && it.estado != EstadoPedido.CANCELADO
                    }
                    .sortedWith(compareBy({ it.estado != EstadoPedido.EN_CAMINO }, { it.creadoEn }))
            )
        }
        .catch { emit(RepartidorUiState(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RepartidorUiState())

    fun avanzar(pedido: Pedido) {
        if (pedido.estado == EstadoPedido.ASIGNADO) repository.salirEnCamino(pedido.id)
    }

    fun entregar(pedido: Pedido, pagado: Boolean) = repository.entregar(pedido.id, pagado)
}
