package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a sharp, scannable branded PNG payment QR card suitable for sharing directly on WhatsApp.
 */
object QrCardRenderer {
    fun renderPaymentCardPng(
        context: Context,
        driverName: String,
        studentName: String,
        billingCycleLabel: String,
        upiId: String,
        amountPaise: Long,
        accentColorInt: Int = Color.parseColor("#FFB800"),
        onAccentColorInt: Int = Color.parseColor("#17191F")
    ): File? = runCatching {
        val cleanUpi = upiId.trim()
        if (cleanUpi.isEmpty()) return null

        val note = "AutoSaathi fee - $studentName ($billingCycleLabel)"
        val upiUri = UpiQrGenerator.buildUpiUri(
            upiId = cleanUpi,
            payeeName = driverName.ifBlank { "AutoSaathi" },
            amountPaise = amountPaise.coerceAtLeast(0L),
            note = note
        )
        val qrBitmap = UpiQrGenerator.generateQrBitmap(upiUri, sizePx = 560) ?: return null

        val width = 820
        val height = 1080
        val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAF8F3") }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer card
        val cardRect = RectF(32f, 32f, width - 32f, height - 32f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            setShadowLayer(18f, 0f, 6f, Color.argb(30, 23, 25, 31))
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)

        // Accent header band
        val headerRect = RectF(32f, 32f, width - 32f, 204f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColorInt }
        canvas.drawRoundRect(headerRect, 40f, 40f, headerPaint)
        canvas.drawRect(32f, 150f, width - 32f, 204f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onAccentColorInt
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onAccentColorInt
            alpha = 215
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("AutoSaathi • Fee Payment QR", width / 2f, 112f, titlePaint)
        canvas.drawText(driverName.ifBlank { "School Auto Service" }, width / 2f, 160f, subtitlePaint)

        // Student & cycle block
        val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#17191F")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5A6070")
            textSize = 25f
            textAlign = Paint.Align.CENTER
        }
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E8A4F")
            textSize = 64f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText(studentName, width / 2f, 266f, bodyBold)
        if (billingCycleLabel.isNotBlank()) {
            canvas.drawText("Cycle: $billingCycleLabel", width / 2f, 308f, bodyMuted)
        }
        if (amountPaise > 0L) {
            canvas.drawText(MoneyAndDates.formatPaise(amountPaise), width / 2f, 384f, amountPaint)
        }

        // QR Frame
        val qrSize = 460f
        val qrLeft = (width - qrSize) / 2f
        val qrTop = 418f
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F6F8")
            style = Paint.Style.FILL
        }
        val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0E3EB")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val qrFrame = RectF(qrLeft - 24f, qrTop - 20f, qrLeft + qrSize + 24f, qrTop + qrSize + 20f)
        canvas.drawRoundRect(qrFrame, 28f, 28f, framePaint)
        canvas.drawRoundRect(qrFrame, 28f, 28f, frameStroke)

        val qrDest = RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize)
        canvas.drawBitmap(qrBitmap, null, qrDest, null)

        // UPI ID pill
        val pillRect = RectF(110f, 922f, width - 110f, 982f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EEF4FF") }
        canvas.drawRoundRect(pillRect, 30f, 30f, pillPaint)
        val upiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8")
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("UPI: $cleanUpi", width / 2f, 962f, upiPaint)

        // Footer hint
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Scan with PhonePe • GPay • Paytm • BHIM", width / 2f, 1022f, footerPaint)

        val dir = File(context.cacheDir, "qr_cards").apply { mkdirs() }
        // Clean older QR card PNGs to prevent cache buildup
        dir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(5)
            ?.forEach { old -> runCatching { old.delete() } }
        val safeName = studentName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "student" }
        val file = File(dir, "pay_qr_${safeName}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            outBitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            out.flush()
        }
        outBitmap.recycle()
        qrBitmap.recycle()
        file
    }.getOrNull()
}
