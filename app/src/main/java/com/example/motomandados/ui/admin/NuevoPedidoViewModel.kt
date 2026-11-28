package com.example.motomandados.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.repository.PedidoRepository
import com.example.motomandados.data.model.TipoPedido
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class NuevoPedidoViewModel(private val repository: PedidoRepository) : ViewModel() {
    private val _guardado = Channel<Unit>(Channel.BUFFERED)
    val guardado = _guardado.receiveAsFlow()

    private var guardando = false

    // Devuelve false si faltan campos obligatorios
    fun guardar(
        tipo: TipoPedido,
        cliente: String,
        direccion: String,
        telefono: String,
        detalle: String
    ): Boolean {
        if (cliente.isBlank() || direccion.isBlank()) return false
        if (guardando) return true
        guardando = true
        viewModelScope.launch {
            repository.agregar(
                Pedido(
                    tipo = tipo,
                    cliente = cliente.trim(),
                    direccion = direccion.trim(),
                    telefono = telefono.trim(),
                    detalle = detalle.trim()
                )
            )
            _guardado.send(Unit)
        }
        return true
    }
}
