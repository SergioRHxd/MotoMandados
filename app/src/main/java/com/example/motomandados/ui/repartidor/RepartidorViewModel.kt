package com.example.motomandados.ui.repartidor

import com.example.motomandados.ui.admin.diaActual
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.ResumenCaja
import com.example.motomandados.data.model.calcularCaja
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
    // null mientras no se sabe si hay caja abierta
    val caja: ResumenCaja? = null,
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
    // Envíos de las entregas ya cobradas
    val enviosCobrados: Long get() = entregas.filter { it.pagado }.sumOf { it.costoEnvio }
}

class RepartidorViewModel(
    private val repository: PedidoRepository,
    uid: String
) : ViewModel() {
    // Caja abierta con sus movimientos; si no hay, queda en cero
    @OptIn(ExperimentalCoroutinesApi::class)
    private val caja: Flow<ResumenCaja?> = repository.turnoAbierto(uid)
        .flatMapLatest { turno ->
            if (turno == null) flowOf(ResumenCaja())
            // Si falla, la caja se calcula sin las compras del turno
            else repository.delTurno(uid, turno.id)
                .catch { emit(emptyList()) }
                .map { calcularCaja(turno, it, emptyList()) }
        }
        .catch { emit(ResumenCaja()) }

    // Pendientes: en camino primero; después, el más antiguo
    val uiState = combine(
        repository.deRepartidor(uid),
        caja.onStart { emit(null) }
    ) { lista, resumen ->
        RepartidorUiState(
            cargando = false,
            pedidos = lista
                .sortedWith(compareBy({ it.estado != EstadoPedido.EN_CAMINO }, { it.creadoEn })),
            caja = resumen
        )
    }
        .catch { emit(RepartidorUiState(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RepartidorUiState())

    // El día se calcula cada vez que se vuelve a observar
    @OptIn(ExperimentalCoroutinesApi::class)
    val miDia = diaActual()
        .flatMapLatest { hoy -> repository.entregadosDeRepartidor(uid, hoy, sumarDias(hoy, 1)) }
        .map { lista -> MiDiaUi(cargando = false, entregas = lista.sortedBy { it.entregadoEn }) }
        .catch { emit(MiDiaUi(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MiDiaUi())

    fun salirEnCamino(pedido: Pedido, compraPagada: Long) {
        val turnoId = uiState.value.caja?.turno?.id ?: return
        if (pedido.estado == EstadoPedido.ASIGNADO) {
            repository.salirEnCamino(pedido.id, compraPagada, turnoId)
        }
    }

    fun entregar(pedido: Pedido, pagado: Boolean, formaPago: FormaPago) =
        repository.entregar(pedido.id, pagado, formaPago)
}
