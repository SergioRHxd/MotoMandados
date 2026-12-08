package com.example.motomandados.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.TipoPedido
import com.example.motomandados.data.repository.PedidoRepository
import com.example.motomandados.ui.common.comoPesos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

enum class ModoStats(val etiqueta: String) { DIA("Día"), SEMANA("Semana"), MES("Mes") }

enum class Medida { ENVIOS, GANANCIA }

// Una barra del gráfico: hora, día de la semana o día del mes
data class Barra(val etiqueta: String, val titulo: String, val envios: Int, val ganancia: Long)

data class FilaRep(val nombre: String, val envios: Int, val ganancia: Long)

data class FilaClienteStats(val nombre: String, val envios: Int)

data class EstadisticasUi(
    val cargando: Boolean = true,
    val error: Boolean = false,
    val modo: ModoStats = ModoStats.MES,
    val inicio: Long = 0,
    val etiqueta: String = "",
    val puedeAvanzar: Boolean = false,
    val ganancia: Long = 0,
    val previa: Long = 0,
    val nombrePrevio: String = "",
    val envios: Int = 0,
    val cancelados: Int = 0,
    val porCobrar: Long = 0,
    val tituloBarras: String = "Envíos por día",
    val barras: List<Barra> = emptyList(),
    // Primera tarjeta: día más fuerte (o promedio por envío en un solo día)
    val tarjetaTitulo: String = "",
    val tarjetaValor: String = "",
    val tarjetaNota: String = "",
    val horaPico: String = "",
    val horaNota: String = "",
    // Franja (mañana, tarde, noche) por día de la semana (lunes a domingo)
    val calor: List<List<Int>> = emptyList(),
    val tipos: List<Pair<TipoPedido, Int>> = emptyList(),
    val repartidores: List<FilaRep> = emptyList(),
    val notaCancelados: String = "",
    val efectivo: Long = 0,
    val transferencia: Long = 0,
    val clientes: List<FilaClienteStats> = emptyList()
)

private data class Seleccion(val modo: ModoStats, val inicio: Long)

private val DIAS = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
private val LETRAS = listOf("L", "M", "M", "J", "V", "S", "D")

@OptIn(ExperimentalCoroutinesApi::class)
class EstadisticasViewModel(private val repository: PedidoRepository) : ViewModel() {
    private val seleccion = MutableStateFlow(
        Seleccion(ModoStats.MES, inicioDeMes(System.currentTimeMillis()))
    )

    private val _medida = MutableStateFlow(Medida.ENVIOS)
    val medida: StateFlow<Medida> = _medida

    fun elegirMedida(m: Medida) {
        _medida.value = m
    }

