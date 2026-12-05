package com.example.motomandados.ui.admin

import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.push.Avisos
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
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

data class FilaRepartidor(
    val cuenta: Cuenta,
    val pendientes: Int,
    val enCamino: Boolean,
    // Cifras de lo entregado hoy
    val entregas: Int = 0,
    val efectivo: Long = 0,
    val faltaPago: Long = 0
)

data class ClaveUiState(val guardando: Boolean = false, val error: String? = null, val lista: Boolean = false)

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
    pedidos: PedidoRepository,
    private val avisos: Avisos
) : ViewModel() {
    private val entregadosHoy = flow {
        val hoy = inicioDelDia(System.currentTimeMillis())
        emitAll(pedidos.entregadosEntre(hoy, sumarDias(hoy, 1)))
    }

    val uiState = combine(
        usuarios.cuentas(), pedidos.activos(), entregadosHoy
    ) { cuentas, activos, entregados ->
        RepartidoresUiState(
            cargando = false,
            filas = cuentas.sortedBy { it.nombre.lowercase() }.map { cuenta ->
                val suyos = activos.filter { it.repartidorId == cuenta.id }
                val hechos = entregados.filter { it.repartidorId == cuenta.id }
                FilaRepartidor(
                    cuenta,
                    pendientes = suyos.size,
                    enCamino = suyos.any { it.estado == EstadoPedido.EN_CAMINO },
                    entregas = hechos.size,
                    efectivo = hechos
                        .filter { it.cobradoAlEntregar && it.formaPago == FormaPago.EFECTIVO }
                        .sumOf { it.total },
                    faltaPago = hechos.filter { !it.pagado }.sumOf { it.total }
                )
            }
        )
    }
        .catch { emit(RepartidoresUiState(cargando = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RepartidoresUiState())

    private val _alta = MutableStateFlow(AltaUiState())
    val alta = _alta.asStateFlow()

    private val _clave = MutableStateFlow(ClaveUiState())
    val clave = _clave.asStateFlow()

    fun cambiarClave(id: String, nueva: String) {
        if (_clave.value.guardando) return
        if (nueva.length < 6) {
            _clave.value = ClaveUiState(error = "La contraseña necesita al menos 6 caracteres")
            return
        }
        _clave.value = ClaveUiState(guardando = true)
        viewModelScope.launch {
            val cambiada = try {
                avisos.cambiarClave(id, nueva)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            _clave.value =
                if (cambiada) ClaveUiState(lista = true)
                else ClaveUiState(error = "No se pudo cambiar. Revisa tu conexión.")
        }
    }

    fun limpiarClave() {
        if (!_clave.value.guardando) _clave.value = ClaveUiState()
    }

    fun cambiarTelefono(id: String, telefono: String) =
        usuarios.cambiarTelefono(id, telefono.trim())

    fun crear(nombre: String, usuario: String, contrasena: String, telefono: String) {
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
                usuarios.crear(nombreLimpio, usuarioLimpio, contrasena, telefono.trim())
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
