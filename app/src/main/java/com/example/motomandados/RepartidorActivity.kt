package com.example.motomandados

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.repartidor.RepartidorScreen
import com.example.motomandados.ui.setPantalla

class RepartidorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPantalla { RepartidorScreen() }
    }
}
