package com.example.motomandados.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.example.motomandados.data.model.Lugar
import com.example.motomandados.ui.theme.CafeSuave
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.motomandados.data.model.Cliente
import com.example.motomandados.data.model.buscar
import com.example.motomandados.data.model.normalizado
import com.example.motomandados.ui.common.AppViewModelFactory
import com.example.motomandados.ui.common.CampoSuave
import com.example.motomandados.ui.common.EstadoVacio
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo

private const val NUEVO = ""

@Composable
fun ClientesScreen(
    onPedido: (String) -> Unit,
    viewModel: ClientesViewModel = viewModel(factory = AppViewModelFactory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var busqueda by rememberSaveable { mutableStateOf("") }
    // null: cerrado; vacío: alta; id: edición
    var abierto by rememberSaveable { mutableStateOf<String?>(null) }
    var porBorrar by rememberSaveable { mutableStateOf<String?>(null) }
    val visibles = state.clientes.buscar(busqueda)
    // Agenda: orden alfabético agrupado por inicial
    val grupos = remember(visibles) {
        visibles.sortedBy { it.nombre.normalizado() }.groupBy { c ->
            c.nombre.trim().firstOrNull()?.let { ch ->
                ch.uppercaseChar().takeIf { it.isLetter() }
            }?.toString()?.normalizado()?.uppercase() ?: "#"
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        TextField(
            value = busqueda,
            onValueChange = { busqueda = it },
            singleLine = true,
            placeholder = { Text("Buscar por nombre o teléfono") },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = CafeSuave) },
            shape = RoundedCornerShape(14.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Blanco,
                unfocusedContainerColor = Blanco,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )

        Box(Modifier.weight(1f)) {
            if (!state.cargando && visibles.isEmpty()) {
                EstadoVacio(
                    when {
                        state.error -> "No se pudieron cargar los clientes."
                        state.clientes.isEmpty() -> "Todavía no hay clientes."
                        else -> "Sin coincidencias."
                    }
                )
            }
            LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 10.dp)) {
                if (visibles.isNotEmpty()) {
                    item(key = "conteo") {
                        Text(
                            if (visibles.size == 1) "1 cliente" else "${visibles.size} clientes",
                            fontSize = 12.sp,
                            color = CafeSuave,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
                grupos.forEach { (letra, lista) ->
                    item(key = "letra$letra") {
                        Text(
                            letra,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Rojo,
                            modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 5.dp)
                        )
                    }
                    itemsIndexed(lista, key = { _, c -> c.id }) { i, cliente ->
                        FilaCliente(
                            cliente,
                            primera = i == 0,
                            ultima = i == lista.lastIndex,
                            modifier = Modifier.animateItem(),
                            onPedido = { onPedido(cliente.id) }
                        ) { abierto = cliente.id }
                    }
                }
            }
        }

        Button(
            onClick = { abierto = NUEVO },
            colors = ButtonDefaults.buttonColors(containerColor = Amarillo, contentColor = Cafe),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).height(32.dp),
            contentPadding = PaddingValues(0.dp)
        ) { Text("+ Nuevo cliente", fontSize = 14.sp) }
    }

    abierto?.let { id ->
        val cliente = state.clientes.firstOrNull { it.id == id }
        if (id == NUEVO || cliente != null) {
            PanelCliente(
                cliente,
                onGuardar = {
                    viewModel.guardar(it)
                    abierto = null
                },
                onPedido = {
                    abierto = null
                    onPedido(id)
                },
                onBorrar = { porBorrar = id },
                onQuitarLugar = { lugar -> cliente?.let { viewModel.quitarLugar(it.id, lugar) } },
                onCerrar = { abierto = null }
            )
        }
    }

    state.clientes.firstOrNull { it.id == porBorrar }?.let { cliente ->
        AlertDialog(
            onDismissRequest = { porBorrar = null },
            title = { Text("¿Borrar a ${cliente.nombre}?") },
            text = { Text("Sus pedidos anteriores se conservan en el historial.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.borrar(cliente.id)
                    porBorrar = null
                    abierto = null
                }) { Text("Borrar") }
            },
            dismissButton = {
                TextButton(onClick = { porBorrar = null }) { Text("Cancelar", color = Cafe) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilaCliente(
    cliente: Cliente,
    primera: Boolean,
    ultima: Boolean,
    modifier: Modifier,
    onPedido: () -> Unit,
    onClick: () -> Unit
) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val arriba = if (primera) 16.dp else 0.dp
    val abajo = if (ultima) 16.dp else 0.dp
    Surface(
        onClick = onClick,
        color = Blanco,
        shape = RoundedCornerShape(arriba, arriba, abajo, abajo),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(cliente.nombre, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    if (cliente.telefono.isNotBlank()) {
                        Text(cliente.telefono, fontSize = 12.sp, color = suave)
                    }
                }
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEAF3DF))
                        .clickable(onClick = onPedido),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        "Nuevo pedido",
                        Modifier.size(18.dp),
                        tint = Color(0xFF4F7A1F)
                    )
                }
            }
            if (!ultima) HorizontalDivider(color = GrisCalido)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PanelCliente(
    cliente: Cliente?,
    onGuardar: (Cliente) -> Unit,
    onPedido: () -> Unit,
    onBorrar: () -> Unit,
    onQuitarLugar: (Lugar) -> Unit,
    onCerrar: () -> Unit
) {
    var nombre by rememberSaveable(cliente?.id) { mutableStateOf(cliente?.nombre.orEmpty()) }
    var telefono by rememberSaveable(cliente?.id) { mutableStateOf(cliente?.telefono.orEmpty()) }
    var direccion by rememberSaveable(cliente?.id) { mutableStateOf(cliente?.direccion.orEmpty()) }
    var referencias by rememberSaveable(cliente?.id) {
        mutableStateOf(cliente?.referencias.orEmpty())
    }
    val palabras = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
    val frases = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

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
            Text(
                if (cliente == null) "Nuevo cliente" else "Editar cliente",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
            CampoSuave("Nombre", nombre, teclado = palabras) { nombre = it }
            CampoSuave(
                "Teléfono",
                telefono,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Phone)
            ) { telefono = it }
            CampoSuave("Dirección", direccion, teclado = frases) { direccion = it }
            CampoSuave("Referencias", referencias, teclado = frases) { referencias = it }
            if (cliente != null && cliente.otros.isNotEmpty()) {
                Text("Otros lugares de entrega", fontSize = 12.sp, color = Rojo)
                cliente.otros.forEach { lugar ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF7F5E6), RoundedCornerShape(12.dp))
                            .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(lugar.direccion, fontSize = 14.sp)
                            if (lugar.referencias.isNotBlank()) {
                                Text(lugar.referencias, fontSize = 12.sp, color = CafeSuave)
                            }
                        }
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Rojo.copy(alpha = 0.10f))
                                .clickable { onQuitarLugar(lugar) },
                            contentAlignment = Alignment.Center
                        ) { Text("✕", fontSize = 13.sp, color = Rojo) }
                    }
                }
            }

            val forma = RoundedCornerShape(10.dp)
            Button(
                onClick = {
                    onGuardar(
                        Cliente(
                            id = cliente?.id.orEmpty(),
                            nombre = nombre.trim(),
                            telefono = telefono.trim(),
                            direccion = direccion.trim(),
                            referencias = referencias.trim()
                        )
                    )
                },
                enabled = nombre.isNotBlank(),
                shape = forma,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            ) { Text(if (cliente == null) "Guardar cliente" else "Guardar cambios") }
            if (cliente != null) {
                Button(
                    onClick = onPedido,
                    shape = forma,
                    colors = ButtonDefaults.buttonColors(containerColor = Amarillo, contentColor = Cafe),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Nuevo pedido para ${cliente.nombre.substringBefore(' ')}") }
                TextButton(
                    onClick = onBorrar,
                    colors = ButtonDefaults.textButtonColors(contentColor = Rojo),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Borrar cliente") }
            }
        }
    }
}
