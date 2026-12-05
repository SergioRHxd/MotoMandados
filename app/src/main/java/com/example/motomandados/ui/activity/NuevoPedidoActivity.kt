package com.example.motomandados.ui.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.admin.NuevoPedidoScreen
import com.example.motomandados.ui.common.setPantalla

class NuevoPedidoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Con id se edita; sin id se crea
        val pedidoId = intent.getStringExtra(PEDIDO_ID)
        val clienteId = intent.getStringExtra(CLIENTE_ID)
        setPantalla {
            NuevoPedidoScreen(pedidoId = pedidoId, clienteId = clienteId, onCerrar = { finish() })
        }
    }

    companion object {
        const val PEDIDO_ID = "pedidoId"
        const val CLIENTE_ID = "clienteId"
    }
}
