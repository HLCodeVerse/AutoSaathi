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
        rows: List<List<String>>,
        customBrandName: String = "",
        driverName: String = "",
        vehicleNo: String = ""
    ): Uri? = runCatching {
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val pdf = PdfDocument()

        val cleanBrand = customBrandName.trim()
        val hasCustomBrand = cleanBrand.isNotEmpty() && !cleanBrand.equals("AutoSaathi", ignoreCase = true)
        val displayBrand = if (hasCustomBrand) cleanBrand else "AutoSaathi"
        val cleanDriver = driverName.trim().ifBlank { "AutoSaathi Driver" }
        val generatedOn = MoneyAndDates.formatDateLabel(MoneyAndDates.todayIso())

        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827") }
        val accentStripe = Paint().apply { color = Color.parseColor("#FFB800") }
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (displayBrand.length > 26) 14f else 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val appPillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFB800") }
        val appPillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bannerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 9.5f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
        }
        val headerBg = Paint().apply { color = Color.parseColor("#1E293B") }
        val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val zebraPaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val rowText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.6f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }

        val leftMargin = 28f
        val rightMargin = pageWidth - 28f
        val tableWidth = rightMargin - leftMargin
        val colCount = headers.size.coerceAtLeast(1)
        val colWidth = tableWidth / colCount

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 0f

        fun drawFooter() {
            canvas.drawLine(leftMargin, pageHeight - 36f, rightMargin, pageHeight - 36f, linePaint)
            canvas.drawText(
                "$displayBrand • Driver: $cleanDriver • Powered by AutoSaathi",
                leftMargin,
                pageHeight - 22f,
                footerPaint
            )
            footerPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Page $pageNum", rightMargin, pageHeight - 22f, footerPaint)
            footerPaint.textAlign = Paint.Align.LEFT
        }

        fun drawHeader() {
            // Branded dark top banner
            canvas.drawRoundRect(
                android.graphics.RectF(leftMargin, 24f, rightMargin, 82f),
                10f, 10f, bannerPaint
            )
            canvas.drawRect(leftMargin, 78f, rightMargin, 82f, accentStripe)
            canvas.drawText(displayBrand.take(36), leftMargin + 14f, 49f, brandPaint)
            val driverLine = buildString {
                append("Driver: ")
                append(cleanDriver)
                if (vehicleNo.isNotBlank()) append("  •  Auto: $vehicleNo")
                append("  •  Generated: $generatedOn")
            }
            canvas.drawText(driverLine.take(78), leftMargin + 14f, 67f, bannerSubPaint)

            // Explicit AutoSaathi pill on right
            canvas.drawRoundRect(
                android.graphics.RectF(rightMargin - 96f, 34f, rightMargin - 12f, 54f),
                8f, 8f, appPillBg
            )
            canvas.drawText("AUTOSAATHI", rightMargin - 54f, 47f, appPillText)

            y = 104f
            canvas.drawText(title, leftMargin, y, titlePaint)
            y += 14f
            canvas.drawText(subtitle, leftMargin, y, subPaint)
            y += 16f
            canvas.drawRoundRect(
                android.graphics.RectF(leftMargin, y, rightMargin, y + 22f),
                4f, 4f, headerBg
            )
            headers.forEachIndexed { idx, h ->
                canvas.drawText(h.take(18), leftMargin + idx * colWidth + 5f, y + 14.5f, headerText)
            }
            y += 28f
        }

        drawHeader()

        rows.forEachIndexed { rowIdx, row ->
            if (y > pageHeight - 54f) {
                drawFooter()
                pdf.finishPage(page)
                pageNum++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                drawHeader()
            }
            if (rowIdx % 2 == 1) {
                canvas.drawRect(leftMargin, y - 8f, rightMargin, y + 11f, zebraPaint)
            }
            row.forEachIndexed { idx, cell ->
                canvas.drawText(cell.take(22), leftMargin + idx * colWidth + 5f, y + 4f, rowText)
            }
            canvas.drawLine(leftMargin, y + 11f, rightMargin, y + 11f, linePaint)
            y += 20f
        }

        drawFooter()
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
