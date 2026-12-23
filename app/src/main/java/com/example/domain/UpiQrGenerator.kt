package com.example.domain

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

object UpiQrGenerator {

    fun buildUpiUri(
        upiId: String,
        payeeName: String,
        amountPaise: Long,
        note: String = "AutoSaathi Fee"
    ): String {
        val builder = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", upiId.trim())
            .appendQueryParameter("pn", payeeName.trim().ifBlank { "AutoSaathi" })
            .appendQueryParameter("cu", "INR")
        if (amountPaise > 0L) {
            builder.appendQueryParameter("am", MoneyAndDates.paiseToPlainRupees(amountPaise))
        }
        if (note.isNotBlank()) {
            builder.appendQueryParameter("tn", note.trim().take(50))
        }
        return builder.build().toString()
    }

    fun generateQrBitmap(content: String, sizePx: Int = 640): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }.getOrNull()
}
