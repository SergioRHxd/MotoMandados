package com.example.motomandados.ui.admin

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.motomandados.data.model.FormaPago
import com.example.motomandados.data.model.Pedido
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Genera el corte del día en PDF tamaño carta (PdfDocument, sin librerías)
private val local: Locale = Locale.forLanguageTag("es-MX")

private const val ANCHO = 612
private const val ALTO = 792
private const val MARGEN = 40f
private const val PIE = 52f

private const val CAFE = 0xFF2B1D12.toInt()
private const val SUAVE = 0xFF6B5A47.toInt()
private const val ROJO = 0xFF980404.toInt()
private const val AMARILLO = 0xFFFBE580.toInt()
private const val VERDE = 0xFF93BD57.toInt()
private const val CREMA = 0xFFFFFDE1.toInt()
private const val BORDE = 0xFFEBE0A8.toInt()
private const val GRIS = 0xFFE9E5D8.toInt()
private const val ZEBRA = 0xFFFAF8EC.toInt()
private const val FONDO_VERDE = 0xFFEAF3DF.toInt()
private const val FONDO_NEUTRO = 0xFFF7F5E6.toInt()

private fun dinero(centavos: Long): String {
    val texto = String.format(Locale.US, "$%,.2f", kotlin.math.abs(centavos) / 100.0)
    return if (centavos < 0) "- $texto" else texto
}

private class Columna(val titulo: String, val peso: Float, val derecha: Boolean = false)

