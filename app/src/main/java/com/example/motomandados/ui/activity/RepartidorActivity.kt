package com.example.motomandados.ui.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.common.ConCerrarSesion
import com.example.motomandados.ui.common.cerrarSesion
import com.example.motomandados.ui.common.setPantalla
import com.example.motomandados.ui.repartidor.RepartidorScreen

class RepartidorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPantalla {
            ConCerrarSesion("Tus pedidos", onSalir = { cerrarSesion() }) { RepartidorScreen() }
        }
    }
}
