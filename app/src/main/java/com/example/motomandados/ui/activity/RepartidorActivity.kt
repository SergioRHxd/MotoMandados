package com.example.motomandados.ui.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.repartidor.RepartidorScreen
import com.example.motomandados.ui.common.setPantalla

class RepartidorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPantalla { RepartidorScreen() }
    }
}