// Dibuja las páginas en orden; total = 0 en la pasada que solo cuenta páginas
private class Hoja(
    private val doc: PdfDocument,
    private val dia: Long,
    private val cerradoEn: Long,
    private val generado: Long,
    private val total: Int
) {
    var paginas = 0
        private set
    private lateinit var pagina: PdfDocument.Page
    private lateinit var c: Canvas
    var y = 0f
    private val ancho = ANCHO - 2 * MARGEN

    private fun pintura(
        tam: Float,
        color: Int = CAFE,
        negrita: Boolean = false,
        alinea: Paint.Align = Paint.Align.LEFT
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = tam
        this.color = color
        typeface = if (negrita) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        textAlign = alinea
    }

    private fun relleno(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    fun nuevaPagina() {
        if (paginas > 0) cerrarPagina()
        paginas++
        pagina = doc.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, paginas).create())
        c = pagina.canvas
        encabezado()
    }

    fun terminar() {
        if (paginas > 0) cerrarPagina()
    }

    private fun cerrarPagina() {
        // Pie de página
        val base = ALTO - 30f
        c.drawRect(MARGEN, base - 14f, ANCHO - MARGEN, base - 13.5f, relleno(GRIS))
        c.drawText("Moto Mandados · Amatitán, Jalisco", MARGEN, base, pintura(8f, SUAVE))
        val generadoTxt = SimpleDateFormat("d MMM yyyy, h:mm a", local).format(Date(generado))
            .replace(".", "").let { it.replace(" a m", " a. m.").replace(" p m", " p. m.") }
        val cuenta = if (total > 0) " · Página $paginas de $total" else ""
        c.drawText(
            "Generado el $generadoTxt$cuenta",
            ANCHO - MARGEN,
            base,
            pintura(8f, SUAVE, alinea = Paint.Align.RIGHT)
        )
        doc.finishPage(pagina)
    }

    // Franja crema con el logo, el nombre y la fecha del corte
    private fun encabezado() {
        c.drawRect(0f, 0f, ANCHO.toFloat(), 90f, relleno(CREMA))
        c.drawRect(0f, 90f, ANCHO.toFloat(), 93f, relleno(AMARILLO))
        logo(MARGEN, 24f, 44f)
        c.drawText("MOTO MANDADOS", MARGEN + 56f, 46f, pintura(18f, ROJO, true))
        c.drawText("Corte del día", MARGEN + 56f, 62f, pintura(10.5f, SUAVE))
        val fecha = SimpleDateFormat("EEEE d 'de' MMMM 'de' yyyy", local).format(Date(dia))
            .replaceFirstChar { it.uppercase() }
        c.drawText(fecha, ANCHO - MARGEN, 44f, pintura(13.5f, CAFE, true, Paint.Align.RIGHT))
        if (cerradoEn > 0) {
            val hora = SimpleDateFormat("h:mm a", local).format(Date(cerradoEn))
            c.drawText(
                "Cerrado a las $hora",
                ANCHO - MARGEN,
                60f,
                pintura(9.5f, SUAVE, alinea = Paint.Align.RIGHT)
            )
        }
        y = 118f
    }

    // Cuadro rojo con la moto en trazo amarillo
    private fun logo(x: Float, arriba: Float, lado: Float) {
        c.drawRoundRect(RectF(x, arriba, x + lado, arriba + lado), 10f, 10f, relleno(ROJO))
        val k = lado * 0.62f / 24f
        val ox = x + (lado - 24f * k) / 2f
        val oy = arriba + (lado - 24f * k) / 2f
        val trazo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AMARILLO
            style = Paint.Style.STROKE
            strokeWidth = 1.8f * k
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        fun px(v: Float) = ox + v * k
        fun py(v: Float) = oy + v * k
        c.drawCircle(px(5.5f), py(17f), 3f * k, trazo)
        c.drawCircle(px(18.5f), py(17f), 3f * k, trazo)
        val ruta = Path().apply {
            moveTo(px(5.5f), py(17f)); lineTo(px(9f), py(11f)); lineTo(px(14f), py(11f))
            lineTo(px(18.5f), py(17f))
            moveTo(px(9f), py(11f)); lineTo(px(6f), py(11f))
            moveTo(px(14f), py(11f)); lineTo(px(16f), py(6f)); lineTo(px(19f), py(6f))
            moveTo(px(9f), py(17f)); lineTo(px(14f), py(17f))
        }
        c.drawPath(ruta, trazo)
    }

    private fun asegurar(alto: Float) {
        if (y + alto > ALTO - PIE) nuevaPagina()
    }

    fun titulo(texto: String) {
        asegurar(40f)
        c.drawText(
            texto.uppercase(),
            MARGEN,
            y + 9f,
            pintura(9.5f, ROJO, true).apply { letterSpacing = 0.08f }
        )
        y += 18f
    }

    fun espacio(alto: Float) {
        y += alto
    }

    // Tres cifras principales
    fun resumen(datos: List<Triple<String, String, String>>) {
        val hueco = 10f
        val w = (ancho - 2 * hueco) / 3f
        datos.forEachIndexed { i, (etiqueta, valor, nota) ->
            val x = MARGEN + i * (w + hueco)
            c.drawRoundRect(
                RectF(x, y, x + w, y + 62f), 10f, 10f,
                relleno(if (i == 0) FONDO_VERDE else FONDO_NEUTRO)
            )
            c.drawText(etiqueta, x + 12f, y + 17f, pintura(8.5f, SUAVE))
            c.drawText(valor, x + 12f, y + 38f, pintura(17f, CAFE, true))
            c.drawText(nota, x + 12f, y + 53f, pintura(8f, SUAVE))
        }
        y += 62f + 16f
    }

    // Total cobrado con barra efectivo / transferencia
    fun cobrado(total: Long, efectivo: Long, transferencia: Long, porCobrar: Long) {
        asegurar(70f)
        c.drawText(dinero(total), MARGEN, y + 16f, pintura(18f, CAFE, true))
        y += 26f
        val barra = RectF(MARGEN, y, MARGEN + ancho, y + 11f)
        c.drawRoundRect(barra, 5.5f, 5.5f, relleno(AMARILLO))
        if (total > 0 && efectivo > 0) {
            c.save()
            c.clipRect(MARGEN, y, MARGEN + ancho * efectivo / total, y + 11f)
            c.drawRoundRect(barra, 5.5f, 5.5f, relleno(VERDE))
            c.restore()
        }
        y += 24f
        val pe = if (total > 0) efectivo * 100 / total else 0
        val pt = if (total > 0) 100 - pe else 0
        val texto = pintura(8.5f, CAFE)
        c.drawRect(MARGEN, y - 7f, MARGEN + 7f, y, relleno(VERDE))
        c.drawText("Efectivo ${dinero(efectivo)} · $pe%", MARGEN + 12f, y, texto)
        val x2 = MARGEN + 190f
        c.drawRect(x2, y - 7f, x2 + 7f, y, relleno(AMARILLO))
        c.drawText("Transferencia ${dinero(transferencia)} · $pt%", x2 + 12f, y, texto)
        c.drawText(
            "Por cobrar ${dinero(porCobrar)}",
            MARGEN + ancho,
            y,
            pintura(8.5f, CAFE, alinea = Paint.Align.RIGHT)
        )
        y += 22f
    }

    // Tabla con encabezado amarillo, filas alternadas y fila de total opcional.
    // Una columna puede mostrarse como etiqueta de pago con el índice dado.
    fun tabla(
        columnas: List<Columna>,
        filas: List<List<String>>,
        totales: List<String>? = null,
        etiquetaEn: Int = -1,
        etiquetas: List<FormaPago?> = emptyList()
    ) {
        val suma = columnas.sumOf { it.peso.toDouble() }.toFloat()
        val xs = FloatArray(columnas.size + 1)
        columnas.forEachIndexed { i, col -> xs[i + 1] = xs[i] + ancho * col.peso / suma }
        val alto = 19f

        fun celda(texto: String, i: Int, p: Paint, yBase: Float) {
            val col = columnas[i]
            val libre = xs[i + 1] - xs[i] - 12f
            var t = texto
            while (t.length > 1 && p.measureText(t) > libre) t = t.dropLast(1)
            if (t != texto) t = t.dropLast(1) + "…"
            if (col.derecha) {
                p.textAlign = Paint.Align.RIGHT
                c.drawText(t, MARGEN + xs[i + 1] - 6f, yBase, p)
            } else {
                p.textAlign = Paint.Align.LEFT
                c.drawText(t, MARGEN + xs[i] + 6f, yBase, p)
            }
        }

        fun cabecera() {
            c.drawRect(MARGEN, y, MARGEN + ancho, y + alto + 2f, relleno(AMARILLO))
            val p = pintura(8.5f, CAFE, true)
            columnas.forEachIndexed { i, col -> celda(col.titulo, i, p, y + 13.5f) }
            y += alto + 2f
        }

        asegurar(alto * 3 + 2f)
        cabecera()
        filas.forEachIndexed { n, fila ->
            if (y + alto > ALTO - PIE) {
                nuevaPagina()
                cabecera()
            }
            if (n % 2 == 1) c.drawRect(MARGEN, y, MARGEN + ancho, y + alto, relleno(ZEBRA))
            c.drawRect(MARGEN, y + alto - 0.5f, MARGEN + ancho, y + alto, relleno(BORDE))
            val p = pintura(9f, CAFE)
            fila.forEachIndexed { i, texto ->
                if (i == etiquetaEn) etiqueta(texto, etiquetas.getOrNull(n), xs[i], y)
                else celda(texto, i, p, y + 13f)
            }
            y += alto
        }
        if (totales != null) {
            if (y + alto > ALTO - PIE) nuevaPagina()
            val p = pintura(9f, CAFE, true)
            totales.forEachIndexed { i, texto -> if (texto.isNotEmpty()) celda(texto, i, p, y + 13.5f) }
            y += alto
        }
        y += 16f
    }

    private fun etiqueta(texto: String, forma: FormaPago?, x: Float, arriba: Float) {
        val fondo = if (forma == FormaPago.TRANSFERENCIA) 0xFFDDEBC8.toInt() else 0xFFFFF3B8.toInt()
        val color = if (forma == FormaPago.TRANSFERENCIA) 0xFF4F7A1F.toInt() else 0xFF6B5300.toInt()
        val p = pintura(8f, color)
        val w = p.measureText(texto) + 12f
        val izq = MARGEN + x + 6f
        c.drawRoundRect(RectF(izq, arriba + 4f, izq + w, arriba + 15f), 5.5f, 5.5f, relleno(fondo))
        c.drawText(texto, izq + 6f, arriba + 12f, p)
    }

    fun nota(texto: String) {
        val p = pintura(8.5f, SUAVE)
        var linea = ""
        for (palabra in texto.split(" ")) {
            val prueba = if (linea.isEmpty()) palabra else "$linea $palabra"
            if (p.measureText(prueba) > ancho) {
                asegurar(12f)
                c.drawText(linea, MARGEN, y + 9f, p)
                y += 12f
                linea = palabra
            } else linea = prueba
        }
        if (linea.isNotEmpty()) {
            asegurar(12f)
            c.drawText(linea, MARGEN, y + 9f, p)
            y += 12f
        }
    }
}

