package com.example.motomandados.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.repository.PedidoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class NuevoPedidoViewModel(private val repository: PedidoRepository) : ViewModel() {
    // true: guardado; false: no se pudo cargar
    private val _cerrar = Channel<Boolean>(Channel.BUFFERED)
    val cerrar = _cerrar.receiveAsFlow()

    private val _original = MutableStateFlow<Pedido?>(null)
    val original = _original.asStateFlow()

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

    fun guardar(pedido: Pedido) {
        if (guardando) return
        guardando = true
        if (pedido.id.isEmpty()) repository.agregar(pedido) else repository.editar(pedido)
        _cerrar.trySend(true)
    }
}
