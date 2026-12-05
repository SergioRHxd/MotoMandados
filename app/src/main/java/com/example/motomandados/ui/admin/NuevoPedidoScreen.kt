package com.example.motomandados.ui.admin

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.motomandados.ui.common.IconoBandera
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.motomandados.data.model.ClienteFrecuente
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import com.example.motomandados.data.model.ResumenCaja
import com.example.motomandados.data.model.TipoPedido
import com.example.motomandados.ui.common.AppViewModelFactory
import com.example.motomandados.ui.common.aCentavos
import com.example.motomandados.ui.common.comoCampo
import com.example.motomandados.ui.common.comoPesos
import com.example.motomandados.ui.theme.Amarillo
import com.example.motomandados.ui.theme.Blanco
import com.example.motomandados.ui.theme.Borde
import com.example.motomandados.ui.theme.CafeSuave
import com.example.motomandados.ui.theme.GrisCalido
import com.example.motomandados.ui.theme.Rojo
import com.example.motomandados.ui.theme.Verde
import java.text.Normalizer

private val AmarilloSuave = Color(0xFFFDF2BC)
private val VerdeTexto = Color(0xFF5D7F2E)

@Composable
fun NuevoPedidoScreen(
    pedidoId: String?,
    clienteId: String? = null,
    onCerrar: () -> Unit,
    viewModel: NuevoPedidoViewModel = viewModel(factory = AppViewModelFactory)
) {
    val context = LocalContext.current
    val original by viewModel.original.collectAsStateWithLifecycle()
    val clienteInicial by viewModel.clienteInicial.collectAsStateWithLifecycle()
    var tipo by rememberSaveable { mutableStateOf(TipoPedido.ABARROTES) }
    var cliente by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var referencias by rememberSaveable { mutableStateOf("") }
    var detalle by rememberSaveable { mutableStateOf("") }
    var compra by rememberSaveable { mutableStateOf("") }
    var envio by rememberSaveable { mutableStateOf("") }
    var formaPago by rememberSaveable { mutableStateOf(FormaPago.EFECTIVO) }
    var rellenado by rememberSaveable { mutableStateOf(false) }
    var repartidorId by rememberSaveable { mutableStateOf<String?>(null) }
    val clientes by viewModel.clientes.collectAsStateWithLifecycle()
    val cajas by viewModel.cajas.collectAsStateWithLifecycle()

    fun avisar(mensaje: String) = Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()

    LaunchedEffect(pedidoId, clienteId) {
        pedidoId?.let(viewModel::cargar)
        if (pedidoId == null && clienteId != null) {
            viewModel.cargarCliente(clienteId)
        }
    }

    // Se rellena una sola vez para no pisar lo que ya se escribió
    LaunchedEffect(original) {
        val pedido = original ?: return@LaunchedEffect
        if (rellenado) return@LaunchedEffect
        tipo = pedido.tipo
        cliente = pedido.cliente
        telefono = pedido.telefono
        direccion = pedido.direccion
        referencias = pedido.referencias
        detalle = pedido.detalle
        compra = pedido.costoCompra.comoCampo()
        envio = pedido.costoEnvio.comoCampo()
        formaPago = pedido.formaPago
        rellenado = true
    }

    LaunchedEffect(clienteInicial) {
        val clienteSelec = clienteInicial ?: return@LaunchedEffect
        if (rellenado) return@LaunchedEffect
        cliente = clienteSelec.nombre
        telefono = clienteSelec.telefono
        direccion = clienteSelec.direccion
        referencias = clienteSelec.referencias
        rellenado = true
    }

    LaunchedEffect(Unit) {
        viewModel.cerrar.collect { guardado ->
            if (!guardado) avisar("No se pudo cargar el pedido")
            onCerrar()
        }
    }

    val centavosCompra = compra.aCentavos()
    val centavosEnvio = envio.aCentavos()
    val total = (centavosCompra ?: 0) + (centavosEnvio ?: 0)
    val listo = pedidoId == null || rellenado

    // Hasta dos clientes anteriores que coinciden con lo escrito
    val sugerencias = remember(cliente, telefono, clientes) {
        val buscado = cliente.normalizado()
        val digitos = cliente.filter(Char::isDigit)
        if (pedidoId != null || buscado.length < 2) emptyList()
        else clientes
            .filter {
                it.nombre.normalizado().contains(buscado) ||
                    (digitos.length >= 3 && it.telefono.filter(Char::isDigit).contains(digitos))
            }
            .filterNot { it.nombre.normalizado() == buscado && it.telefono == telefono.trim() }
            .take(2)
    }

    fun usar(elegido: ClienteFrecuente) {
        cliente = elegido.nombre
        telefono = elegido.telefono
        direccion = elegido.direccion
        referencias = elegido.referencias
    }

    fun guardar() {
        if (cliente.isBlank() || direccion.isBlank()) {
            avisar("Cliente y dirección son obligatorios")
        } else if (centavosCompra == null || centavosEnvio == null) {
            avisar("Revisa los importes")
        } else {
            viewModel.guardar(
                Pedido(
                    id = pedidoId.orEmpty(),
                    tipo = tipo,
                    cliente = cliente.trim(),
                    direccion = direccion.trim(),
                    telefono = telefono.trim(),
                    detalle = detalle.trim(),
                    costoCompra = centavosCompra,
                    costoEnvio = centavosEnvio,
                    formaPago = formaPago,
                    referencias = referencias.trim()
                ),
                repartidor = cajas.firstOrNull { it.repartidor.id == repartidorId }?.repartidor
                    ?.takeIf { pedidoId == null }
            )
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (pedidoId == null) "Nuevo pedido" else "Editar pedido",
                fontSize = 24.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onCerrar,
                colors = ButtonDefaults.textButtonColors(contentColor = CafeSuave)
            ) { Text("Cerrar", fontSize = 13.sp) }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TipoPedido.entries.forEach { opcion ->
                    val etiqueta =
                        if (opcion == TipoPedido.PAGO_SERVICIO) "Pagos" else opcion.etiqueta
                    Opcion(etiqueta, tipo == opcion, Verde, CircleShape) { tipo = opcion }
                }
            }
            Seccion("Cliente") {
                val sangria = Modifier.padding(start = 58.dp, end = 14.dp)
                Campo("Nombre", cliente, icono = Icons.Outlined.Person) { cliente = it }
                sugerencias.forEach { sugerido ->
                    Sugerencia(sugerido) { usar(sugerido) }
                }
                HorizontalDivider(sangria, color = GrisCalido)
                Campo("Teléfono", telefono, KeyboardType.Phone, icono = Icons.Outlined.Phone) {
                    telefono = it
                }
                HorizontalDivider(sangria, color = GrisCalido)
                Campo("Dirección", direccion, icono = Icons.Outlined.Place) { direccion = it }
                HorizontalDivider(sangria, color = GrisCalido)
                Campo("Referencias (opcional)", referencias, icono = IconoBandera) {
                    referencias = it
                }
            }
            Seccion("Pedido") {
                Campo("¿Qué pidió? ¿Dónde se compra?", detalle) { detalle = it }
            }
            Seccion("Dinero") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Campo(
                        "Compra aprox.", compra, KeyboardType.Decimal, Modifier.weight(1f),
                        nota = "La adelanta el repartidor"
                    ) { compra = it }
                    VerticalDivider(Modifier.height(48.dp), color = GrisCalido)
                    Campo(
                        "Envío", envio, KeyboardType.Decimal, Modifier.weight(1f),
                        nota = "Ganancia del negocio", colorNota = VerdeTexto
                    ) { envio = it }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .background(GrisCalido, RoundedCornerShape(10.dp))
                        .padding(3.dp)
                ) {
                    FormaPago.entries.forEach { forma ->
                        Opcion(
                            forma.etiqueta,
                            formaPago == forma,
                            Amarillo,
                            RoundedCornerShape(8.dp),
                            Modifier.weight(1f),
                            Color.Transparent
                        ) { formaPago = forma }
                    }
                }
            }
            // Solo al crear; reasignar sigue en el panel del pedido
            if (pedidoId == null && cajas.isNotEmpty()) {
                Seccion("Asignar ahora", extra = "opcional") {
                    cajas.forEachIndexed { i, (repartidor, caja) ->
                        if (i > 0) {
                            HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = GrisCalido)
                        }
                        OpcionRepartidor(
                            repartidor.nombre,
                            caja,
                            compraEstimada = centavosCompra ?: 0,
                            elegido = repartidorId == repartidor.id
                        ) {
                            repartidorId = if (repartidorId == repartidor.id) null else repartidor.id
                        }
                    }
                }
            }
        }

        // Total y guardar siempre visibles
        Surface(
            color = Blanco,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            shadowElevation = 8.dp
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Cobrar al cliente", fontSize = 12.sp, color = CafeSuave)
                    AnimatedContent(targetState = total, label = "total") {
                        Text(it.comoPesos(), fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    }
                    val ganancia = centavosEnvio ?: 0
                    if (ganancia > 0) {
                        Text("Ganancia ${ganancia.comoPesos()}", fontSize = 11.sp, color = VerdeTexto)
                    }
                }
                Spacer(Modifier.width(18.dp))
                Button(
                    onClick = { guardar() },
                    enabled = listo,
                    colors = ButtonDefaults.buttonColors(containerColor = Rojo),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text(if (pedidoId == null) "Guardar pedido" else "Guardar cambios")
                }
            }
        }
    }
}