private fun dibujar(
    doc: PdfDocument,
    corte: CorteUi,
    cerradoEn: Long,
    generado: Long,
    total: Int
): Int {
    val h = Hoja(doc, corte.dia, cerradoEn, generado, total)
    h.nuevaPagina()

    val gastos = corte.cajas.flatMap { it.gastos }.sortedBy { it.en }
    h.resumen(
        listOf(
            Triple(
                "Ganancia (envíos)",
                dinero(corte.ganancia),
                "${corte.cobrados.size} envíos · ${corte.cancelados} cancelados"
            ),
            Triple(
                "Gastos",
                dinero(corte.gastos),
                if (gastos.size == 1) "1 concepto" else "${gastos.size} conceptos"
            ),
            Triple("Queda al negocio", dinero(corte.queda), "Ganancia menos gastos")
        )
    )

    h.titulo("Cobrado a clientes")
    h.cobrado(corte.total, corte.efectivo, corte.transferencia, corte.porCobrarDia)

    val porRepartidor = corte.cobrados.groupBy { it.repartidorNombre ?: "Sin repartidor" }
        .toSortedMap(String.CASE_INSENSITIVE_ORDER)
    if (porRepartidor.isNotEmpty()) {
        h.titulo("Por repartidor")
        h.tabla(
            listOf(
                Columna("Repartidor", 2.3f), Columna("Envíos", 1f, true),
                Columna("Ganancia", 1.5f, true), Columna("Efectivo", 1.7f, true),
                Columna("Transferencia", 1.7f, true), Columna("Cobrado", 1.6f, true)
            ),
            porRepartidor.map { (nombre, lista) ->
                val efectivo = lista.filter { it.formaPago == FormaPago.EFECTIVO }.sumOf { it.total }
                val cobrado = lista.sumOf { it.total }
                listOf(
                    nombre, "${lista.size}", dinero(lista.sumOf { it.costoEnvio }),
                    dinero(efectivo), dinero(cobrado - efectivo), dinero(cobrado)
                )
            },
            listOf(
                "Total", "${corte.cobrados.size}", dinero(corte.ganancia),
                dinero(corte.efectivo), dinero(corte.transferencia), dinero(corte.total)
            )
        )
    }

    if (gastos.isNotEmpty()) {
        h.titulo("Gastos del día")
        h.tabla(
            listOf(Columna("Concepto", 4f), Columna("Hora", 2f), Columna("Importe", 2f, true)),
            gastos.map { listOf(it.concepto.ifBlank { "Gasto" }, horaDe(it.en), dinero(it.importe)) },
            listOf("Total", "", dinero(corte.gastos))
        )
    }

    if (corte.cajas.isNotEmpty()) {
        h.titulo("Cajas del día")
        h.tabla(
            listOf(
                Columna("Repartidor", 3f), Columna("Esperado", 2f, true),
                Columna("Entregado", 2f, true), Columna("Diferencia", 2f, true)
            ),
            corte.cajas.sortedBy { it.repartidorNombre.lowercase() }.map {
                if (it.abierta) listOf(it.repartidorNombre, "-", "-", "Abierta")
                else listOf(
                    it.repartidorNombre, dinero(it.esperado), dinero(it.entregado),
                    dinero(it.entregado - it.esperado)
                )
            }
        )
    }

    if (corte.cobrados.isNotEmpty()) {
        h.nuevaPagina()
        val n = corte.cobrados.size
        h.titulo("Pedidos del día · $n ${if (n == 1) "entregado" else "entregados"}")
        val pedidos: List<Pedido> = corte.cobrados.sortedBy { it.cobradoEn }
        h.tabla(
            listOf(
                Columna("Hora", 1.5f), Columna("Cliente", 2.2f), Columna("Tipo", 1.7f),
                Columna("Repartidor", 2f), Columna("Envío", 1.2f, true),
                Columna("Total", 1.3f, true), Columna("Pago", 1.7f)
            ),
            pedidos.map {
                listOf(
                    horaDe(it.cobradoEn), it.cliente, it.tipo.etiqueta,
                    it.repartidorNombre ?: "Sin repartidor", dinero(it.costoEnvio),
                    dinero(it.total), it.formaPago.etiqueta
                )
            },
            listOf("Total", "", "", "", dinero(corte.ganancia), dinero(corte.total), ""),
            etiquetaEn = 6,
            etiquetas = pedidos.map { it.formaPago }
        )
        h.nota(
            "El total incluye compra y envío. La ganancia del negocio son solo los envíos. " +
                "Los pedidos entregados sin cobrar no aparecen hasta que se cobren."
        )
    }
    h.terminar()
    return h.paginas
}

