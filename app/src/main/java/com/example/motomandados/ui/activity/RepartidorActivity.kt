package com.example.motomandados.ui.activity

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.motomandados.MotoMandadosApp
import com.example.motomandados.data.push.Notificaciones
import com.example.motomandados.ui.common.ConCerrarSesion
import com.example.motomandados.ui.common.cerrarSesion
import com.example.motomandados.ui.common.setPantalla
import com.example.motomandados.ui.repartidor.RepartidorScreen
import kotlinx.coroutines.launch

class RepartidorActivity : ComponentActivity() {
    private val pedirPermiso =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prepararAvisos()
        setPantalla {
            ConCerrarSesion("Tus pedidos", onSalir = { cerrarSesion() }) { RepartidorScreen() }
        }
    }

    // Permiso de notificaciones (Android 13+) y token de este teléfono
    private fun prepararAvisos() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val uid = (application as MotoMandadosApp).sesiones.uid ?: return
        lifecycleScope.launch {
            try {
                Notificaciones.registrarToken(uid)
            } catch (e: Exception) {
                Log.w("Avisos", "No se pudo registrar el token", e)
            }
        }
    }
}
