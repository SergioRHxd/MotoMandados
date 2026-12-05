package com.example.motomandados.ui.repartidor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.ResumenCaja
import com.example.motomandados.data.model.calcularCaja
import com.example.motomandados.data.model.idTurno
import com.example.motomandados.data.repository.PedidoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

data class RepartidorUiState(
    val cargando: Boolean = true,
    val pedidos: List<Pedido> = emptyList(),
    val caja: ResumenCaja = ResumenCaja(),
    val entregadosHoy: Int = 0,
    val error: Boolean = false
)

class RepartidorViewModel(
    private val repository: PedidoRepository,
    uid: String
) : ViewModel() {
    // El turno es del día en que se abrió la pantalla
    private val turnoId = idTurno(uid)

    // En camino primero; después, el más antiguo
    val uiState = combine(
        repository.deRepartidor(uid),
        // Si aún no hay caja o no se puede leer, se trabaja con cero
        repository.turno(turnoId).onStart { emit(null) }.catch { emit(null) }
    ) { lista, turno ->
        val activos = lista
            .filter { it.estado != EstadoPedido.ENTREGADO && it.estado != EstadoPedido.CANCELADO }
            .sortedWith(compareBy({ it.estado != EstadoPedido.EN_CAMINO }, { it.creadoEn }))
        val delTurno = lista.filter { it.turnoId == turnoId }
        RepartidorUiState(
            cargando = false,
            pedidos = activos,
            caja = calcularCaja(turno, delTurno, activos),
            entregadosHoy = delTurno.count { it.estado == EstadoPedido.ENTREGADO }
        )
    }
        .catch { emit(RepartidorUiState(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RepartidorUiState())

    fun salirEnCamino(pedido: Pedido, compraPagada: Long) {
        if (pedido.estado == EstadoPedido.ASIGNADO) {
            repository.salirEnCamino(pedido.id, compraPagada, turnoId)
        }
    }

    fun entregar(pedido: Pedido, pagado: Boolean) = repository.entregar(pedido.id, pagado)
}
