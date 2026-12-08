package com.example.motomandados.ui.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.admin.AdminRaiz
import com.example.motomandados.ui.common.cerrarSesion
import com.example.motomandados.ui.common.setPantalla

class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPantalla(bordeABorde = true) {
            AdminRaiz(
                onSalir = { cerrarSesion() },
                onModoRepartidor = {
                    startActivity(
                        Intent(this, RepartidorActivity::class.java)
                            .putExtra(RepartidorActivity.MODO_ADMIN, true)
                    )
                },
                onNuevoPedido = {
                    startActivity(Intent(this, NuevoPedidoActivity::class.java))
                },
                onEditar = { id ->
                    startActivity(
                        Intent(this, NuevoPedidoActivity::class.java)
                            .putExtra(NuevoPedidoActivity.PEDIDO_ID, id)
                    )
                },
                onPedidoCliente = { id ->
                    startActivity(
                        Intent(this, NuevoPedidoActivity::class.java)
                            .putExtra(NuevoPedidoActivity.CLIENTE_ID, id)
                    )
                }
            )
        }
    }
}
