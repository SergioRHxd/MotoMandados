package com.example.motomandados

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.InicioScreen
import com.example.motomandados.ui.setPantalla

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
