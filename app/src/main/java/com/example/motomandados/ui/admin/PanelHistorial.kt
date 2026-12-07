package com.example.motomandados.ui.admin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.ui.common.IconoChat
import com.example.motomandados.ui.common.comoPesos
import com.example.motomandados.ui.common.enviarWhatsApp
import com.example.motomandados.ui.common.llamar
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.Crema
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde

// Detalle de un pedido del historial: contacto, tiempos y cobro
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PanelHistorial(
    pedido: Pedido,
    visual: Visual,
    onCobrar: () -> Unit,
    // null: la caja de esa compra ya se cerró
    onCorregir: ((Long) -> Unit)?,
    onCerrar: () -> Unit
) {
    var corrigiendo by rememberSaveable(pedido.id) { mutableStateOf(false) }
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val context = LocalContext.current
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
                Surface(color = visual.fondo, contentColor = visual.texto, shape = CircleShape) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(7.dp).background(visual.punto, CircleShape))
                        Text(visual.etiqueta, fontSize = 11.sp, modifier = Modifier.padding(start = 5.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Tarjeta {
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
                    if (pedido.telefono.isNotBlank()) {
                        Redondo(Icons.Outlined.Phone, "Llamar") { context.llamar(pedido.telefono) }
                        Spacer(Modifier.width(8.dp))
                        Redondo(IconoChat, "WhatsApp") { context.enviarWhatsApp(pedido.telefono) }
                    }
                }
                HorizontalDivider(color = GrisCalido)
                Dato(Icons.Outlined.ShoppingCart, "Pedido", pedido.detalle.ifBlank { "Sin detalle" })
            }
            Spacer(Modifier.height(8.dp))
            Tarjeta {
                Spacer(Modifier.height(6.dp))
                listOf(
                    "Creado" to pedido.creadoEn,
                    "Asignado" to pedido.asignadoEn,
                    "En camino" to pedido.enCaminoEn,
                    "Entregado" to pedido.entregadoEn,
                    "Cobrado" to pedido.cobradoEn,
                    "Cancelado" to pedido.canceladoEn
                ).filter { it.second > 0 }.forEach { (nombre, momento) ->
                    Paso(nombre, momento, pedido.creadoEn, if (nombre == "Cancelado") Rojo else Verde)
                }
                Spacer(Modifier.height(6.dp))
            }
            Spacer(Modifier.height(8.dp))
            Surface(color = Amarillo.copy(alpha = 0.45f), shape = RoundedCornerShape(14.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${pedido.formaPago.etiqueta} · ${pedido.repartidorNombre ?: "Sin asignar"}",
                            fontSize = 12.sp,
                            color = suave
                        )
                        Text(
                            "Compra ${pedido.compra.comoPesos()} · " +
                                "Envío ${pedido.costoEnvio.comoPesos()}",
                            fontSize = 12.sp
                        )
                        if (onCorregir != null) EnlaceCorregir { corrigiendo = true }
                    }
                    Text(pedido.total.comoPesos(), fontSize = 24.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (pedido.estado == EstadoPedido.CANCELADO && pedido.motivoCancelacion.isNotBlank()) {
                Surface(
                    color = Rojo.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text("Motivo de cancelación", fontSize = 11.sp, color = Rojo)
                        Text(pedido.motivoCancelacion, fontSize = 14.sp)
                    }
                }
            }
            if (pedido.estado == EstadoPedido.ENTREGADO && !pedido.pagado) {
                Button(
                    onClick = onCobrar,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Verde, contentColor = Cafe),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                ) { Text("Marcar cobrado") }
            }
        }
    }

    if (corrigiendo && onCorregir != null) {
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
private fun Tarjeta(content: @Composable () -> Unit) {
    Surface(color = Blanco, shape = RoundedCornerShape(14.dp), shadowElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) { content() }
    }
}

// Muestra la fecha solo si no fue el mismo día en que se creó
@Composable
private fun Paso(nombre: String, momento: Long, creado: Long, color: Color) {
    val mismoDia = inicioDelDia(momento) == inicioDelDia(creado)
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Text(nombre, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(start = 10.dp))
        Text(
            if (mismoDia) momento.hora() else "${momento.fechaCorta()} ${momento.hora()}",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
