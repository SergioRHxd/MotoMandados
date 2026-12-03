package com.example.motomandados.ui.common

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.motomandados.MotoMandadosApp
import com.example.motomandados.data.push.Notificaciones
import com.example.motomandados.ui.activity.MainActivity
import com.example.motomandados.ui.activity.RepartidorActivity
import com.example.motomandados.ui.theme.CafeSuave
import kotlinx.coroutines.launch

// Cierra la sesión y limpia la pila de pantallas
fun ComponentActivity.cerrarSesion() {
    val sesiones = (application as MotoMandadosApp).sesiones
    lifecycleScope.launch {
        // Solo el repartidor registra token
        val uid = sesiones.uid
        if (this@cerrarSesion is RepartidorActivity && uid != null) {
            Notificaciones.quitarToken(uid)
        }
        sesiones.salir()
        startActivity(
            Intent(this@cerrarSesion, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}

// Encabezado con título y salida
@Composable
fun ConCerrarSesion(
    titulo: String,
    onSalir: () -> Unit,
    accion: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(titulo, fontSize = 24.sp, modifier = Modifier.weight(1f))
            accion()
            TextButton(
                onClick = onSalir,
                colors = ButtonDefaults.textButtonColors(contentColor = CafeSuave)
            ) {
                Text("Salir", fontSize = 13.sp)
            }
        }
        Box(Modifier.weight(1f)) { content() }
    }
}
