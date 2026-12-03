package com.example.motomandados.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.Repartidor
import com.example.motomandados.data.repository.PedidoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class Periodo(val etiqueta: String) {
    HOY("Hoy"),
    AYER("Ayer"),
    SEMANA("Esta semana"),
    DIA("Elegir día")
}

data class Filtro(
    val periodo: Periodo = Periodo.HOY,
    val dia: Long = inicioDelDia(System.currentTimeMillis()),
    val repartidorId: String? = null
)

data class PorCobrarUi(
    val cargando: Boolean = true,
    val pedidos: List<Pedido> = emptyList(),
    val error: Boolean = false
) {
    val total: Long get() = pedidos.sumOf { it.total }
}

data class HistorialUi(
    val cargando: Boolean = true,
    val pedidos: List<Pedido> = emptyList(),
    val repartidores: List<Repartidor> = emptyList(),
    val error: Boolean = false
)

data class CorteUi(
    val cargando: Boolean = true,
    val cobrados: List<Pedido> = emptyList(),
    val entregas: Int = 0,
    // Entregados ese día que siguen sin pago
    val porCobrarDia: Long = 0,
    val cancelados: Int = 0,
    val error: Boolean = false
) {
    val total: Long get() = cobrados.sumOf { it.total }
    val efectivo: Long
        get() = cobrados.filter { it.formaPago == FormaPago.EFECTIVO }.sumOf { it.total }
    val transferencia: Long get() = total - efectivo
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistorialViewModel(private val repository: PedidoRepository) : ViewModel() {
    private val _filtro = MutableStateFlow(Filtro())
    val filtro: StateFlow<Filtro> = _filtro.asStateFlow()

    private val _diaCorte = MutableStateFlow(inicioDelDia(System.currentTimeMillis()))
    val diaCorte: StateFlow<Long> = _diaCorte.asStateFlow()

    val porCobrar: StateFlow<PorCobrarUi> = repository.porCobrar()
        .map { lista ->
            PorCobrarUi(
                cargando = false,
                pedidos = lista.sortedWith(
                    compareBy<Pedido> { it.repartidorNombre.orEmpty() }.thenBy { it.entregadoEn }
                )
            )
        }
        .catch { emit(PorCobrarUi(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PorCobrarUi())

    val historial: StateFlow<HistorialUi> = combine(
        _filtro.flatMapLatest { f ->
            val (desde, hasta) = rango(f)
            repository.creadosEntre(desde, hasta)
        },
        _filtro,
        repository.repartidores()
    ) { pedidos, f, repartidores ->
        HistorialUi(
            cargando = false,
            pedidos = pedidos
                .filter { f.repartidorId == null || it.repartidorId == f.repartidorId }
                .sortedByDescending { it.creadoEn },
            repartidores = repartidores.sortedBy { it.nombre }
        )
    }
        .catch { emit(HistorialUi(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistorialUi())

    val corte: StateFlow<CorteUi> = _diaCorte.flatMapLatest { dia ->
        val fin = sumarDias(dia, 1)
        combine(
            repository.cobradosEntre(dia, fin),
            repository.entregadosEntre(dia, fin),
            repository.canceladosEntre(dia, fin)
        ) { cobrados, entregados, cancelados ->
            CorteUi(
                cargando = false,
                cobrados = cobrados,
                entregas = entregados.size,
                porCobrarDia = entregados.filter { !it.pagado }.sumOf { it.total },
                cancelados = cancelados.size
            )
        }
    }
        .catch { emit(CorteUi(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CorteUi())

    fun elegirPeriodo(periodo: Periodo) {
        _filtro.value = _filtro.value.copy(periodo = periodo)
    }

    fun elegirDia(ms: Long) {
        _filtro.value = _filtro.value.copy(periodo = Periodo.DIA, dia = inicioDelDia(ms))
    }

    fun elegirRepartidor(id: String?) {
        _filtro.value = _filtro.value.copy(repartidorId = id)
    }

    // No avanza más allá de hoy
    fun moverCorte(dias: Int) {
        val hoy = inicioDelDia(System.currentTimeMillis())
        _diaCorte.value = minOf(inicioDelDia(sumarDias(_diaCorte.value, dias)), hoy)
    }

    fun cobrar(id: String) = repository.marcarCobrado(id)

    // Rango [desde, hasta) del periodo elegido
    private fun rango(f: Filtro): Pair<Long, Long> {
        val hoy = inicioDelDia(System.currentTimeMillis())
        return when (f.periodo) {
            Periodo.HOY -> hoy to sumarDias(hoy, 1)
            Periodo.AYER -> sumarDias(hoy, -1) to hoy
            Periodo.SEMANA -> inicioDeSemana(hoy) to sumarDias(hoy, 1)
            Periodo.DIA -> f.dia to sumarDias(f.dia, 1)
        }
    }
}
