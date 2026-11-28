package com.example.motomandados.ui.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.admin.AdminScreen
import com.example.motomandados.ui.common.setPantalla

class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setPantalla {
            AdminScreen(
                onNuevoPedido = { startActivity(Intent(this, NuevoPedidoActivity::class.java)) }
            )
        }
    }
}
