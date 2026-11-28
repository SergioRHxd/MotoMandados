package com.example.motomandados.ui.admin

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.motomandados.data.model.TipoPedido
import com.example.motomandados.ui.common.AppViewModelFactory

@Composable
fun NuevoPedidoScreen(
    onGuardado: () -> Unit,
    viewModel: NuevoPedidoViewModel = viewModel(factory = AppViewModelFactory)
) {
    val context = LocalContext.current
    var tipo by rememberSaveable { mutableStateOf(TipoPedido.ABARROTES) }
    var cliente by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var detalle by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.guardado.collect { onGuardado() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Nuevo pedido", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TipoPedido.entries) { opcion ->
                FilterChip(
                    selected = tipo == opcion,
                    onClick = { tipo = opcion },
                    label = { Text(opcion.etiqueta) }
                )
            }
        }
        Campo("Cliente", cliente) { cliente = it }
        Campo("Dirección", direccion) { direccion = it }
        Campo("Teléfono", telefono, KeyboardType.Phone) { telefono = it }
        Campo("Detalle del pedido", detalle) { detalle = it }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                if (!viewModel.guardar(tipo, cliente, direccion, telefono, detalle)) {
                    Toast.makeText(
                        context, "Cliente y dirección son obligatorios", Toast.LENGTH_SHORT
                    ).show()
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Guardar pedido")
        }
    }
}

@Composable
private fun Campo(
    etiqueta: String,
    valor: String,
    teclado: KeyboardType = KeyboardType.Text,
    onCambio: (String) -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        keyboardOptions = KeyboardOptions(
            keyboardType = teclado,
            capitalization = KeyboardCapitalization.Sentences
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
