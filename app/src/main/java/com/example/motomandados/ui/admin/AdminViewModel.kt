package com.example.motomandados.ui.admin

import com.example.motomandados.data.model.FormaPago
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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

// Cambio guardado cuya notificación no salió
data class AvisoFallido(
    val repartidor: String,
    val telefono: String,
    val cancelado: Boolean,
    val mensaje: String
)

class AdminViewModel(
    private val repository: PedidoRepository,
    private val avisos: Avisos,
    // Compartido con la pantalla de nuevo pedido, que puede dejar un aviso sin enviar
    private val pendiente: MutableStateFlow<AvisoFallido?>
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

    val avisoFallido = pendiente.asStateFlow()

    fun cerrarAviso() {
        pendiente.value = null
    }

    // Se ignora si el pedido ya no está activo o ya lo tiene ese repartidor
    fun asignar(id: String, repartidor: Repartidor) {
        val pedido = activo(id) ?: return
        if (pedido.repartidorId == repartidor.id || pedido.compraPagada != null) return
        val aviso = fallo(pedido, repartidor.nombre, repartidor.telefono, cancelado = false)
        guardarYAvisar(id, pedido.repartidorId, aviso) { repository.asignar(id, repartidor) }
    }

    fun corregirCompra(id: String, importe: Long) = repository.corregirCompra(id, importe)

    fun entregar(id: String, pagado: Boolean, formaPago: FormaPago) =
        repository.entregar(id, pagado, formaPago)

    fun cancelar(id: String, motivo: String) {
        val pedido = activo(id) ?: return
        // Sin repartidor no hay a quién avisar
        val aviso = pedido.repartidorId?.let { uid ->
            val quien = uiState.value.repartidores.firstOrNull { it.id == uid }
            val nombre = quien?.nombre ?: pedido.repartidorNombre.orEmpty()
            fallo(pedido, nombre, quien?.telefono.orEmpty(), cancelado = true)
        }
        guardarYAvisar(id, aviso = aviso) { repository.cancelar(id, motivo) }
    }

    private fun fallo(pedido: Pedido, nombre: String, telefono: String, cancelado: Boolean) =
        AvisoFallido(
            nombre,
            telefono,
            cancelado,
            (if (cancelado) "Pedido cancelado: " else "Tienes un pedido: ") +
                "${pedido.cliente} · ${pedido.direccion}"
        )

    private fun activo(id: String) = uiState.value.pedidos.firstOrNull { it.id == id }

    // Tras la confirmación del servidor se avisa al repartidor
    private fun guardarYAvisar(
        id: String,
        anteriorId: String? = null,
        aviso: AvisoFallido?,
        guardar: () -> Task<Void>
    ) {
        val tarea = guardar()
        viewModelScope.launch {
            try {
                tarea.await()
            } catch (e: Exception) {
                // El repositorio ya informa que no se guardó
                Log.w("Avisos", "Cambio no guardado", e)
                return@launch
            }
            val enviado = try {
                avisos.pedidoCambiado(id, anteriorId)
            } catch (e: Exception) {
                Log.w("Avisos", "Cambio sin aviso", e)
                false
            }
            if (!enviado) pendiente.value = aviso
        }
    }
}
