package com.example.motomandados.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.auth.CuentaNoAutorizada
import com.example.motomandados.data.auth.Sesion
import com.example.motomandados.data.auth.SesionRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val cargando: Boolean = false,
    val error: String? = null,
    val sesion: Sesion? = null
)

class LoginViewModel(private val repository: SesionRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    // Si ya había sesión, se entra sin pedir contraseña
    init {
        if (repository.haySesion) ejecutar { repository.cargar() }
    }

    fun entrar(usuario: String, contrasena: String) {
        if (usuario.isBlank() || contrasena.isEmpty()) {
            _uiState.value = LoginUiState(error = "Escribe usuario y contraseña")
            return
        }
        ejecutar { repository.entrar(usuario, contrasena) }
    }

    private fun ejecutar(accion: suspend () -> Sesion) {
        if (_uiState.value.cargando) return
        _uiState.value = LoginUiState(cargando = true)
        viewModelScope.launch {
            _uiState.value = try {
                LoginUiState(sesion = accion())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoginUiState(error = mensaje(e))
            }
        }
    }

    private fun mensaje(e: Exception) = when (e) {
        is CuentaNoAutorizada -> "Cuenta sin acceso. Habla con el administrador."
        is FirebaseNetworkException -> "Sin conexión a internet"
        is FirebaseTooManyRequestsException -> "Demasiados intentos. Espera un momento."
        is FirebaseAuthException -> "Usuario o contraseña incorrectos"
        is FirebaseFirestoreException -> "No se pudo verificar la cuenta (${e.code.name})"
        else -> "No se pudo iniciar sesión"
    }
}
