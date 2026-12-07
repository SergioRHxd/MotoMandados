package com.example.motomandados.ui.admin

import androidx.compose.material.icons.filled.Check
import com.example.motomandados.data.model.EstadoPedido
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.example.motomandados.ui.common.CampoSuave
import com.example.motomandados.ui.common.aCentavos
import com.example.motomandados.ui.common.comoCampo
import com.example.motomandados.ui.theme.CafeSuave
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.ui.platform.LocalContext
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.ui.common.IconoChat
import com.example.motomandados.ui.common.enviarWhatsApp
import com.example.motomandados.ui.common.llamar
import com.example.motomandados.ui.theme.Verde
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.ui.common.EstadoPunto
import com.example.motomandados.ui.common.comoPesos
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.Crema
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo

// Panel inferior con los datos y acciones de un pedido
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelPedido(
    pedido: Pedido,
    onAsignar: () -> Unit,
    onEntregar: () -> Unit,
    onEditar: () -> Unit,
    onCancelar: () -> Unit,
    onCorregir: (Long) -> Unit,
    onCerrar: () -> Unit
) {
    var corrigiendo by rememberSaveable(pedido.id) { mutableStateOf(false) }
    val comprado = pedido.compraPagada != null
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val context = LocalContext.current
    val conTelefono = pedido.telefono.isNotBlank()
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
                Column(Modifier.weight(1f)) {
                    Text(pedido.tipo.etiqueta.uppercase(), fontSize = 11.sp, color = suave)
                    Text(pedido.cliente, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                }
                EstadoPunto(pedido.estado, pedido.repartidorNombre)
            }
            Spacer(Modifier.height(12.dp))
            Surface(color = Blanco, shape = RoundedCornerShape(14.dp), shadowElevation = 2.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                    if (pedido.origen.isNotBlank()) {
                        Dato(Icons.Outlined.ShoppingCart, "Recoger en", pedido.origen)
                        HorizontalDivider(color = GrisCalido)
                    }
                    Dato(
                        Icons.Outlined.Place,
                        if (pedido.origen.isBlank()) "Dirección" else "Entregar en",
                        listOf(pedido.direccion, pedido.referencias)
                            .filter { it.isNotBlank() }
                            .joinToString("\n")
                    )
                    HorizontalDivider(color = GrisCalido)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            Dato(Icons.Outlined.Phone, "Teléfono", pedido.telefono.ifBlank { "Sin teléfono" })
                        }
                        if (conTelefono) {
                            Redondo(Icons.Outlined.Phone, "Llamar") { context.llamar(pedido.telefono) }
                            Spacer(Modifier.width(8.dp))
                            Redondo(IconoChat, "WhatsApp") { context.enviarWhatsApp(pedido.telefono) }
                        }
                    }
                    HorizontalDivider(color = GrisCalido)
                    Dato(Icons.Outlined.ShoppingCart, "Pedido", pedido.detalle.ifBlank { "Sin detalle" })
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(color = Amarillo.copy(alpha = 0.45f), shape = RoundedCornerShape(14.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Cobrar en ${pedido.formaPago.etiqueta.lowercase()}",
                            fontSize = 12.sp,
                            color = suave
                        )
                        Text(
                            "Compra ${pedido.compra.comoPesos()} · " +
                                "Envío ${pedido.costoEnvio.comoPesos()}",
                            fontSize = 12.sp
                        )
                        if (comprado) EnlaceCorregir { corrigiendo = true }
                    }
                    Text(pedido.total.comoPesos(), fontSize = 24.sp, fontWeight = FontWeight.Medium)
                }
            }
            val forma = RoundedCornerShape(10.dp)
            if (conTelefono && pedido.total > 0) {
                OutlinedButton(
                    onClick = { context.enviarWhatsApp(pedido.telefono, resumenCobro(pedido)) },
                    shape = forma,
                    border = BorderStroke(1.dp, Verde),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Verde.copy(alpha = 0.12f),
                        contentColor = Cafe
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (comprado) "Enviar total al cliente" else "Enviar total aproximado")
                }
            }
            Spacer(Modifier.height(12.dp))
            if (comprado) {
                // El repartidor ya compró: no se reasigna, pero el admin puede cerrar la entrega
                Button(
                    onClick = onEntregar,
                    shape = forma,
                    colors = ButtonDefaults.buttonColors(containerColor = Verde, contentColor = Cafe),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Marcar entregado")
                }
                Text(
                    "Úsalo si el repartidor no puede hacerlo.",
                    fontSize = 11.sp,
                    color = suave,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                )
            } else {
                Button(
                    onClick = onAsignar,
                    shape = forma,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Person, contentDescription = null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (pedido.repartidorId == null) "Asignar repartidor" else "Reasignar repartidor")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onEditar,
                    shape = forma,
                    colors = ButtonDefaults.buttonColors(containerColor = Amarillo, contentColor = Cafe),
                    modifier = Modifier.weight(1f)
                ) { Text("Editar") }
                OutlinedButton(
                    onClick = onCancelar,
                    shape = forma,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Rojo),
                    modifier = Modifier.weight(1f)
                ) { Text("Cancelar") }
            }
        }
    }

    if (corrigiendo) {
        DialogoCompra(
            pedido,
            onGuardar = {
                onCorregir(it)
                corrigiendo = false
            },
            onCerrar = { corrigiendo = false }
        )
    }
}

