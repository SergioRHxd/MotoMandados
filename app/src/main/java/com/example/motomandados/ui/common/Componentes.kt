package com.example.motomandados.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motomandados.data.model.EstadoPedido
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde

// Punto de color y nombre del estado
@Composable
fun EstadoPunto(estado: EstadoPedido, repartidor: String? = null) {
    val color by animateColorAsState(
        targetValue = when (estado) {
            EstadoPedido.SIN_ASIGNAR -> Rojo
            EstadoPedido.ASIGNADO -> Amarillo
            EstadoPedido.EN_CAMINO -> Verde
            EstadoPedido.ENTREGADO -> GrisCalido
        },
        animationSpec = tween(400),
        label = "estado"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
        val texto = listOfNotNull(
            estado.etiqueta.replaceFirstChar { it.uppercase() },
            repartidor
        ).joinToString(" · ")
        Text(texto, fontSize = 11.sp)
    }
}

@Composable
fun TarjetaPedido(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Blanco)
    ) {
        Column(
            Modifier.animateContentSize().padding(horizontal = 14.dp, vertical = 12.dp),
            content = content
        )
    }
}

@Composable
fun EstadoVacio(mensaje: String) {
    Text(
        mensaje,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
    )
}
