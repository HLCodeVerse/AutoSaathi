package com.example.domain

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    fun exportCsv(
        context: Context,
        fileName: String,
        headers: List<String>,
        rows: List<List<String>>
    ): Uri? = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "$safeName.csv")
        val sb = StringBuilder()
        sb.appendLine(headers.joinToString(",") { escapeCsv(it) })
        rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { escapeCsv(it) })
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    fun exportPdf(
        context: Context,
        fileName: String,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>
    ): Uri? = runCatching {
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val pdf = PdfDocument()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141414")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#52525B")
            textSize = 11f
        }
        val headerBg = Paint().apply { color = Color.parseColor("#FFC107") }
        val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141414")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18181B")
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E4E4E7")
            strokeWidth = 0.7f
        }

        val leftMargin = 32f
        val rightMargin = pageWidth - 32f
        val tableWidth = rightMargin - leftMargin
        val colCount = headers.size.coerceAtLeast(1)
        val colWidth = tableWidth / colCount

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 44f

        fun drawHeader() {
            canvas.drawText(title, leftMargin, y, titlePaint)
            y += 16f
            canvas.drawText(subtitle, leftMargin, y, subPaint)
            y += 18f
            canvas.drawRect(leftMargin, y, rightMargin, y + 22f, headerBg)
            headers.forEachIndexed { idx, h ->
                canvas.drawText(h.take(18), leftMargin + idx * colWidth + 4f, y + 15f, headerText)
            }
            y += 34f
        }

        drawHeader()

        rows.forEach { row ->
            if (y > pageHeight - 48f) {
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 44f
                drawHeader()
            }
            row.forEachIndexed { idx, cell ->
                canvas.drawText(cell.take(20), leftMargin + idx * colWidth + 4f, y, rowText)
            }
            canvas.drawLine(leftMargin, y + 6f, rightMargin, y + 6f, linePaint)
            y += 20f
        }

        pdf.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "$safeName.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            "\"$escaped\""
        } else {
            escaped
        }
    }
}
