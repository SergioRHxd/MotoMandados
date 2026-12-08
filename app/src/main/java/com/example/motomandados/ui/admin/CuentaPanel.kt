package com.example.motomandados.ui.admin

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.motomandados.data.model.Cuenta
import com.example.motomandados.ui.common.CampoSuave
import com.example.motomandados.ui.common.IconoMoto
import com.example.motomandados.ui.common.PildoraModo
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.CafeSuave
import com.example.motomandados.ui.theme.Rojo

// Datos de la cuenta del admin y cierre de sesión
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelCuenta(
    viewModel: CuentaViewModel,
    cuenta: Cuenta?,
    onSalir: () -> Unit,
    onModoRepartidor: () -> Unit,
    onCerrar: () -> Unit
) {
    var nombre by rememberSaveable(cuenta?.id) { mutableStateOf(cuenta?.nombre.orEmpty()) }
    var telefono by rememberSaveable(cuenta?.id) { mutableStateOf(cuenta?.telefono.orEmpty()) }
    var cambiandoClave by rememberSaveable { mutableStateOf(false) }
    val suave = CafeSuave
    val forma = RoundedCornerShape(14.dp)

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Blanco
    ) {
        Column(
            Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(modifier = Modifier.size(44.dp), color = Amarillo, shape = CircleShape) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            (nombre.take(1).ifEmpty { "A" }).uppercase(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(
                        cuenta?.nombre?.ifBlank { "Mi cuenta" } ?: "Mi cuenta",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "@${cuenta?.usuario.orEmpty()} · Administrador",
                        fontSize = 12.sp,
                        color = suave
                    )
                }
                PildoraModo("Modo repartidor", IconoMoto) {
                    viewModel.activarRuta()
                    onModoRepartidor()
                }
            }
            CampoSuave(
                "Nombre",
                nombre,
                teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            ) { nombre = it }
            CampoSuave(
                "Teléfono",
                telefono,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Phone)
            ) { telefono = it }
            Button(
                onClick = {
                    viewModel.guardar(nombre, telefono)
                    onCerrar()
                },
                enabled = nombre.isNotBlank() && cuenta != null,
                colors = ButtonDefaults.buttonColors(containerColor = Rojo, contentColor = Blanco),
                shape = forma,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(48.dp)
            ) { Text("Guardar cambios") }
            OutlinedButton(
                onClick = {
                    viewModel.limpiarClave()
                    cambiandoClave = true
                },
                shape = forma,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Cambiar contraseña") }
            TextButton(
                onClick = onSalir,
                colors = ButtonDefaults.textButtonColors(contentColor = Rojo),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cerrar sesión") }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (cambiandoClave) {
        DialogoClaveAdmin(viewModel, onCerrar = { cambiandoClave = false })
    }
}

@Composable
private fun DialogoClaveAdmin(viewModel: CuentaViewModel, onCerrar: () -> Unit) {
    val estado by viewModel.clave.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var actual by rememberSaveable { mutableStateOf("") }
    var nueva by rememberSaveable { mutableStateOf("") }
    var repetida by rememberSaveable { mutableStateOf("") }
    val oculta: VisualTransformation = PasswordVisualTransformation()
    val teclado = KeyboardOptions(keyboardType = KeyboardType.Password)

    LaunchedEffect(estado.lista) {
        if (estado.lista) {
            Toast.makeText(context, "Contraseña actualizada", Toast.LENGTH_SHORT).show()
            viewModel.limpiarClave()
            onCerrar()
        }
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Cambiar contraseña") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoSuave("Contraseña actual", actual, teclado = teclado, transformacion = oculta) {
                    actual = it
                }
                CampoSuave("Nueva (mínimo 6)", nueva, teclado = teclado, transformacion = oculta) {
                    nueva = it
                }
                CampoSuave("Repite la nueva", repetida, teclado = teclado, transformacion = oculta) {
                    repetida = it
                }
                estado.error?.let { Text(it, fontSize = 12.sp, color = Rojo) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { viewModel.cambiarClave(actual, nueva, repetida) },
                enabled = !estado.guardando
            ) { Text(if (estado.guardando) "Guardando…" else "Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar", color = CafeSuave) }
        }
    )
}
