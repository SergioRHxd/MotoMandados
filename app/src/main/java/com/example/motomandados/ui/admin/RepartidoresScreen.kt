package com.example.motomandados.ui.admin

import android.widget.Toast
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.width
import com.example.motomandados.data.model.Cuenta
import com.example.motomandados.ui.common.IconoChat
import com.example.motomandados.ui.common.comoPesos
import com.example.motomandados.ui.common.enviarWhatsApp
import com.example.motomandados.ui.common.llamar
import com.example.motomandados.ui.theme.Crema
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
    var abierto by rememberSaveable { mutableStateOf<String?>(null) }
    var cambiandoClave by rememberSaveable { mutableStateOf<String?>(null) }
    var cambiandoTelefono by rememberSaveable { mutableStateOf<String?>(null) }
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
                        onAbrir = { abierto = fila.cuenta.id },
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
                        onAbrir = { abierto = fila.cuenta.id },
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

    state.filas.firstOrNull { it.cuenta.id == abierto }?.let { fila ->
        PanelRepartidor(
            fila,
            onTelefono = { cambiandoTelefono = fila.cuenta.id },
            onClave = {
                viewModel.limpiarClave()
                cambiandoClave = fila.cuenta.id
            },
            onCerrar = { abierto = null }
        )
    }

    state.filas.firstOrNull { it.cuenta.id == cambiandoTelefono }?.let { fila ->
        DialogoTelefono(
            fila.cuenta,
            onGuardar = {
                viewModel.cambiarTelefono(fila.cuenta.id, it)
                cambiandoTelefono = null
            },
            onCerrar = { cambiandoTelefono = null }
        )
    }

    state.filas.firstOrNull { it.cuenta.id == cambiandoClave }?.let { fila ->
        DialogoClave(viewModel, fila.cuenta, onCerrar = { cambiandoClave = null })
    }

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Tarjeta(
    fila: FilaRepartidor,
    onCambiar: () -> Unit,
    onAbrir: () -> Unit,
    modifier: Modifier
) {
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
        onClick = onAbrir,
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
                if (cuenta.activo) {
                    Text(
                        "Hoy: ${fila.entregas} · ${fila.efectivo.comoPesos()} efectivo",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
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
    var telefono by rememberSaveable { mutableStateOf("") }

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
            Campo("Teléfono (opcional)", telefono, KeyboardOptions(keyboardType = KeyboardType.Phone)) {
                telefono = it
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
                onClick = { viewModel.crear(nombre, usuario, contrasena, telefono) },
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

// Contacto, cifras del día y acciones de un repartidor
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PanelRepartidor(
    fila: FilaRepartidor,
    onTelefono: () -> Unit,
    onClave: () -> Unit,
    onCerrar: () -> Unit
) {
    val cuenta = fila.cuenta
    val context = LocalContext.current
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Crema
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(modifier = Modifier.size(44.dp), color = Amarillo, shape = CircleShape) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            cuenta.nombre.take(1).uppercase(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text(cuenta.nombre, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    Text("@${cuenta.usuario}", fontSize = 12.sp, color = suave)
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(color = Blanco, shape = RoundedCornerShape(14.dp), shadowElevation = 2.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        Dato(Icons.Outlined.Phone, "Teléfono", cuenta.telefono.ifBlank { "Sin teléfono" })
                    }
                    if (cuenta.telefono.isNotBlank()) {
                        Redondo(Icons.Outlined.Phone, "Llamar") { context.llamar(cuenta.telefono) }
                        Spacer(Modifier.width(8.dp))
                        Redondo(IconoChat, "WhatsApp") { context.enviarWhatsApp(cuenta.telefono) }
                    }
                }
            }
            Row(
                Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tercio = Modifier.weight(1f)
                Cifra("Efectivo", fila.efectivo.comoPesos(), Amarillo, Cafe, tercio)
                Cifra("Entregas", "${fila.entregas}", Verde, Cafe, tercio)
                Cifra("Falta pago", fila.faltaPago.comoPesos(), Rojo, Blanco, tercio)
            }
            val forma = RoundedCornerShape(10.dp)
            Button(
                onClick = onTelefono,
                shape = forma,
                colors = ButtonDefaults.buttonColors(containerColor = Amarillo, contentColor = Cafe),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) { Text("Editar teléfono") }
            Button(onClick = onClave, shape = forma, modifier = Modifier.fillMaxWidth()) {
                Text("Cambiar contraseña")
            }
        }
    }
}

@Composable
private fun DialogoTelefono(cuenta: Cuenta, onGuardar: (String) -> Unit, onCerrar: () -> Unit) {
    var telefono by rememberSaveable { mutableStateOf(cuenta.telefono) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Teléfono de ${cuenta.nombre}") },
        text = {
            Campo("Teléfono", telefono, KeyboardOptions(keyboardType = KeyboardType.Phone)) {
                telefono = it
            }
        },
        confirmButton = { TextButton(onClick = { onGuardar(telefono) }) { Text("Guardar") } },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar", color = CafeSuave) }
        }
    )
}

@Composable
private fun DialogoClave(viewModel: RepartidoresViewModel, cuenta: Cuenta, onCerrar: () -> Unit) {
    val estado by viewModel.clave.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var clave by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(estado.lista) {
        if (estado.lista) {
            Toast.makeText(context, "Contraseña actualizada", Toast.LENGTH_SHORT).show()
            viewModel.limpiarClave()
            onCerrar()
        }
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nueva contraseña") },
        text = {
            Column {
                Text(estado.error ?: "Para ${cuenta.nombre}. Anótala y compártela con él.")
                Spacer(Modifier.height(10.dp))
                // Visible a propósito, igual que en el alta
                Campo(
                    "Contraseña (mínimo 6)",
                    clave,
                    KeyboardOptions(keyboardType = KeyboardType.Password)
                ) { clave = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { viewModel.cambiarClave(cuenta.id, clave) },
                enabled = !estado.guardando
            ) { Text(if (estado.guardando) "Guardando…" else "Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar", color = CafeSuave) }
        }
    )
}

@Composable
private fun Cifra(etiqueta: String, valor: String, fondo: Color, texto: Color, modifier: Modifier) {
    Surface(modifier = modifier, color = fondo, contentColor = texto, shape = RoundedCornerShape(14.dp)) {
        Column(
            Modifier.padding(vertical = 10.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(etiqueta, fontSize = 12.sp, textAlign = TextAlign.Center)
            Text(valor, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

