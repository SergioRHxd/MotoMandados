package com.example.motomandados.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.ui.theme.Alerta
import com.example.motomandados.ui.theme.Navy900
import com.example.motomandados.ui.theme.Slate
import com.example.motomandados.ui.theme.Teal
import com.example.motomandados.ui.theme.TextoClaro
import com.example.motomandados.ui.theme.TextoSuave

@Composable
fun Pildora(texto: String, fondo: Color, colorTexto: Color, borde: Color? = null) {
    Surface(
        color = fondo,
        contentColor = colorTexto,
        shape = RoundedCornerShape(20.dp),
        border = borde?.let { BorderStroke(1.dp, it) }
    ) {
        Text(
            text = texto,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PildoraEstado(estado: EstadoPedido, repartidor: String? = null) {
    val texto = listOfNotNull(estado.etiqueta, repartidor).joinToString(" · ").uppercase()
    when (estado) {
        EstadoPedido.SIN_ASIGNAR -> Pildora(texto, Alerta, Navy900)
        EstadoPedido.ASIGNADO -> Pildora(texto, Slate, TextoClaro)
        EstadoPedido.EN_CAMINO -> Pildora(texto, Teal, Navy900)
        EstadoPedido.ENTREGADO -> Pildora(texto, Color.Transparent, TextoSuave, Slate)
    }
}

@Composable
fun TarjetaPedido(padding: Dp, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, Slate)
    ) {
        Column(Modifier.padding(padding), content = content)
    }
}
