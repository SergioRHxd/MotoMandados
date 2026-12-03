package com.example.motomandados.ui.common

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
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

// Etiqueta tenue con punto de color
@Composable
fun EstadoPunto(estado: EstadoPedido, repartidor: String? = null) {
    val color by animateColorAsState(
        targetValue = when (estado) {
            EstadoPedido.SIN_ASIGNAR, EstadoPedido.CANCELADO -> Rojo
            EstadoPedido.ASIGNADO -> Amarillo
            EstadoPedido.EN_CAMINO -> Verde
            EstadoPedido.ENTREGADO -> GrisCalido
        },
        animationSpec = tween(400),
        label = "estado"
    )
    val alfa = if (color == Rojo) 0.07f else 0.35f
    Row(
        modifier = Modifier
            .background(color.copy(alpha = alfa), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        val texto = listOfNotNull(
            estado.etiqueta.replaceFirstChar { it.uppercase() },
            repartidor
        ).joinToString(" · ")
        Text(texto, fontSize = 11.sp)
    }
}

@Composable
fun TarjetaPedido(
    modifier: Modifier = Modifier,
    seleccionada: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val forma = RoundedCornerShape(14.dp)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = forma,
        colors = CardDefaults.cardColors(containerColor = Blanco),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = if (seleccionada) BorderStroke(1.5.dp, Rojo) else null
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .animateContentSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            content = content
        )
    }
}

// Indicador rojo con el número centrado
@Composable
fun Insignia(numero: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(18.dp)
            .defaultMinSize(minWidth = 18.dp)
            .background(Rojo, CircleShape)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "$numero",
            color = Blanco,
            style = TextStyle(
                fontSize = 10.sp,
                lineHeight = 10.sp,
                textAlign = TextAlign.Center,
                lineHeightStyle = LineHeightStyle(
                    LineHeightStyle.Alignment.Center,
                    LineHeightStyle.Trim.None
                )
            )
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
