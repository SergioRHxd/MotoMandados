package com.example.motomandados.ui.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.Repartidor
import com.example.motomandados.data.repository.PedidoRepository
import com.example.motomandados.data.push.Avisos
import com.google.android.gms.tasks.Task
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
            // Sin asignar primero; dentro de cada estado, el más antiguo arriba
            pedidos = pedidos.sortedWith(compareBy({ it.estado }, { it.creadoEn })),
            repartidores = repartidores.sortedBy { it.nombre }
        )
    }
        .catch { emit(AdminUiState(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AdminUiState())

    // Se ignora si el pedido ya no está activo o ya lo tiene ese repartidor
    fun asignar(id: String, repartidor: Repartidor) {
        val pedido = activo(id) ?: return
        if (pedido.repartidorId == repartidor.id) return
        guardarYAvisar(id, pedido.repartidorId) { repository.asignar(id, repartidor) }
    }

    fun cancelar(id: String, motivo: String) {
        if (activo(id) == null) return
        guardarYAvisar(id) { repository.cancelar(id, motivo) }
    }

    private fun activo(id: String) = uiState.value.pedidos.firstOrNull { it.id == id }

    // Tras la confirmación del servidor se avisa al repartidor
    private fun guardarYAvisar(id: String, anteriorId: String? = null, guardar: () -> Task<Void>) {
        val tarea = guardar()
        viewModelScope.launch {
            try {
                tarea.await()
                avisos.pedidoCambiado(id, anteriorId)
            } catch (e: Exception) {
                Log.w("Avisos", "Cambio sin aviso", e)
            }
        }
    }
}
