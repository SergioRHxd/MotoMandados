package com.example.motomandados.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.repository.PedidoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(private val repository: PedidoRepository) : ViewModel() {
    // null = cargando
    val pedidos = repository.pedidos
        .map<List<Pedido>, List<Pedido>?> { it }
        .stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), null
    )

    fun asignar(id: Int, repartidor: String) {
        viewModelScope.launch { repository.asignar(id, repartidor) }
    }
}
