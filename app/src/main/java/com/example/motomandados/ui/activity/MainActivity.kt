package com.example.motomandados.ui.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.data.auth.Rol
import com.example.motomandados.ui.auth.LoginScreen
import com.example.motomandados.ui.common.setPantalla

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPantalla(bordeABorde = true) {
            LoginScreen(onSesion = { sesion ->
                val destino = when (sesion.rol) {
                    Rol.ADMIN -> AdminActivity::class.java
                    Rol.REPARTIDOR -> RepartidorActivity::class.java
                }
                startActivity(Intent(this, destino))
                finish()
            })
        }
    }
}
