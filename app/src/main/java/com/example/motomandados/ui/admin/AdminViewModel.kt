package com.example.motomandados.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.Repartidor
import com.example.motomandados.data.repository.PedidoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AdminUiState(
    val cargando: Boolean = true,
    val pedidos: List<Pedido> = emptyList(),
    val repartidores: List<Repartidor> = emptyList(),
    val error: Boolean = false
)

class AdminViewModel(private val repository: PedidoRepository) : ViewModel() {
    val uiState = combine(repository.activos(), repository.repartidores()) { pedidos, repartidores ->
        AdminUiState(
            cargando = false,
            pedidos = pedidos.sortedByDescending { it.creadoEn },
            repartidores = repartidores.sortedBy { it.nombre }
        )
    }
        .catch { emit(AdminUiState(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminUiState())

    fun asignar(id: String, repartidor: Repartidor) = repository.asignar(id, repartidor)

    fun cancelar(id: String, motivo: String) = repository.cancelar(id, motivo)
}
