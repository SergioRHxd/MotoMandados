package com.example.motomandados.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.model.Cuenta
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.repository.PedidoRepository
import com.example.motomandados.data.repository.UsuarioRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FilaRepartidor(val cuenta: Cuenta, val pendientes: Int, val enCamino: Boolean)

data class RepartidoresUiState(
    val cargando: Boolean = true,
    val filas: List<FilaRepartidor> = emptyList(),
    val error: Boolean = false
)

data class AltaUiState(
    val guardando: Boolean = false,
    val error: String? = null,
    val creado: Boolean = false
)

class RepartidoresViewModel(
    private val usuarios: UsuarioRepository,
    pedidos: PedidoRepository
) : ViewModel() {
    val uiState = combine(usuarios.cuentas(), pedidos.activos()) { cuentas, activos ->
        RepartidoresUiState(
            cargando = false,
            filas = cuentas.sortedBy { it.nombre.lowercase() }.map { cuenta ->
                val suyos = activos.filter { it.repartidorId == cuenta.id }
                FilaRepartidor(
                    cuenta,
                    pendientes = suyos.size,
                    enCamino = suyos.any { it.estado == EstadoPedido.EN_CAMINO }
                )
            }
        )
    }
        .catch { emit(RepartidoresUiState(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RepartidoresUiState())

    private val _alta = MutableStateFlow(AltaUiState())
    val alta = _alta.asStateFlow()

    fun crear(nombre: String, usuario: String, contrasena: String) {
        if (_alta.value.guardando) return
        val nombreLimpio = nombre.trim()
        val usuarioLimpio = usuario.trim().lowercase()
        val invalido = when {
            nombreLimpio.isEmpty() -> "Escribe el nombre"
            !usuarioLimpio.matches(Regex("[a-z0-9._-]{3,20}")) ->
                "Usuario: 3 a 20 letras o números, sin espacios ni acentos"
            contrasena.length < 6 -> "La contraseña necesita al menos 6 caracteres"
            else -> null
        }
        if (invalido != null) {
            _alta.value = AltaUiState(error = invalido)
            return
        }
        _alta.value = AltaUiState(guardando = true)
        viewModelScope.launch {
            _alta.value = try {
                usuarios.crear(nombreLimpio, usuarioLimpio, contrasena)
                AltaUiState(creado = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AltaUiState(error = mensaje(e))
            }
        }
    }

    fun limpiarAlta() {
        if (!_alta.value.guardando) _alta.value = AltaUiState()
    }

    fun cambiarAcceso(id: String, activo: Boolean) = usuarios.cambiarAcceso(id, activo)

    private fun mensaje(e: Exception) = when (e) {
        is FirebaseAuthUserCollisionException -> "Ese usuario ya existe"
        is FirebaseAuthWeakPasswordException -> "Contraseña demasiado débil"
        is FirebaseNetworkException -> "Sin conexión a internet"
        is FirebaseFirestoreException -> "Sin permiso para guardar (${e.code.name})"
        else -> "No se pudo crear la cuenta"
    }
}