    val ui: StateFlow<EstadisticasUi> = seleccion.flatMapLatest { s ->
        val (desde, hasta) = rango(s)
        val (desdeP, hastaP) = rangoPrevio(s)
        combine(
            repository.entregadosEntre(desde, hasta),
            repository.entregadosEntre(desdeP, hastaP),
            repository.canceladosEntre(desde, hasta),
            repository.porCobrar()
        ) { entregados, previos, cancelados, porCobrar ->
            construir(s, entregados, previos, cancelados, porCobrar)
        }.catch { emit(EstadisticasUi(cargando = false, error = true, modo = s.modo, inicio = s.inicio)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadisticasUi())

    fun cambiarModo(nuevo: ModoStats) {
        val ancla = seleccion.value.inicio
        seleccion.value = Seleccion(nuevo, normalizar(nuevo, ancla))
    }

    fun mover(pasos: Int) {
        val s = seleccion.value
        seleccion.value = Seleccion(s.modo, desplazar(s.modo, s.inicio, pasos))
    }

    fun irAMes(anio: Int, mes: Int) {
        val s = seleccion.value
        val ahora = System.currentTimeMillis()
        val inicioMes = primerDia(anio, mes)
        val esActual = inicioDeMes(ahora) == inicioMes
        val ancla = if (esActual && s.modo != ModoStats.MES) ahora else inicioMes
        seleccion.value = Seleccion(s.modo, normalizar(s.modo, ancla))
    }

    fun irAHoy() {
        val s = seleccion.value
        seleccion.value = Seleccion(s.modo, normalizar(s.modo, System.currentTimeMillis()))
    }

    private val mesesPorAnio = mutableMapOf<Int, Set<Int>>()

    // Meses del año con pedidos entregados (una lectura al abrir el selector)
    suspend fun mesesConPedidos(anio: Int): Set<Int> {
        mesesPorAnio[anio]?.let { return it }
        val lista = try {
            repository.entregadosEntre(primerDia(anio, 0), primerDia(anio + 1, 0)).first()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        val meses = lista.map { cal(it.entregadoEn).get(Calendar.MONTH) }.toSet()
        // El año en curso sigue cambiando, no se guarda
        if (anio != cal(System.currentTimeMillis()).get(Calendar.YEAR)) mesesPorAnio[anio] = meses
        return meses
    }

    private fun cal(ms: Long): Calendar = Calendar.getInstance().apply { timeInMillis = ms }

    private fun normalizar(modo: ModoStats, ms: Long): Long = when (modo) {
        ModoStats.DIA -> inicioDelDia(ms)
        ModoStats.SEMANA -> inicioDeSemana(ms)
        ModoStats.MES -> inicioDeMes(ms)
    }

    private fun desplazar(modo: ModoStats, inicio: Long, pasos: Int): Long = when (modo) {
        ModoStats.DIA -> sumarDias(inicio, pasos)
        ModoStats.SEMANA -> sumarDias(inicio, 7 * pasos)
        ModoStats.MES -> sumarMeses(inicio, pasos)
    }

    private fun rango(s: Seleccion) = s.inicio to desplazar(s.modo, s.inicio, 1)

    private fun rangoPrevio(s: Seleccion) = desplazar(s.modo, s.inicio, -1) to s.inicio

    private fun etiqueta(s: Seleccion): String = when (s.modo) {
        ModoStats.DIA -> s.inicio.etiquetaDia()
        ModoStats.SEMANA -> "${s.inicio.fechaCorta()} - ${sumarDias(s.inicio, 6).fechaCorta()}"
        ModoStats.MES -> s.inicio.mesAnio()
    }

    private fun ventana(hora: Int): String {
        fun f(x: Int) = when {
            x % 24 == 0 -> "12 a. m."
            x % 24 == 12 -> "12 p. m."
            x % 24 < 12 -> "${x % 24} a. m."
            else -> "${x % 24 - 12} p. m."
        }
        return "${f(hora)} a ${f(hora + 1)}"
    }

    private fun construir(
        s: Seleccion,
        entregados: List<Pedido>,
        previos: List<Pedido>,
        cancelados: List<Pedido>,
        porCobrar: List<Pedido>
    ): EstadisticasUi {
        val (desde, hasta) = rango(s)
        val ganancia = entregados.sumOf { it.costoEnvio }
        val envios = entregados.size

        // Barras según el periodo
        val barras: List<Barra>
        val titulo: String
        when (s.modo) {
            ModoStats.DIA -> {
                titulo = "Envíos por hora"
                val porHora = entregados.groupBy { cal(it.entregadoEn).get(Calendar.HOUR_OF_DAY) }
                barras = (0..23).map { h ->
                    val l = porHora[h].orEmpty()
                    Barra("$h", ventana(h), l.size, l.sumOf { it.costoEnvio })
                }
            }
            ModoStats.SEMANA -> {
                titulo = "Envíos por día"
                val porDia = entregados.groupBy { inicioDelDia(it.entregadoEn) }
                barras = (0..6).map { i ->
                    val dia = sumarDias(s.inicio, i)
                    val l = porDia[dia].orEmpty()
                    Barra(LETRAS[i], dia.etiquetaDia(), l.size, l.sumOf { it.costoEnvio })
                }
            }
            ModoStats.MES -> {
                titulo = "Envíos por día"
                val porDia = entregados.groupBy { cal(it.entregadoEn).get(Calendar.DAY_OF_MONTH) }
                val dias = cal(s.inicio).getActualMaximum(Calendar.DAY_OF_MONTH)
                barras = (1..dias).map { d ->
                    val l = porDia[d].orEmpty()
                    Barra("$d", "${DIAS[(cal(sumarDias(s.inicio, d - 1)).get(Calendar.DAY_OF_WEEK) + 5) % 7].take(3)} $d", l.size, l.sumOf { it.costoEnvio })
                }
            }
        }

        // Día más fuerte (o promedio por envío si es un solo día)
        val porSemana = IntArray(7)
        entregados.forEach { porSemana[(cal(it.entregadoEn).get(Calendar.DAY_OF_WEEK) + 5) % 7]++ }
        val mejorDia = porSemana.indices.maxByOrNull { porSemana[it] } ?: 0
        val tarjetaTitulo: String
        val tarjetaValor: String
        val tarjetaNota: String
        if (s.modo == ModoStats.DIA) {
            tarjetaTitulo = "Promedio por envío"
            tarjetaValor = if (envios > 0) (ganancia / envios).comoPesos() else "-"
            tarjetaNota = "Ganancia entre envíos"
        } else {
            tarjetaTitulo = "Día más fuerte"
            tarjetaValor = if (envios > 0) DIAS[mejorDia] else "-"
            tarjetaNota = if (envios > 0) "${porSemana[mejorDia] * 100 / envios}% de los envíos" else "Sin envíos"
        }

        // Hora pico
        val porHora = IntArray(24)
        entregados.forEach { porHora[cal(it.entregadoEn).get(Calendar.HOUR_OF_DAY)]++ }
        val mejorHora = porHora.indices.maxByOrNull { porHora[it] } ?: 0

        // Mapa de calor: mañana (antes de 12), tarde (12 a 17), noche (desde 18)
        val calor = List(3) { IntArray(7) }
        entregados.forEach {
            val c = cal(it.entregadoEn)
            val h = c.get(Calendar.HOUR_OF_DAY)
            val fila = when {
                h < 12 -> 0
                h < 18 -> 1
                else -> 2
            }
            calor[fila][(c.get(Calendar.DAY_OF_WEEK) + 5) % 7]++
        }

        val tipos = entregados.groupBy { it.tipo }.map { it.key to it.value.size }
            .sortedByDescending { it.second }

        val cancelPorRep = cancelados.groupBy { it.repartidorNombre ?: "Sin repartidor" }
        val repartidores = entregados.groupBy { it.repartidorNombre ?: "Sin repartidor" }
            .map { (nombre, l) -> FilaRep(nombre, l.size, l.sumOf { it.costoEnvio }) }
            .sortedByDescending { it.envios }

        val efectivo = entregados.filter { it.formaPago == FormaPago.EFECTIVO }.sumOf { it.total }
        val total = entregados.sumOf { it.total }

        val clientes = entregados.groupBy { it.cliente.trim() }
            .filterKeys { it.isNotEmpty() }
            .map { FilaClienteStats(it.key, it.value.size) }
            .sortedByDescending { it.envios }
            .take(5)

        val previo = when (s.modo) {
            ModoStats.DIA -> "ayer"
            ModoStats.SEMANA -> "la semana anterior"
            ModoStats.MES -> sumarMeses(s.inicio, -1).nombreMes()
        }
        val ahora = System.currentTimeMillis()
        return EstadisticasUi(
            cargando = false,
            modo = s.modo,
            inicio = s.inicio,
            etiqueta = etiqueta(s),
            puedeAvanzar = hasta <= ahora,
            ganancia = ganancia,
            previa = previos.sumOf { it.costoEnvio },
            nombrePrevio = previo,
            envios = envios,
            cancelados = cancelados.size,
            porCobrar = porCobrar.sumOf { it.total },
            tituloBarras = titulo,
            barras = barras,
            tarjetaTitulo = tarjetaTitulo,
            tarjetaValor = tarjetaValor,
            tarjetaNota = tarjetaNota,
            horaPico = if (envios > 0) ventana(mejorHora) else "-",
            horaNota = if (envios > 0) "${porHora[mejorHora] * 100 / envios}% de los envíos" else "Sin envíos",
            calor = calor.map { it.toList() },
            tipos = tipos,
            repartidores = repartidores,
            notaCancelados = if (cancelPorRep.isEmpty()) "" else
                "Cancelados: " + cancelPorRep.entries.joinToString(", ") { "${it.key} ${it.value.size}" },
            efectivo = efectivo,
            transferencia = total - efectivo,
            clientes = clientes
        )
    }
}
