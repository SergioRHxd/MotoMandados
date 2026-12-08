package com.example.motomandados.ui.admin

import androidx.compose.runtime.mutableStateOf
import androidx.activity.compose.BackHandler
import com.example.motomandados.ui.common.IconoDirectorio
import com.example.motomandados.ui.common.Insignia
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.motomandados.ui.common.AppViewModelFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import com.example.motomandados.ui.common.ConCerrarSesion
import com.example.motomandados.ui.common.IconoEstadisticas
import com.example.motomandados.ui.common.IconoLista
import com.example.motomandados.ui.common.IconoPersonas
import com.example.motomandados.ui.common.IconoReloj
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Cafe
import com.example.motomandados.ui.theme.CafeSuave

private data class Destino(val titulo: String, val icono: ImageVector)

// Contenedor del admin: encabezado, pestaña activa y barra inferior
@Composable
fun AdminRaiz(
    onSalir: () -> Unit,
    onModoRepartidor: () -> Unit,
    onNuevoPedido: () -> Unit,
    onEditar: (String) -> Unit,
    onPedidoCliente: (String) -> Unit
) {
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    val historial: HistorialViewModel = viewModel(factory = AppViewModelFactory)
    val porCobrar by historial.porCobrar.collectAsStateWithLifecycle()
    val cuentaVm: CuentaViewModel = viewModel(factory = AppViewModelFactory)
    val cuenta by cuentaVm.cuenta.collectAsStateWithLifecycle()
    var verCuenta by rememberSaveable { mutableStateOf(false) }
    val destinos = listOf(
        Destino("Pedidos", IconoLista),
        Destino("Historial", IconoReloj),
        Destino("Repartidores", IconoPersonas),
        Destino("Clientes", IconoDirectorio),
        Destino("Estadísticas", IconoEstadisticas)
    )

    // Atrás regresa a Pedidos antes de salir
    BackHandler(enabled = pestana != 0) { pestana = 0 }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Box(Modifier.weight(1f)) {
            ConCerrarSesion(
                destinos[pestana].titulo,
                onSalir,
                inicial = (cuenta?.nombre?.take(1)?.ifEmpty { null } ?: "A").uppercase(),
                onCuenta = { verCuenta = true }
            ) {
                when (pestana) {
                    0 -> AdminScreen(onNuevoPedido = onNuevoPedido, onEditar = onEditar)
                    1 -> HistorialScreen(historial)
                    2 -> RepartidoresScreen()
                    4 -> EstadisticasScreen()
                    else -> ClientesScreen(onPedido = onPedidoCliente)
                }
            }
        }
        if (verCuenta) {
            PanelCuenta(
                cuentaVm,
                cuenta,
                onSalir = {
                    verCuenta = false
                    onSalir()
                },
                onModoRepartidor = {
                    verCuenta = false
                    onModoRepartidor()
                },
                onCerrar = { verCuenta = false }
            )
        }
        BarraInferior(
            destinos = destinos,
            actual = pestana,
            porCobrar = porCobrar.pedidos.size,
            onElegir = { pestana = it }
        )
    }
}

// Barra inferior propia: cada pestaña usa un quinto del ancho y el texto se reduce hasta caber
@Composable
private fun BarraInferior(
    destinos: List<Destino>,
    actual: Int,
    porCobrar: Int,
    onElegir: (Int) -> Unit
) {
    Surface(color = Blanco) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .height(68.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinos.forEachIndexed { i, destino ->
                val activo = i == actual
                val color = if (activo) Cafe else CafeSuave
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) { onElegir(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier
                            .width(56.dp)
                            .height(30.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (activo) Amarillo else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        BadgedBox(
                            badge = { if (i == 1 && porCobrar > 0) Insignia(porCobrar) }
                        ) { Icon(destino.icono, destino.titulo, tint = color) }
                    }
                    Spacer(Modifier.height(4.dp))
                    TextoAjustado(destino.titulo, 11.sp, color, activo)
                }
            }
        }
    }
}

// Texto de una línea que reduce su tamaño hasta caber en el ancho disponible
@Composable
private fun TextoAjustado(texto: String, maximo: TextUnit, color: Color, negrita: Boolean) {
    var tamano by remember(texto, maximo) { mutableStateOf(maximo) }
    Text(
        texto,
        color = color,
        fontSize = tamano,
        fontWeight = if (negrita) FontWeight.Medium else FontWeight.Normal,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.padding(horizontal = 2.dp),
        onTextLayout = {
            if (it.didOverflowWidth && tamano.value > 7f) tamano = (tamano.value - 0.5f).sp
        }
    )
}