@Composable
internal fun EnlaceCorregir(onClick: () -> Unit) {
    Text(
        "Corregir compra",
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = Rojo,
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 4.dp)
    )
}

// Cambia lo que el repartidor registró como pagado en la tienda
@Composable
internal fun DialogoCompra(pedido: Pedido, onGuardar: (Long) -> Unit, onCerrar: () -> Unit) {
    var monto by rememberSaveable { mutableStateOf(pedido.compra.comoCampo()) }
    val centavos = monto.aCentavos()
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Corregir compra") },
        text = {
            Column {
                CampoSuave(
                    "Pagado en la tienda",
                    monto,
                    teclado = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                ) { monto = it }
                if (pedido.estado == EstadoPedido.CANCELADO) {
                    Text(
                        "Pon 0 si la tienda devolvió el dinero.",
                        fontSize = 12.sp,
                        color = CafeSuave,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { centavos?.let(onGuardar) }, enabled = centavos != null) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar", color = CafeSuave) }
        }
    )
}

// Mensaje con el desglose para el cliente
private fun resumenCobro(pedido: Pedido): String {
    val forma = if (pedido.formaPago == FormaPago.EFECTIVO) "en efectivo" else "por transferencia"
    val aprox = pedido.compraPagada == null
    return if (aprox) {
        "Hola ${pedido.cliente}, este es el total aproximado de tu pedido:\n" +
            "Compra aprox.: ${pedido.compra.comoPesos()}\n" +
            "Envío: ${pedido.costoEnvio.comoPesos()}\n" +
            "Total aprox.: ${pedido.total.comoPesos()}\n" +
            "Pago $forma.\n" +
            "Te confirmamos el total al comprar."
    } else {
        "Hola ${pedido.cliente}, este es el total de tu pedido:\n" +
            "Compra: ${pedido.compra.comoPesos()}\n" +
            "Envío: ${pedido.costoEnvio.comoPesos()}\n" +
            "Total: ${pedido.total.comoPesos()}\n" +
            "Pago $forma."
    }
}

@Composable
internal fun Redondo(icono: ImageVector, descripcion: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Verde.copy(alpha = 0.12f), shape = CircleShape) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(icono, descripcion, Modifier.size(18.dp), tint = Cafe)
        }
    }
}

@Composable
internal fun Dato(icono: ImageVector, etiqueta: String, valor: String) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icono, contentDescription = null, Modifier.size(18.dp), tint = suave)
        Column {
            Text(etiqueta, fontSize = 11.sp, color = suave)
            Text(valor, fontSize = 14.sp)
        }
    }
}
