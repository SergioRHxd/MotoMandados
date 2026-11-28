package com.example.motomandados.ui.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.admin.NuevoPedidoScreen
import com.example.motomandados.ui.common.setPantalla

class NuevoPedidoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPantalla { NuevoPedidoScreen(onGuardado = { finish() }) }
    }
}
