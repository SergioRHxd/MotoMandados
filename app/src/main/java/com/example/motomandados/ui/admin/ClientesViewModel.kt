package com.example.motomandados.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.Cliente
import com.example.motomandados.data.model.coincidente
import com.example.motomandados.data.repository.ClienteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ClientesUiState(
    val cargando: Boolean = true,
    val clientes: List<Cliente> = emptyList(),
    val error: Boolean = false
)

class ClientesViewModel(private val repository: ClienteRepository) : ViewModel() {
    val uiState = repository.todos()
        .map { ClientesUiState(cargando = false, clientes = it) }
        .catch { emit(ClientesUiState(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClientesUiState())

    // Un alta con teléfono ya registrado actualiza ese cliente
    fun guardar(cliente: Cliente) {
        val previo =
            if (cliente.id.isEmpty()) {
                uiState.value.clientes.coincidente(cliente.nombre, cliente.telefono)
            } else null
        repository.guardar(
            if (previo == null) cliente
            else cliente.copy(
                id = previo.id,
                telefono = cliente.telefono.ifBlank { previo.telefono },
                direccion = cliente.direccion.ifBlank { previo.direccion },
                referencias = cliente.referencias.ifBlank { previo.referencias }
            )
        )
    }

    fun borrar(id: String) = repository.borrar(id)
}
