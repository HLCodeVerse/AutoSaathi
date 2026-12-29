package com.example.domain

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity

object PhoneNumberHelper {

    /**
     * Launches the official Google Play Services zero-permission Phone Number Hint sheet.
     * When the user taps their SIM number, it is returned to the Activity result launcher.
     */
    fun requestPhoneNumberHint(
        activity: Activity,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        onError: (Throwable) -> Unit = {}
    ) {
        val request = GetPhoneNumberHintIntentRequest.builder().build()
        Identity.getSignInClient(activity)
            .getPhoneNumberHintIntent(request)
            .addOnSuccessListener { pendingIntent ->
                try {
                    val intentSenderRequest = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    launcher.launch(intentSenderRequest)
                } catch (t: Throwable) {
                    onError(t)
                }
            }
            .addOnFailureListener { t ->
                onError(t)
            }
    }

    /**
     * Extracts and normalizes the selected phone number to standard 10 digits.
     */
    fun extractPhoneNumber(context: Context, data: Intent?): String? {
        if (data == null) return null
        return runCatching {
            val raw = Identity.getSignInClient(context).getPhoneNumberFromIntent(data)
            normalizeTo10Digits(raw)
        }.getOrNull()
    }

    /**
     * Strips non-digits and takes the standard 10-digit national number.
     */
    fun normalizeTo10Digits(rawNumber: String?): String {
        if (rawNumber.isNullOrBlank()) return ""
        val digits = rawNumber.filter(Char::isDigit)
        return when {
            digits.length == 10 -> digits
            digits.length == 12 && digits.startsWith("91") -> digits.takeLast(10)
            digits.length > 10 -> digits.takeLast(10)
            else -> digits
        }
    }

    /**
     * Pretty-formats 10 digits as `+91 98765 43210` or masked `+91 ••••• ••210`
     */
    fun formatDisplay(phone10Digits: String, masked: Boolean = false): String {
        val clean = normalizeTo10Digits(phone10Digits)
        if (clean.length != 10) return phone10Digits
        return if (masked) {
            "+91 ••••• ••${clean.takeLast(3)}"
        } else {
            "+91 ${clean.substring(0, 5)} ${clean.substring(5)}"
        }
    }
}
