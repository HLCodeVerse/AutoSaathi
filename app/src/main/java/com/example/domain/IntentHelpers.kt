package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import java.io.File
import java.net.URLEncoder

object IntentHelpers {

    fun openWhatsAppDraft(context: Context, phoneRaw: String, message: String): Boolean {
        val number91 = MoneyAndDates.toWhatsApp91(phoneRaw) ?: run {
            Toast.makeText(context, "Invalid phone number", Toast.LENGTH_SHORT).show()
            return false
        }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$number91?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            Toast.makeText(context, "WhatsApp not available", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun openSmsDraft(context: Context, phoneRaw: String, message: String): Boolean {
        val number = MoneyAndDates.normalizeIndianPhone10(phoneRaw) ?: run {
            Toast.makeText(context, "Invalid phone number", Toast.LENGTH_SHORT).show()
            return false
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:+91$number")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            Toast.makeText(context, "SMS app not available", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun openDialer(context: Context, phoneRaw: String) {
        val digits = phoneRaw.filter { it.isDigit() }
        if (digits.isEmpty()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openGoogleMapsNavigation(context: Context, lat: Double, lng: Double, label: String): Boolean {
        val navIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$lat,$lng&mode=d")).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(navIntent)
            true
        }.getOrDefault(false)
        if (launched) return true

        val encodedLabel = URLEncoder.encode(label, "UTF-8")
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(geoIntent)
            true
        }.getOrElse {
            Toast.makeText(context, "No map app available", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun openUpiApp(
        context: Context,
        upiId: String,
        payeeName: String,
        amountPaise: Long,
        note: String = "AutoSaathi Fee"
    ): Boolean {
        val upiUri = Uri.parse(UpiQrGenerator.buildUpiUri(upiId, payeeName, amountPaise, note))
        val intent = Intent(Intent.ACTION_VIEW, upiUri)
        val chooser = Intent.createChooser(intent, "Pay with UPI").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrElse {
            Toast.makeText(context, "No UPI app installed", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun shareFile(context: Context, uri: Uri, mimeType: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun shareQrImageToWhatsApp(
        context: Context,
        phoneRaw: String,
        message: String,
        pngFile: File
    ): Boolean = runCatching {
        if (!pngFile.exists() || pngFile.length() == 0L) {
            Toast.makeText(context, "QR image could not be created", Toast.LENGTH_SHORT).show()
            return@runCatching false
        }
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pngFile
        )
        val clip = android.content.ClipData.newRawUri("Payment QR", uri)
        val number91 = MoneyAndDates.toWhatsApp91(phoneRaw)
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            runCatching {
                context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                setPackage(pkg)
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, message)
                clipData = clip
                if (!number91.isNullOrBlank()) {
                    putExtra("jid", "$number91@s.whatsapp.net")
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching {
                context.startActivity(waIntent)
                true
            }.getOrDefault(false)
            if (started) return@runCatching true
        }
        // Fallback: system share chooser with QR image & message
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Send Payment QR").apply {
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrElse { err ->
        Toast.makeText(context, "Could not share QR: ${err.localizedMessage ?: "unknown error"}", Toast.LENGTH_LONG).show()
        false
    }

    fun readPickedContact(context: Context, contactUri: Uri): Pair<String, String>? = runCatching {
        context.contentResolver.query(
            contactUri,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val name = cursor.getString(0).orEmpty()
                val phone = cursor.getString(1).orEmpty()
                val normalized = MoneyAndDates.normalizeIndianPhone10(phone) ?: phone.filter { it.isDigit() }
                name to normalized
            } else {
                null
            }
        }
    }.getOrNull()

    fun copyPhotoToInternalStorage(context: Context, uri: Uri, studentId: String): String? = runCatching {
        val dir = File(context.filesDir, "student_photos").apply { mkdirs() }
        val target = File(dir, "$studentId.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        target.absolutePath
    }.getOrNull()

    fun openExternalUrl(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") {
            Toast.makeText(context, "Invalid link URL", Toast.LENGTH_SHORT).show()
            return false
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            Toast.makeText(context, "No browser app available", Toast.LENGTH_SHORT).show()
            false
        }
    }
}
