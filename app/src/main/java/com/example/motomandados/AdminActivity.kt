package com.example.motomandados

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.motomandados.ui.admin.AdminScreen
import com.example.motomandados.ui.setPantalla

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
