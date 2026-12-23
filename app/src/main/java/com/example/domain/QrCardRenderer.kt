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
        onAccentColorInt: Int = Color.parseColor("#111827"),
        customBrandName: String = ""
    ): File? = runCatching {
        val cleanUpi = upiId.trim()
        if (cleanUpi.isEmpty()) return null

        val cleanBrand = customBrandName.trim()
        val hasCustomBrand = cleanBrand.isNotEmpty() && !cleanBrand.equals("AutoSaathi", ignoreCase = true)
        val displayTitle = if (hasCustomBrand) cleanBrand else "AutoSaathi"
        val cleanDriver = driverName.trim().ifBlank { "School Auto Service" }

        val note = "$displayTitle fee - $studentName ($billingCycleLabel)"
        val upiUri = UpiQrGenerator.buildUpiUri(
            upiId = cleanUpi,
            payeeName = cleanBrand.ifBlank { cleanDriver },
            amountPaise = amountPaise.coerceAtLeast(0L),
            note = note
        )
        val qrBitmap = UpiQrGenerator.generateQrBitmap(upiUri, sizePx = 560) ?: return null

        val width = 840
        val height = 1140
        val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5F6FA") }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer elevated card
        val cardRect = RectF(32f, 32f, width - 32f, height - 32f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            setShadowLayer(18f, 0f, 6f, Color.argb(26, 17, 24, 39))
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)

        // Modern header band with bottom accent bar
        val headerRect = RectF(32f, 32f, width - 32f, 232f)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827") }
        canvas.drawRoundRect(headerRect, 40f, 40f, headerPaint)
        canvas.drawRect(32f, 180f, width - 32f, 232f, headerPaint)
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColorInt }
        canvas.drawRect(32f, 222f, width - 32f, 232f, stripePaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColorInt }
        canvas.drawRoundRect(RectF(width / 2f - 130f, 58f, width / 2f + 130f, 94f), 18f, 18f, badgePaint)
        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = onAccentColorInt
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("AUTOSAATHI PAY", width / 2f, 84f, badgeText)

        val titleSize = if (displayTitle.length > 22) 34f else 42f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = titleSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(displayTitle.take(28), width / 2f, 148f, titlePaint)
        canvas.drawText("Driver: $cleanDriver", width / 2f, 192f, subtitlePaint)

        // Student & cycle block
        val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#047857")
            textSize = 64f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText(studentName.take(28), width / 2f, 294f, bodyBold)
        if (billingCycleLabel.isNotBlank()) {
            canvas.drawText("Cycle: $billingCycleLabel", width / 2f, 334f, bodyMuted)
        }
        if (amountPaise > 0L) {
            canvas.drawText(MoneyAndDates.formatPaise(amountPaise), width / 2f, 408f, amountPaint)
        }

        // QR Frame
        val qrSize = 460f
        val qrLeft = (width - qrSize) / 2f
        val qrTop = 442f
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }
        val frameStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val qrFrame = RectF(qrLeft - 24f, qrTop - 20f, qrLeft + qrSize + 24f, qrTop + qrSize + 20f)
        canvas.drawRoundRect(qrFrame, 30f, 30f, framePaint)
        canvas.drawRoundRect(qrFrame, 30f, 30f, frameStroke)

        val qrDest = RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize)
        canvas.drawBitmap(qrBitmap, null, qrDest, null)

        // UPI ID pill
        val pillRect = RectF(100f, 948f, width - 100f, 1008f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFF6FF") }
        canvas.drawRoundRect(pillRect, 30f, 30f, pillPaint)
        val upiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("UPI: $cleanUpi", width / 2f, 987f, upiPaint)

        // Footer hint + AutoSaathi mark
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 21f
            textAlign = Paint.Align.CENTER
        }
        val footerSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 19f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Scan with PhonePe • GPay • Paytm • BHIM", width / 2f, 1048f, footerPaint)
        canvas.drawText("Powered by AutoSaathi • $cleanDriver", width / 2f, 1080f, footerSub)

        val dir = File(context.cacheDir, "qr_cards").apply { mkdirs() }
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
