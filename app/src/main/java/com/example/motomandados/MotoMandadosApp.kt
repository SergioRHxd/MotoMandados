package com.example.motomandados

import kotlinx.coroutines.flow.MutableStateFlow
import com.example.motomandados.ui.admin.AvisoFallido
import android.app.Application
import android.widget.Toast
import kotlinx.coroutines.MainScope
import com.example.motomandados.data.auth.SesionRepository
import com.example.motomandados.data.push.Avisos
import com.example.motomandados.data.push.Notificaciones
import com.example.motomandados.data.repository.ClienteRepository
import com.example.motomandados.data.repository.PedidoRepository
import com.example.motomandados.data.repository.UsuarioRepository

// Punto único de creación de los repositorios
class MotoMandadosApp : Application() {
    val repository by lazy {
        PedidoRepository(alFallar = {
            Toast.makeText(this, "No se pudo guardar el cambio", Toast.LENGTH_LONG).show()
        })
    }
    val usuarios by lazy {
        UsuarioRepository(this, alFallar = {
            Toast.makeText(this, "No se pudo guardar el cambio", Toast.LENGTH_LONG).show()
        })
    }
    val clientes by lazy {
        ClienteRepository(alFallar = {
            Toast.makeText(this, "No se pudo guardar el cambio", Toast.LENGTH_LONG).show()
        })
    }
    val sesiones by lazy { SesionRepository() }
    val avisos by lazy { Avisos() }

    // Aviso que no salió; lo muestra la pantalla de pedidos del admin
    val avisoFallido = MutableStateFlow<AvisoFallido?>(null)

    // Trabajo que debe seguir aunque se cierre la pantalla que lo inició
    val alcance = MainScope()

    override fun onCreate() {
        super.onCreate()
        Notificaciones.crearCanal(this)
    }
}
