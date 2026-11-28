package com.example.motomandados.ui.common

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.motomandados.MotoMandadosApp
import com.example.motomandados.ui.activity.MainActivity

// Cierra la sesión y limpia la pila de pantallas
fun ComponentActivity.cerrarSesion() {
    (application as MotoMandadosApp).sesiones.salir()
    startActivity(
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    )
}

@Composable
fun ConCerrarSesion(onSalir: () -> Unit, content: @Composable () -> Unit) {
    Column {
        TextButton(onClick = onSalir, modifier = Modifier.align(Alignment.End)) {
            Text("Cerrar sesión")
        }
        Box(Modifier.weight(1f)) { content() }
    }
}