private fun horaDe(ms: Long): String = SimpleDateFormat("h:mm a", local).format(Date(ms))

// Crea el PDF en la caché y devuelve el archivo
fun generarCortePdf(context: Context, corte: CorteUi, cerradoEn: Long): File {
    val generado = System.currentTimeMillis()
    // Primera pasada: cuenta las páginas para el "Página n de N"
    val prueba = PdfDocument()
    val total = try {
        dibujar(prueba, corte, cerradoEn, generado, 0)
    } finally {
        prueba.close()
    }
    val carpeta = File(context.cacheDir, "pdf").apply { mkdirs() }
    carpeta.listFiles()?.forEach { it.delete() }
    val archivo = File(carpeta, "Corte-${claveDia(corte.dia)}.pdf")
    val doc = PdfDocument()
    try {
        dibujar(doc, corte, cerradoEn, generado, total)
        archivo.outputStream().use { doc.writeTo(it) }
    } finally {
        doc.close()
    }
    return archivo
}

// Abre el selector del sistema (WhatsApp, correo, Drive...) con el PDF adjunto
fun Context.compartirPdf(archivo: File, mensaje: String) {
    val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", archivo)
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, mensaje)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        startActivity(Intent.createChooser(envio, null))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "No hay una app para compartir", Toast.LENGTH_SHORT).show()
    }
}
