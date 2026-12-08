package com.example.motomandados.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.motomandados.ui.theme.Borde
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.Rojo
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import com.example.motomandados.ui.theme.Amarillo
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
import com.example.motomandados.ui.theme.CafeSuave
import kotlinx.coroutines.launch

// Cierra la sesión y limpia la pila de pantallas
fun ComponentActivity.cerrarSesion() {
    val sesiones = (application as MotoMandadosApp).sesiones
    lifecycleScope.launch {
        // Libera el token de este teléfono (repartidor o admin en modo repartidor)
        val uid = sesiones.uid
        if (uid != null) {
            try {
                Notificaciones.quitarToken(uid)
            } catch (e: Exception) {
                // Sin conexión: se cierra la sesión de todos modos
            }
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
    // Con inicial, el círculo de la cuenta reemplaza a "Salir"
    inicial: String? = null,
    onCuenta: () -> Unit = {},
    // Botón de cambio de modo (admin ↔ repartidor); reemplaza a "Salir"
    modo: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(titulo, fontSize = 24.sp, modifier = Modifier.weight(1f))
            accion()
            if (modo != null) {
                Box(Modifier.padding(end = 12.dp)) { modo() }
            } else if (inicial != null) {
                Box(
                    Modifier
                        .padding(end = 12.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Amarillo)
                        .clickable(onClick = onCuenta),
                    contentAlignment = Alignment.Center
                ) { Text(inicial, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
            } else {
                TextButton(
                    onClick = onSalir,
                    colors = ButtonDefaults.textButtonColors(contentColor = CafeSuave)
                ) {
                    Text("Salir", fontSize = 13.sp)
                }
            }
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

// Botón en forma de píldora para cambiar de modo
@Composable
fun PildoraModo(texto: String, icono: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Amarillo,
        border = BorderStroke(1.dp, Borde),
        modifier = Modifier.height(34.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icono, null, tint = Rojo, modifier = Modifier.size(18.dp))
            Text(
                texto,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Cafe,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}