@Composable
private fun Opcion(
    texto: String,
    activa: Boolean,
    colorActivo: Color,
    forma: androidx.compose.ui.graphics.Shape,
    modifier: Modifier = Modifier,
    colorInactivo: Color = Blanco,
    onClick: () -> Unit
) {
    val fondo by animateColorAsState(if (activa) colorActivo else colorInactivo, label = texto)
    Box(
        modifier
            .clip(forma)
            .background(fondo)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(texto, fontSize = 12.sp)
    }
}

@Composable
private fun Seccion(
    titulo: String,
    extra: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(start = 2.dp, top = 12.dp, bottom = 5.dp)) {
        Text(
            titulo,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        if (extra != null) Text(extra, fontSize = 12.sp, color = CafeSuave)
    }
    Surface(color = Blanco, shape = RoundedCornerShape(14.dp), shadowElevation = 2.dp) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun Campo(
    etiqueta: String,
    valor: String,
    teclado: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier.fillMaxWidth(),
    icono: ImageVector? = null,
    nota: String? = null,
    colorNota: Color = CafeSuave,
    onCambio: (String) -> Unit
) {
    TextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = icono?.let { { IconoCampo(it) } },
        supportingText = nota?.let { { Text(it, color = colorNota) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = teclado,
            capitalization = KeyboardCapitalization.Sentences
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = modifier
    )
}

@Composable
private fun IconoCampo(icono: ImageVector) {
    Box(
        Modifier
            .size(32.dp)
            .background(Color(0xFFEAF3DF), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = null, Modifier.size(18.dp), tint = Color(0xFF3F5224))
    }
}

@Composable
private fun Sugerencia(cliente: ClienteFrecuente, onUsar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 58.dp, end = 14.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AmarilloSuave)
            .clickable(onClick = onUsar)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            listOf(cliente.nombre, cliente.telefono).filter { it.isNotBlank() }.joinToString(" · "),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text("Usar", fontSize = 12.sp, color = CafeSuave, modifier = Modifier.padding(start = 8.dp))
    }
}

// Caja disponible = en mano menos compras de pedidos que ya tiene asignados
@Composable
private fun OpcionRepartidor(
    nombre: String,
    caja: ResumenCaja,
    compraEstimada: Long,
    elegido: Boolean,
    onClick: () -> Unit
) {
    val disponible = caja.disponible.coerceAtLeast(0)
    val (texto, alerta) = when {
        !caja.conCaja -> "sin caja" to (compraEstimada > 0)
        disponible < compraEstimada -> "${disponible.corto()} · no alcanza" to true
        else -> "${disponible.corto()} en caja" to false
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .size(18.dp)
                .border(if (elegido) 5.dp else 2.dp, if (elegido) Rojo else Borde, CircleShape)
        )
        Text(nombre, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(texto, fontSize = 12.sp, color = if (alerta) Rojo else CafeSuave)
    }
}

private fun Long.corto(): String = comoPesos().removeSuffix(".00")

// Minúsculas y sin acentos para comparar nombres
private fun String.normalizado(): String =
    Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
