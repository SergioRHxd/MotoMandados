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
    private val alcance: CoroutineScope,
    private val fallido: MutableStateFlow<AvisoFallido?>
) : ViewModel() {
    // true: guardado; false: no se pudo cargar
    private val _cerrar = Channel<Boolean>(Channel.BUFFERED)
    val cerrar = _cerrar.receiveAsFlow()

    private val _original = MutableStateFlow<Pedido?>(null)
    val original = _original.asStateFlow()

    val clientes = directorio.todos()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Caja disponible de cada repartidor activo
    val cajas: StateFlow<List<CajaRepartidor>> = combine(
        repository.repartidores(),
        repository.cajasAbiertas(),
        repository.activos()
    ) { repartidores, abiertas, activos ->
        repartidores.sortedBy { it.nombre }.map { r ->
            val abierta = abiertas.firstOrNull { it.turno.repartidorId == r.id }
            CajaRepartidor(
                r,
                calcularCaja(
                    abierta?.turno,
                    abierta?.pedidos.orEmpty(),
                    activos.filter { it.repartidorId == r.id }
                )
            )
        }
    }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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
                val id = try {
                    tarea.await().id
                } catch (e: Exception) {
                    // El repositorio ya informa que no se guardó
                    Log.w("Avisos", "Pedido no guardado", e)
                    return@launch
                }
                val enviado = try {
                    avisos.pedidoCambiado(id)
                } catch (e: Exception) {
                    Log.w("Avisos", "Pedido asignado sin aviso", e)
                    false
                }
                if (!enviado) {
                    fallido.value = AvisoFallido(
                        repartidor.nombre,
                        repartidor.telefono,
                        false,
                        "Tienes un pedido: ${pedido.cliente} · ${pedido.direccion}"
                    )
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
        val base = previo ?: Cliente(nombre = pedido.cliente)
        directorio.guardar(
            base.copy(
                nombre = pedido.cliente,
                telefono = pedido.telefono.ifBlank { base.telefono }
            ).conLugar(pedido.direccion, pedido.referencias)
        )
    }
}
