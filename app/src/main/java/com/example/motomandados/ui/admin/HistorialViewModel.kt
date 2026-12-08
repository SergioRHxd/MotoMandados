package com.example.motomandados.ui.admin

import kotlinx.coroutines.launch
import com.example.motomandados.data.model.CorteGuardado
import com.example.motomandados.data.model.EstadoPedido
import kotlinx.coroutines.flow.Flow
import com.example.motomandados.data.model.Turno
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
    SEMANA("Últimos 7 días"),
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
    val dia: Long = 0,
    val cargando: Boolean = true,
    val cobrados: List<Pedido> = emptyList(),
    val entregas: Int = 0,
    // Entregados ese día que siguen sin pago
    val porCobrarDia: Long = 0,
    val cancelados: Int = 0,
    // Cajas cerradas ese día y, si es hoy, las abiertas
    val cajas: List<Turno> = emptyList(),
    val gastos: Long = 0,
    // Sin las cajas no se conocen los gastos y no se puede cerrar
    val sinCajas: Boolean = false,
    val error: Boolean = false
) {
    val total: Long get() = cobrados.sumOf { it.total }
    // La ganancia del negocio son los envíos cobrados
    val ganancia: Long get() = cobrados.sumOf { it.costoEnvio }
    val efectivo: Long
        get() = cobrados.filter { it.formaPago == FormaPago.EFECTIVO }.sumOf { it.total }
    val transferencia: Long get() = total - efectivo
    val queda: Long get() = ganancia - gastos
    val vacio: Boolean get() = cobrados.isEmpty() && gastos == 0L

    fun paraGuardar() = CorteGuardado(
        ganancia = ganancia,
        gastos = gastos,
        envios = cobrados.size,
        cobrado = total,
        efectivo = efectivo,
        transferencia = transferencia
    )
}

// Corte guardado del día y lo que impide cerrarlo
data class CierreUi(
    val dia: Long = 0,
    val guardado: CorteGuardado? = null,
    val cajasAbiertas: Int = 0,
    val enCamino: Int = 0,
    val error: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistorialViewModel(private val repository: PedidoRepository) : ViewModel() {
    private val hoy: StateFlow<Long> = diaActual()
        .stateIn(viewModelScope, SharingStarted.Eagerly, inicioDelDia(System.currentTimeMillis()))

    private val _filtro = MutableStateFlow(Filtro())
    val filtro: StateFlow<Filtro> = _filtro.asStateFlow()

    private val _diaCorte = MutableStateFlow(inicioDelDia(System.currentTimeMillis()))
    val diaCorte: StateFlow<Long> = _diaCorte.asStateFlow()

    init {
        // Pasada la medianoche, el corte abierto en "hoy" sigue al día nuevo
        viewModelScope.launch {
            var previo = hoy.value
            hoy.collect { nuevo ->
                if (_diaCorte.value == previo) _diaCorte.value = nuevo
                previo = nuevo
            }
        }
    }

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
        combine(_filtro, hoy) { f, h -> f to h }.flatMapLatest { (f, h) ->
            val (desde, hasta) = rango(f, h)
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
        // Abarca cajas que duran varios días y las que sigan abiertas
        val turnos: Flow<List<Turno>?> = combine(
            repository.turnosAbiertos(),
            repository.turnosAbiertosEntre(sumarDias(dia, -7), fin)
        ) { abiertos, delRango -> (abiertos + delRango).distinctBy { it.id } }
            .map<List<Turno>, List<Turno>?> { it }
            .catch { emit(null) }
        combine(
            repository.cobradosEntre(dia, fin),
            repository.entregadosEntre(dia, fin),
            repository.canceladosEntre(dia, fin),
            turnos
        ) { cobrados, entregados, cancelados, cajas ->
            val lista = cajas.orEmpty()
            val esHoy = dia == inicioDelDia(System.currentTimeMillis())
            CorteUi(
                dia = dia,
                cargando = false,
                sinCajas = cajas == null,
                cobrados = cobrados,
                entregas = entregados.size,
                porCobrarDia = entregados.filter { !it.pagado }.sumOf { it.total },
                cancelados = cancelados.size,
                cajas = lista.filter {
                    if (it.abierta) esHoy else it.cerradoEn >= dia && it.cerradoEn < fin
                },
                gastos = lista.flatMap { it.gastos }
                    .filter { it.en >= dia && it.en < fin }
                    .sumOf { it.importe }
            )
        }
    }
        .catch { emit(CorteUi(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CorteUi())

    val cierre: StateFlow<CierreUi> = _diaCorte.flatMapLatest { dia ->
        val fin = sumarDias(dia, 1)
        combine(
            repository.corteGuardado(claveDia(dia)),
            repository.turnosAbiertos(),
            repository.activos()
        ) { guardado, abiertas, activos ->
            CierreUi(
                dia = dia,
                guardado = guardado,
                cajasAbiertas = abiertas.count { it.abiertoEn < fin },
                enCamino = activos.count {
                    it.estado == EstadoPedido.EN_CAMINO && it.enCaminoEn < fin
                }
            )
        }.catch { emit(CierreUi(dia = dia, error = true)) }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CierreUi())

    fun cerrarCorte(corte: CorteUi) =
        repository.guardarCorte(claveDia(corte.dia), corte.paraGuardar())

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

    // Solo se corrige una compra mientras su caja siga abierta
    val turnosAbiertos: StateFlow<Set<String>> = repository.turnosAbiertos()
        .map { lista -> lista.map { it.id }.toSet() }
        .catch { emit(emptySet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun corregirCompra(id: String, importe: Long) = repository.corregirCompra(id, importe)

    // Rango [desde, hasta) del periodo elegido
    private fun rango(f: Filtro, hoy: Long): Pair<Long, Long> {
        return when (f.periodo) {
            Periodo.HOY -> hoy to sumarDias(hoy, 1)
            Periodo.AYER -> sumarDias(hoy, -1) to hoy
            Periodo.SEMANA -> sumarDias(hoy, -6) to sumarDias(hoy, 1)
            Periodo.DIA -> f.dia to sumarDias(f.dia, 1)
        }
    }
}
