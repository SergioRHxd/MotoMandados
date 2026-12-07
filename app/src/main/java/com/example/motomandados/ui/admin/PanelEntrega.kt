package com.example.motomandados.ui.admin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.ui.common.comoPesos
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde
import androidx.compose.foundation.shape.RoundedCornerShape

// El admin cierra la entrega de un pedido en camino cuando el repartidor no puede
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PanelEntrega(
    pedido: Pedido,
    onEntregar: (Boolean, FormaPago) -> Unit,
    onCerrar: () -> Unit
) {
    val suave = MaterialTheme.colorScheme.onSurfaceVariant
    val forma = RoundedCornerShape(14.dp)
    var pago by rememberSaveable(pedido.id) { mutableStateOf(pedido.formaPago) }
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Blanco
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Entregar por ${pedido.repartidorNombre ?: "el repartidor"}",
                fontSize = 13.sp,
                color = suave
            )
            Text(pedido.cliente, fontSize = 12.sp, color = suave)
            Text(pedido.total.comoPesos(), fontSize = 44.sp, fontWeight = FontWeight.Light)
            Text(
                "¿Cómo pagó el cliente?",
                fontSize = 12.sp,
                color = suave,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp)
            )
            Segmentos(
                etiquetas = FormaPago.entries.map { it.etiqueta },
                seleccion = pago.ordinal,
                insignia = 0,
                onElegir = { pago = FormaPago.entries[it] },
                modifier = Modifier
            )
            if (pago == FormaPago.EFECTIVO) {
                Text(
                    "En efectivo se suma a la caja del repartidor.",
                    fontSize = 11.sp,
                    color = suave,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Button(
                onClick = { onEntregar(true, pago) },
                colors = ButtonDefaults.buttonColors(containerColor = Verde, contentColor = Cafe),
                shape = forma,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(48.dp)
            ) {
                Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cobrado y entregado")
            }
            OutlinedButton(
                onClick = { onEntregar(false, pago) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rojo),
                shape = forma,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)
            ) { Text("Entregado, falta el pago") }
            TextButton(onClick = onCerrar) { Text("Cancelar", color = suave) }
        }
    }
}
