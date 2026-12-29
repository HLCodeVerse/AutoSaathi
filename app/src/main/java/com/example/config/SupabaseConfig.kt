package com.example.config

import com.example.security.VaultDecoder

/**
 * Central Supabase client configuration.
 * Contains ONLY the project URL and publishable (anon) key reconstructed via VaultDecoder.
 * NEVER place a service_role key inside the Android application.
 */
object SupabaseConfig {
    private val encodedUrl = intArrayOf(
        206, 192, 74, 253, 4, 79, 227, 99, 196, 222, 81, 228, 12, 4, 179, 45,
        212, 194, 95, 248, 11, 7, 168, 57, 224, 185, 120, 19, 113, 110, 145, 212,
        231, 182, 127, 30, 50, 59, 143, 195
    )

    private val encodedKey = intArrayOf(
        185, 250, 141, 209, 102, 51, 68, 1, 177, 248, 187, 203, 103, 44, 111, 27,
        227, 242, 149, 224, 113, 25, 72, 40, 183, 209, 176, 250, 33, 54, 149, 120,
        254, 192, 124, 214, 20, 46, 146, 120, 236, 135, 76, 234, 0, 11
    )

    val SUPABASE_URL: String
        get() = VaultDecoder.reveal(encodedUrl, 0x37)

    val SUPABASE_PUBLISHABLE_KEY: String
        get() = VaultDecoder.reveal(encodedKey, 0x5B)

    const val SUPABASE_SCHEMA: String = "autosaathi"

    const val DEFAULT_TRIAL_DAYS: Int = 3
    const val DEFAULT_GRACE_DAYS: Int = 3
    const val MAX_OFFLINE_CHECK_DAYS: Int = 7
    const val REMINDER_COOLDOWN_DAYS: Int = 3
}
