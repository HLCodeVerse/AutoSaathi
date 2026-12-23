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
        note: String = "",
        customBrandName: String = ""
    ): Uri? = runCatching {
        val width = 880
        val height = 1180
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cleanBrand = customBrandName.trim()
        val hasCustomBrand = cleanBrand.isNotEmpty() && !cleanBrand.equals("AutoSaathi", ignoreCase = true)
        val headerTitle = if (hasCustomBrand) cleanBrand else "AutoSaathi"
        val cleanDriver = driverName.trim().ifBlank { "AutoSaathi Driver" }

        // Crisp warm off-white canvas
        canvas.drawColor(Color.parseColor("#F6F7FB"))

        // Modern dark navy hero header band with subtle amber accent bar
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827") }
        canvas.drawRoundRect(RectF(32f, 32f, width - 32f, 250f), 32f, 32f, headerPaint)
        val accentBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFB800") }
        canvas.drawRoundRect(RectF(32f, 232f, width - 32f, 250f), 10f, 10f, accentBar)

        // Small "AutoSaathi" brand pill top-left when custom name is set
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#243044") }
        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFB800")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawRoundRect(RectF(64f, 62f, 272f, 100f), 18f, 18f, badgeBg)
        canvas.drawText("AUTOSAATHI", 90f, 88f, badgeText)

        // Receipt No Pill top-right
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFB800") }
        canvas.drawRoundRect(RectF(width - 332f, 58f, width - 64f, 106f), 20f, 20f, pillPaint)
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(receiptNo.take(18), width - 198f, 90f, pillText)

        // Primary Brand Title (Custom Name or AutoSaathi)
        val titleSize = if (headerTitle.length > 22) 34f else 44f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = titleSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 24f
        }
        canvas.drawText(headerTitle.take(28), 64f, 162f, titlePaint)
        val driverSub = if (vehicleNo.isNotBlank()) "Driver: $cleanDriver • $vehicleNo" else "Driver: $cleanDriver"
        canvas.drawText("FEE PAYMENT RECEIPT  •  ${driverSub.take(36)}", 64f, 206f, subtitlePaint)

        // Elevated White Card Body
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            setShadowLayer(16f, 0f, 6f, Color.argb(20, 17, 24, 39))
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5E7EB")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val cardRect = RectF(32f, 278f, width - 32f, 1020f)
        canvas.drawRoundRect(cardRect, 30f, 30f, cardPaint)
        canvas.drawRoundRect(cardRect, 30f, 30f, strokePaint)

        // Amount Highlight Box
        val greenBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#ECFDF5") }
        val greenStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A7F3D0")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val amtRect = RectF(72f, 318f, width - 72f, 468f)
        canvas.drawRoundRect(amtRect, 24f, 24f, greenBg)
        canvas.drawRoundRect(amtRect, 24f, 24f, greenStroke)

        val greenLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#047857")
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val greenAmount = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#065F46")
            textSize = 68f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("✓  AMOUNT PAID", width / 2f, 368f, greenLabel)
        canvas.drawText(MoneyAndDates.formatPaise(amountPaise), width / 2f, 438f, greenAmount)

        // Details Rows
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 25f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 27f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val divPaint = Paint().apply {
            color = Color.parseColor("#F1F5F9")
            strokeWidth = 2f
        }

        val rows = listOfNotNull(
            "Student" to studentName,
            if (schoolName.isNotBlank()) "School" to schoolName else null,
            "Billing Cycle" to monthLabel,
            "Payment Date" to MoneyAndDates.formatDateLabel(paidOn),
            "Payment Mode" to mode.uppercase(),
            if (hasCustomBrand) "Service Name" to cleanBrand else null,
            "Driver" to cleanDriver,
            if (vehicleNo.isNotBlank()) "Auto No." to vehicleNo else null,
            if (upiId.isNotBlank()) "UPI ID" to upiId else null,
            if (note.isNotBlank()) "Note" to note.take(26) else null
        )

        var y = 532f
        rows.forEachIndexed { idx, (label, value) ->
            canvas.drawText(label, 76f, y, labelPaint)
            canvas.drawText(value.take(30), width - 76f, y, valuePaint)
            if (idx < rows.lastIndex) {
                canvas.drawLine(76f, y + 18f, width - 76f, y + 18f, divPaint)
            }
            y += if (rows.size > 8) 52f else 58f
        }

        // Footer with explicit dual branding
        val footerBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 23f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        val thankTarget = if (hasCustomBrand) cleanBrand else "AutoSaathi"
        canvas.drawText("Thank you for trusting $thankTarget!", width / 2f, 1072f, footerBold)
        canvas.drawText(
            "Powered by AutoSaathi • Driver: $cleanDriver",
            width / 2f,
            1106f,
            footerPaint
        )
        canvas.drawText(
            "Digital receipt generated safely via AutoSaathi",
            width / 2f,
            1136f,
            footerPaint
        )

        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "receipt_${receiptNo.replace(Regex("[^A-Za-z0-9_-]"), "_")}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}
