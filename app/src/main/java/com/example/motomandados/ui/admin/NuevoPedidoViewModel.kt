package com.example.motomandados.ui.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.Cliente
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.Repartidor
import com.example.motomandados.data.model.ResumenCaja
import com.example.motomandados.data.model.calcularCaja
import com.example.motomandados.data.model.coincidente
import com.example.motomandados.data.push.Avisos
import com.example.motomandados.data.repository.ClienteRepository
import com.example.motomandados.data.repository.PedidoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class CajaRepartidor(val repartidor: Repartidor, val caja: ResumenCaja)

class NuevoPedidoViewModel(
    private val repository: PedidoRepository,
    private val directorio: ClienteRepository,
    private val avisos: Avisos,
    private val alcance: CoroutineScope
) : ViewModel() {
    // true: guardado; false: no se pudo cargar
    private val _cerrar = Channel<Boolean>(Channel.BUFFERED)
    val cerrar = _cerrar.receiveAsFlow()

    private val _original = MutableStateFlow<Pedido?>(null)
    val original = _original.asStateFlow()

    val clientes = directorio.todos()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Caja disponible de cada repartidor activo hoy
    val cajas: StateFlow<List<CajaRepartidor>> = run {
        val ahora = System.currentTimeMillis()
        val hoy = inicioDelDia(ahora)
        combine(
            repository.repartidores(),
            repository.turnosDelDia(ahora),
            repository.compradosEntre(hoy, sumarDias(hoy, 1)),
            repository.activos()
        ) { repartidores, turnos, comprados, activos ->
            repartidores.sortedBy { it.nombre }.map { r ->
                val turno = turnos.firstOrNull { it.repartidorId == r.id }
                CajaRepartidor(
                    r,
                    calcularCaja(
                        turno,
                        comprados.filter { turno != null && it.turnoId == turno.id },
                        activos.filter { it.repartidorId == r.id }
                    )
                )
            }
        }
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    }

    private var cargando = false
    private var guardando = false

    fun cargar(id: String) {
        if (cargando) return
        cargando = true
        viewModelScope.launch {
            val pedido = try {
                repository.obtener(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (pedido == null) _cerrar.send(false) else _original.value = pedido
        }
    }

    fun guardar(pedido: Pedido, repartidor: Repartidor? = null) {
        if (guardando) return
        guardando = true
        if (pedido.id.isEmpty()) {
            // Editar un pedido viejo no debe pisar datos más recientes
            recordarCliente(pedido)
            val tarea = repository.agregar(pedido, repartidor)
            // La pantalla se cierra enseguida; el aviso se manda al confirmar el servidor
            if (repartidor != null) alcance.launch {
                try {
                    avisos.pedidoCambiado(tarea.await().id)
                } catch (e: Exception) {
                    Log.w("Avisos", "Pedido asignado sin aviso", e)
                }
            }
        } else {
            repository.editar(pedido)
        }
        _cerrar.trySend(true)
    }

    // El directorio se actualiza con los datos del pedido
    private fun recordarCliente(pedido: Pedido) {
        val previo = clientes.value.coincidente(pedido.cliente, pedido.telefono)
        directorio.guardar(
            Cliente(
                id = previo?.id.orEmpty(),
                nombre = pedido.cliente,
                telefono = pedido.telefono.ifBlank { previo?.telefono.orEmpty() },
                direccion = pedido.direccion,
                referencias = pedido.referencias
            )
        )
    }
}
