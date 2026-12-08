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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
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

    // Con cinco pestañas, el texto se ajusta al ancho de la pantalla
    val ancho = LocalConfiguration.current.screenWidthDp
    val tamanoEtiqueta = when {
        ancho < 340 -> 9.sp
        ancho < 400 -> 10.sp
        else -> 11.sp
    }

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
        NavigationBar(containerColor = Blanco, tonalElevation = 0.dp) {
            destinos.forEachIndexed { i, destino ->
                NavigationBarItem(
                    selected = pestana == i,
                    onClick = { pestana = i },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (i == 1 && porCobrar.pedidos.isNotEmpty()) {
                                    Insignia(porCobrar.pedidos.size)
                                }
                            }
                        ) { Icon(destino.icono, destino.titulo) }
                    },
                    label = {
                        Text(
                            destino.titulo,
                            fontSize = tamanoEtiqueta,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = Amarillo,
                        selectedIconColor = Cafe,
                        selectedTextColor = Cafe,
                        unselectedIconColor = CafeSuave,
                        unselectedTextColor = CafeSuave
                    )
                )
            }
        }
    }
}
