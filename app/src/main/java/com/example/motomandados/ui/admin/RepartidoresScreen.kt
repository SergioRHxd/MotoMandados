package com.example.motomandados.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.motomandados.ui.common.AppViewModelFactory
import com.example.motomandados.ui.common.EstadoVacio
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.CafeSuave
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde

private val FondoCampo = Color(0xFFF7F5E6)

@Composable
fun RepartidoresScreen(
    onCerrar: (() -> Unit)? = null,
    viewModel: RepartidoresViewModel = viewModel(factory = AppViewModelFactory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var nuevo by rememberSaveable { mutableStateOf(false) }
    var porQuitar by rememberSaveable { mutableStateOf<String?>(null) }
    val (activos, sinAcceso) = state.filas.partition { it.cuenta.activo }
    val suave = MaterialTheme.colorScheme.onSurfaceVariant

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        if (onCerrar != null) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Repartidores",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onCerrar,
                    colors = ButtonDefaults.textButtonColors(contentColor = CafeSuave)
                ) {
                    Text("Cerrar", fontSize = 13.sp)
                }
            }
        }
        Text(
            "${activos.size} con acceso · ${sinAcceso.size} sin acceso",
            fontSize = 12.sp,
            color = suave,
            modifier = Modifier.padding(top = 4.dp)
        )

        Box(Modifier.weight(1f)) {
            if (!state.cargando && state.filas.isEmpty()) {
                EstadoVacio(
                    if (state.error) "No se pudieron cargar los repartidores."
                    else "Todavía no hay repartidores."
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activos.isNotEmpty()) {
                    item(key = "activos") { Seccion("Activos") }
                }
                items(activos, key = { it.cuenta.id }) { fila ->
                    Tarjeta(
                        fila,
                        onCambiar = { porQuitar = fila.cuenta.id },
                        modifier = Modifier.animateItem()
                    )
                }
                if (sinAcceso.isNotEmpty()) {
                    item(key = "sinAcceso") { Seccion("Sin acceso") }
                }
                // Reactivar no pide confirmación
                items(sinAcceso, key = { it.cuenta.id }) { fila ->
                    Tarjeta(
                        fila,
                        onCambiar = { viewModel.cambiarAcceso(fila.cuenta.id, true) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        Button(
            onClick = {
                viewModel.limpiarAlta()
                nuevo = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = Amarillo, contentColor = Cafe),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).height(32.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text("+ Nuevo repartidor", fontSize = 14.sp)
        }
    }

    if (nuevo) PanelAlta(viewModel, onCerrar = { nuevo = false })

    state.filas.firstOrNull { it.cuenta.id == porQuitar }?.let { fila ->
        DialogoQuitar(
            fila,
            onConfirmar = {
                viewModel.cambiarAcceso(fila.cuenta.id, false)
                porQuitar = null
            },
            onCerrar = { porQuitar = null }
        )
    }
}

@Composable
private fun Seccion(titulo: String) {
    Text(
        titulo,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp)
    )
}

@Composable
private fun Tarjeta(fila: FilaRepartidor, onCambiar: () -> Unit, modifier: Modifier) {
    val cuenta = fila.cuenta
    val pedidos = if (fila.pendientes == 1) "1 pedido" else "${fila.pendientes} pedidos"
    val (texto, fondo, color) = when {
        !cuenta.activo -> Triple("Sin acceso", GrisCalido, Color(0xFF6B5A47))
        fila.enCamino -> Triple("En camino · $pedidos", Color(0xFFFFF3B8), Color(0xFF6B5300))
        fila.pendientes > 0 -> Triple("Asignado · $pedidos", Color(0xFFFFF3B8), Color(0xFF6B5300))
        else -> Triple("Libre", Color(0xFFEAF3DF), Color(0xFF4F7A1F))
    }
    val atenuado = Modifier.alpha(if (cuenta.activo) 1f else 0.65f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Blanco,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = atenuado.size(44.dp),
                color = if (cuenta.activo) Amarillo else GrisCalido,
                shape = CircleShape
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        cuenta.nombre.take(1).uppercase(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(atenuado.weight(1f).padding(start = 12.dp)) {
                Text(cuenta.nombre, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                if (cuenta.usuario.isNotBlank()) {
                    Text(
                        "@${cuenta.usuario}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = fondo,
                    contentColor = color,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        texto,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Switch(
                checked = cuenta.activo,
                onCheckedChange = { onCambiar() },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = Verde,
                    checkedThumbColor = Blanco,
                    uncheckedTrackColor = GrisCalido,
                    uncheckedThumbColor = Blanco,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PanelAlta(viewModel: RepartidoresViewModel, onCerrar: () -> Unit) {
    val alta by viewModel.alta.collectAsStateWithLifecycle()
    var nombre by rememberSaveable { mutableStateOf("") }
    var usuario by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(alta.creado) {
        if (alta.creado) {
            viewModel.limpiarAlta()
            onCerrar()
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Nuevo repartidor", fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Campo("Nombre", nombre, KeyboardOptions(capitalization = KeyboardCapitalization.Words)) {
                nombre = it
            }
            Campo("Usuario", usuario, KeyboardOptions(keyboardType = KeyboardType.Email)) {
                usuario = it
            }
            // Visible a propósito: el admin la anota y la comparte
            Campo("Contraseña", contrasena, KeyboardOptions(keyboardType = KeyboardType.Password)) {
                contrasena = it
            }
            Text(
                alta.error ?: "Mínimo 6 caracteres. Anótala y compártela con él.",
                fontSize = 12.sp,
                color = if (alta.error != null) Rojo
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { viewModel.crear(nombre, usuario, contrasena) },
                enabled = !alta.guardando,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Rojo,
                    contentColor = Blanco,
                    disabledContainerColor = Rojo,
                    disabledContentColor = Blanco
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (alta.guardando) {
                    CircularProgressIndicator(
                        color = Blanco,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text("Crear cuenta")
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun Campo(
    etiqueta: String,
    valor: String,
    teclado: KeyboardOptions,
    onCambio: (String) -> Unit
) {
    TextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        keyboardOptions = teclado,
        shape = RoundedCornerShape(12.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = FondoCampo,
            unfocusedContainerColor = FondoCampo,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun DialogoQuitar(fila: FilaRepartidor, onConfirmar: () -> Unit, onCerrar: () -> Unit) {
    val aviso = if (fila.pendientes > 0) {
        "\n\nTiene pedidos pendientes (${fila.pendientes}): reasígnalos."
    } else ""
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("¿Quitar acceso a ${fila.cuenta.nombre}?") },
        text = {
            Text("Ya no podrá entrar ni recibir pedidos. Puedes reactivarlo cuando quieras.$aviso")
        },
        confirmButton = {
            Button(onClick = onConfirmar, shape = RoundedCornerShape(10.dp)) {
                Text("Quitar acceso")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    )
}
