package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ReceiptRenderer {

    fun renderReceiptPngUri(
        context: Context,
        receiptNo: String,
        driverName: String,
        vehicleNo: String,
        studentName: String,
        schoolName: String,
        monthLabel: String,
        amountPaise: Long,
        mode: String,
        paidOn: String,
        upiId: String,
        note: String = ""
    ): Uri? = runCatching {
        val width = 840
        val height = 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background
        canvas.drawColor(Color.parseColor("#FAFAF7"))

        // Auto Yellow Header Band
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFC107") }
        canvas.drawRoundRect(RectF(36f, 36f, width - 36f, 220f), 28f, 28f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141414")
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B2B2B")
            textSize = 26f
        }
        canvas.drawText("AutoSaathi", 76f, 118f, titlePaint)
        canvas.drawText("FEE PAYMENT RECEIPT", 76f, 162f, subtitlePaint)

        // Receipt No Pill
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#141414") }
        canvas.drawRoundRect(RectF(width - 330f, 80f, width - 68f, 152f), 20f, 20f, pillPaint)
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFC107")
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(receiptNo, width - 199f, 125f, pillText)

        // White Card Body
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5E5E0")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val cardRect = RectF(36f, 250f, width - 36f, 950f)
        canvas.drawRoundRect(cardRect, 28f, 28f, cardPaint)
        canvas.drawRoundRect(cardRect, 28f, 28f, strokePaint)

        // Amount Highlight Box
        val greenBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6F5ED") }
        canvas.drawRoundRect(RectF(76f, 290f, width - 76f, 430f), 22f, 22f, greenBg)
        val greenLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D8A4E")
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val greenAmount = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D8A4E")
            textSize = 64f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("AMOUNT PAID", width / 2f, 338f, greenLabel)
        canvas.drawText(MoneyAndDates.formatPaise(amountPaise), width / 2f, 405f, greenAmount)

        // Details Rows
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 26f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141414")
            textSize = 28f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val divPaint = Paint().apply {
            color = Color.parseColor("#EFEFEA")
            strokeWidth = 2f
        }

        val rows = listOfNotNull(
            "Student" to studentName,
            if (schoolName.isNotBlank()) "School" to schoolName else null,
            "Billing Month" to monthLabel,
            "Payment Date" to MoneyAndDates.formatDateLabel(paidOn),
            "Payment Mode" to mode.uppercase(),
            "Driver" to driverName.ifBlank { "AutoSaathi Driver" },
            if (vehicleNo.isNotBlank()) "Auto No." to vehicleNo else null,
            if (upiId.isNotBlank()) "UPI ID" to upiId else null,
            if (note.isNotBlank()) "Note" to note.take(28) else null
        )

        var y = 498f
        rows.forEachIndexed { idx, (label, value) ->
            canvas.drawText(label, 80f, y, labelPaint)
            canvas.drawText(value.take(30), width - 80f, y, valuePaint)
            if (idx < rows.lastIndex) {
                canvas.drawLine(80f, y + 20f, width - 80f, y + 20f, divPaint)
            }
            y += 56f
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Thank you for trusting AutoSaathi!", width / 2f, 1004f, footerPaint)
        canvas.drawText("Digital receipt generated offline on device", width / 2f, 1036f, footerPaint)

        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "receipt_${receiptNo.replace(Regex("[^A-Za-z0-9_-]"), "_")}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}
