package com.efren.fincacafe.ui

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.efren.fincacafe.data.PagoConNombre
import com.efren.fincacafe.data.RegistroKg
import com.efren.fincacafe.data.RegistroValor
import com.efren.fincacafe.ui.components.pesos
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Genera la liquidación como texto (WhatsApp) o PDF y abre el menú de compartir. */
object Exportar {
    private val F = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private fun d(e: Long) = LocalDate.ofEpochDay(e).format(F)
    private fun kg(v: Double) = "%.1f".format(v)

    private fun lineas(p: PagoConNombre, kgs: List<RegistroKg>, vals: List<RegistroValor>): List<Pair<String, String>> {
        val l = mutableListOf<Pair<String, String>>()
        kgs.sortedBy { it.fechaEpochDay }.forEach {
            l += "${d(it.fechaEpochDay)}  ${it.lote ?: "sin lote"}  ${kg(it.kilos)} kg × ${pesos(it.precioKg)}" to
                pesos(it.kilos * it.precioKg)
        }
        vals.sortedBy { it.fechaEpochDay }.forEach {
            val neg = it.esMovimiento && it.concepto != "BONO"
            val nombre = if (it.esMovimiento) it.concepto.lowercase().replaceFirstChar { c -> c.uppercase() } else it.concepto
            l += "${d(it.fechaEpochDay)}  $nombre" to (if (neg) "−" else "") + pesos(it.valor)
        }
        return l
    }

    fun texto(p: PagoConNombre, kgs: List<RegistroKg>, vals: List<RegistroValor>): String = buildString {
        val g = p.pago
        appendLine("*Liquidación – ${p.nombre}*")
        appendLine("Periodo: ${d(g.desdeEpochDay)} a ${d(g.hastaEpochDay)}")
        appendLine("Pagado: ${d(g.fechaPagoEpochDay)}")
        appendLine()
        lineas(p, kgs, vals).forEach { (a, b) -> appendLine("• $a = $b") }
        appendLine()
        appendLine("Café: ${kg(g.kilos)} kg = ${pesos(g.valorKilos)}")
        if (g.valorJornales > 0) appendLine("Jornales: ${pesos(g.valorJornales)}")
        if (g.bonos > 0) appendLine("Bonos: ${pesos(g.bonos)}")
        if (g.descuentos > 0) appendLine("Anticipos/descuentos: −${pesos(g.descuentos)}")
        appendLine("*TOTAL: ${pesos(g.total)}*")
    }

    fun compartirTexto(ctx: Context, texto: String) {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
        ctx.startActivity(Intent.createChooser(i, "Enviar liquidación"))
    }

    fun compartirPdf(ctx: Context, p: PagoConNombre, kgs: List<RegistroKg>, vals: List<RegistroValor>) {
        val doc = PdfDocument()
        val W = 595; val H = 842; val M = 40f
        val normal = Paint().apply { textSize = 11f }
        val bold = Paint().apply { textSize = 11f; typeface = Typeface.DEFAULT_BOLD }
        val titulo = Paint().apply { textSize = 18f; typeface = Typeface.DEFAULT_BOLD }
        val der = { paint: Paint -> Paint(paint).apply { textAlign = Paint.Align.RIGHT } }
        var num = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, num).create())
        var y = M + 10
        fun salto(alto: Float) {
            if (y + alto > H - M) { doc.finishPage(page); page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, ++num).create()); y = M + 10 }
        }
        fun fila(a: String, b: String, paint: Paint = normal) {
            salto(16f); page.canvas.drawText(a, M, y, paint); page.canvas.drawText(b, W - M, y, der(paint)); y += 16f
        }
        val g = p.pago
        page.canvas.drawText("Liquidación de pago", M, y, titulo); y += 26
        fila("Trabajador: ${p.nombre}", "")
        fila("Periodo: ${d(g.desdeEpochDay)} a ${d(g.hastaEpochDay)}", "Pagado: ${d(g.fechaPagoEpochDay)}")
        y += 8; fila("Detalle", "Valor", bold)
        lineas(p, kgs, vals).forEach { (a, b) -> fila(a, b) }
        y += 8
        fila("Café (${kg(g.kilos)} kg)", pesos(g.valorKilos))
        fila("Jornales / labores", pesos(g.valorJornales))
        fila("Bonos", pesos(g.bonos))
        fila("Anticipos y descuentos", "−" + pesos(g.descuentos))
        y += 4; fila("TOTAL PAGADO", pesos(g.total), Paint(bold).apply { textSize = 14f })
        y += 50; salto(40f)
        page.canvas.drawLine(M, y, M + 200, y, normal); page.canvas.drawText("Firma ${p.nombre}", M, y + 14, normal)
        doc.finishPage(page)

        val dir = File(ctx.cacheDir, "liquidaciones").apply { mkdirs() }
        val f = File(dir, "liquidacion_${p.nombre.replace(Regex("[^A-Za-z0-9]"), "_")}_${g.id}.pdf")
        f.outputStream().use { doc.writeTo(it) }; doc.close()
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
        val i = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(i, "Compartir PDF"))
    }
}
