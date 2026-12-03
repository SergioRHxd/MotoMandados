package com.example.motomandados.ui.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.Repartidor
import com.example.motomandados.data.repository.PedidoRepository
import com.example.motomandados.data.push.Avisos
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class AdminUiState(
    val cargando: Boolean = true,
    val pedidos: List<Pedido> = emptyList(),
    val repartidores: List<Repartidor> = emptyList(),
    val error: Boolean = false
)

class AdminViewModel(
    private val repository: PedidoRepository,
    private val avisos: Avisos
) : ViewModel() {
    val uiState = combine(repository.activos(), repository.repartidores()) { pedidos, repartidores ->
        AdminUiState(
            cargando = false,
            pedidos = pedidos.sortedByDescending { it.creadoEn },
            repartidores = repartidores.sortedBy { it.nombre }
        )
    }
        .catch { emit(AdminUiState(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminUiState())

    // Tras la confirmación del servidor se avisa al repartidor
    fun asignar(id: String, repartidor: Repartidor) {
        viewModelScope.launch {
            try {
                repository.asignar(id, repartidor).await()
                avisos.pedidoAsignado(id)
            } catch (e: Exception) {
                Log.w("Avisos", "Asignación sin aviso", e)
            }
        }
    }

    fun cancelar(id: String, motivo: String) = repository.cancelar(id, motivo)
}
