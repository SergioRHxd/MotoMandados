package com.example.motomandados.ui.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.admin.RepartidoresScreen
import com.example.motomandados.ui.common.setPantalla

class RepartidoresActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPantalla { RepartidoresScreen(onCerrar = { finish() }) }
    }
}
