package com.example.motomandados.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motomandados.data.auth.SesionRepository
import com.example.motomandados.data.model.Cuenta
import com.example.motomandados.data.repository.UsuarioRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Cuenta del admin: nombre, teléfono y contraseña
class CuentaViewModel(
    private val usuarios: UsuarioRepository,
    private val sesiones: SesionRepository
) : ViewModel() {
    private val uid = sesiones.uid.orEmpty()

    val cuenta: StateFlow<Cuenta?> = usuarios.perfil(uid)
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _clave = MutableStateFlow(ClaveUiState())
    val clave = _clave.asStateFlow()

    fun guardar(nombre: String, telefono: String) =
        usuarios.cambiarDatos(uid, nombre.trim(), telefono.trim())

    // Activa el modo repartidor (el admin aparece como repartidor asignable)
    fun activarRuta() {
        if (cuenta.value?.conRuta != true) usuarios.activarRuta(uid)
    }

    fun cambiarClave(actual: String, nueva: String, repetida: String) {
        if (_clave.value.guardando) return
        val invalido = when {
            actual.isEmpty() -> "Escribe tu contraseña actual"
            nueva.length < 6 -> "La nueva necesita al menos 6 caracteres"
            nueva != repetida -> "Las contraseñas nuevas no coinciden"
            else -> null
        }
        if (invalido != null) {
            _clave.value = ClaveUiState(error = invalido)
            return
        }
        _clave.value = ClaveUiState(guardando = true)
        viewModelScope.launch {
            _clave.value = try {
                sesiones.cambiarClave(actual, nueva)
                ClaveUiState(lista = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                ClaveUiState(error = "La contraseña actual no es correcta")
            } catch (e: FirebaseNetworkException) {
                ClaveUiState(error = "Sin conexión a internet")
            } catch (e: Exception) {
                ClaveUiState(error = "No se pudo cambiar la contraseña")
            }
        }
    }

    fun limpiarClave() {
        if (!_clave.value.guardando) _clave.value = ClaveUiState()
    }
}
