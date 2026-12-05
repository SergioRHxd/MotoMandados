package com.example.motomandados.ui.repartidor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.ResumenCaja
import com.example.motomandados.data.model.calcularCaja
import com.example.motomandados.data.model.idTurno
import com.example.motomandados.data.repository.PedidoRepository
import com.example.motomandados.ui.admin.inicioDelDia
import com.example.motomandados.ui.admin.sumarDias
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

data class RepartidorUiState(
    val cargando: Boolean = true,
    val pedidos: List<Pedido> = emptyList(),
    val caja: ResumenCaja = ResumenCaja(),
    val entregadosHoy: Int = 0,
    val error: Boolean = false
)

data class MiDiaUi(
    val cargando: Boolean = true,
    val entregas: List<Pedido> = emptyList(),
    val error: Boolean = false
) {
    private fun suma(filtro: (Pedido) -> Boolean) = entregas.filter(filtro).sumOf { it.total }
    val efectivo: Long get() = suma { it.cobradoAlEntregar && it.formaPago == FormaPago.EFECTIVO }
    val transferencia: Long get() = suma { it.cobradoAlEntregar && it.formaPago == FormaPago.TRANSFERENCIA }
    val faltaPago: Long get() = suma { !it.pagado }
}

class RepartidorViewModel(
    private val repository: PedidoRepository,
    private val uid: String
) : ViewModel() {
    // El turno es del día en que se abrió la pantalla
    private val turnoId = idTurno(uid)

    // Pendientes: en camino primero; después, el más antiguo
    val uiState = combine(
        repository.deRepartidor(uid),
        // Si falla, la caja se calcula sin las compras del turno
        repository.delTurno(uid, turnoId).catch { emit(emptyList()) },
        // Si aún no hay caja o no se puede leer, se trabaja con cero
        repository.turno(turnoId).onStart { emit(null) }.catch { emit(null) }
    ) { lista, delTurno, turno ->
        val activos = lista
            .sortedWith(compareBy({ it.estado != EstadoPedido.EN_CAMINO }, { it.creadoEn }))
        RepartidorUiState(
            cargando = false,
            pedidos = activos,
            caja = calcularCaja(turno, delTurno, activos),
            entregadosHoy = delTurno.count { it.estado == EstadoPedido.ENTREGADO }
        )
    }
        .catch { emit(RepartidorUiState(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RepartidorUiState())

    // El día se calcula cada vez que se vuelve a observar
    val miDia = flow {
        val hoy = inicioDelDia(System.currentTimeMillis())
        emitAll(repository.entregadosDeRepartidor(uid, hoy, sumarDias(hoy, 1)))
    }
        .map { lista -> MiDiaUi(cargando = false, entregas = lista.sortedBy { it.entregadoEn }) }
        .catch { emit(MiDiaUi(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MiDiaUi())

    fun salirEnCamino(pedido: Pedido, compraPagada: Long) {
        if (pedido.estado == EstadoPedido.ASIGNADO) {
            repository.salirEnCamino(pedido.id, compraPagada, turnoId)
        }
    }

    fun entregar(pedido: Pedido, pagado: Boolean, formaPago: FormaPago) =
        repository.entregar(pedido.id, pagado, formaPago)
}
