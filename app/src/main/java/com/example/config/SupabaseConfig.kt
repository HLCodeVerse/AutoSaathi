package com.example.config

/**
 * Central Supabase client configuration.
 * Contains ONLY the project URL and publishable (anon) key.
 * NEVER place a service_role key inside the Android application.
 */
object SupabaseConfig {
    const val SUPABASE_URL: String = "https://zrwqcigybfqelbtenenv.supabase.co"
    const val SUPABASE_PUBLISHABLE_KEY: String = "sb_publishable_k9zWQrXpPeQzCZOU8TxNWg_Z0N7vckb"
    const val SUPABASE_SCHEMA: String = "autosaathi"

    const val DEFAULT_TRIAL_DAYS: Int = 3
    const val DEFAULT_GRACE_DAYS: Int = 3
    const val MAX_OFFLINE_CHECK_DAYS: Int = 7
    const val REMINDER_COOLDOWN_DAYS: Int = 3
}
