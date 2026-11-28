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
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Borde
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.CafeSuave
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde

@Composable
fun Pildora(texto: String, fondo: Color, colorTexto: Color) {
    Surface(
        color = fondo,
        contentColor = colorTexto,
        shape = RoundedCornerShape(20.dp)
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
        EstadoPedido.SIN_ASIGNAR -> Pildora(texto, Rojo, Blanco)
        EstadoPedido.ASIGNADO -> Pildora(texto, Amarillo, Cafe)
        EstadoPedido.EN_CAMINO -> Pildora(texto, Verde, Cafe)
        EstadoPedido.ENTREGADO -> Pildora(texto, GrisCalido, CafeSuave)
    }
}

@Composable
fun TarjetaPedido(padding: Dp, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, Borde)
    ) {
        Column(Modifier.padding(padding), content = content)
    }
}
