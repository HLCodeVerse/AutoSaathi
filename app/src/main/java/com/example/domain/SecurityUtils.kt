package com.example.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object SecurityUtils {
    private const val SALT_BYTES = 16

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val digest = computeHash(pin, salt)
        val saltB64 = Base64.getEncoder().encodeToString(salt)
        val hashB64 = Base64.getEncoder().encodeToString(digest)
        return "$saltB64:$hashB64"
    }

    fun verifyPin(pin: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 2) return false
        return runCatching {
            val salt = Base64.getDecoder().decode(parts[0])
            val expected = Base64.getDecoder().decode(parts[1])
            val actual = computeHash(pin, salt)
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    private fun computeHash(pin: String, salt: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        md.update(pin.toByteArray(Charsets.UTF_8))
        return md.digest()
    }

    /**
     * Derives a deterministic internal credential for phone-based Supabase Auth accounts.
     */
    fun derivePhoneSecret(phone: String): String {
        val clean = phone.filter(Char::isDigit).takeLast(10)
        val salt = "autosaathi_driver_secure_v2_"
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest("$salt$clean".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "As#" + hex.take(16) + "!9"
    }

    /**
     * Generates a 6-digit cryptographic verification OTP.
     */
    fun generateSecureOtp(): String {
        val rng = SecureRandom()
        val num = rng.nextInt(900_000) + 100_000
        return num.toString()
    }
}
