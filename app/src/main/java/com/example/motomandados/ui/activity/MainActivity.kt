package com.example.motomandados.ui.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.home.InicioScreen
import com.example.motomandados.ui.common.setPantalla

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPantalla {
            InicioScreen(
                onAdmin = { startActivity(Intent(this, AdminActivity::class.java)) },
                onRepartidor = { startActivity(Intent(this, RepartidorActivity::class.java)) }
            )
        }
    }
}
