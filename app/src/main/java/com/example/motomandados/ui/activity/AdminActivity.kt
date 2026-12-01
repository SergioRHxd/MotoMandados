package com.example.motomandados.ui.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.admin.AdminScreen
import com.example.motomandados.ui.common.ConCerrarSesion
import com.example.motomandados.ui.common.cerrarSesion
import com.example.motomandados.ui.common.setPantalla

class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPantalla {
            ConCerrarSesion("Pedidos", onSalir = { cerrarSesion() }) {
                AdminScreen(
                    onNuevoPedido = {
                        startActivity(Intent(this, NuevoPedidoActivity::class.java))
                    },
                    onEditar = { id ->
                        startActivity(
                            Intent(this, NuevoPedidoActivity::class.java)
                                .putExtra(NuevoPedidoActivity.PEDIDO_ID, id)
                        )
                    }
                )
            }
        }
    }
}
