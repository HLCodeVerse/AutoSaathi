package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.AppThemeStyle
import com.example.domain.BillingCycleMode
import com.example.domain.CardStyle
import com.example.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class StopCoord(
    val lat: Double,
    val lng: Double
)

@Serializable
data class AiModelConfigItem(
    val modelId: String,
    val displayName: String,
    val isDefault: Boolean = false
)

@Serializable
data class PickupLocationOption(
    val name: String,
    val area: String = "",
    val lat: Double? = null,
    val lng: Double? = null
)

@Serializable
data class AiChatMessageRecord(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long
)

@Serializable
data class AiChatSessionRecord(
    val id: String,
    val title: String,
    val screenContext: String = "HOME",
    val updatedAtMs: Long,
    val messages: List<AiChatMessageRecord> = emptyList()
)

@Serializable
data class SubscriptionPlanConfig(
    val code: String,
    val name: String,
    val description: String = "",
    val pricePaise: Long = 9900L,
    val durationDays: Int = 30,
    val badge: String = "",
    val maxStudents: Int = 0, // 0 = unlimited
    val allowAi: Boolean = true,
    val allowRouteMap: Boolean = true,
    val allowReports: Boolean = true,
    val allowQrShare: Boolean = true,
    val allowCloudSync: Boolean = true,
    val allowBackup: Boolean = true,
    val features: List<String> = emptyList(),
    val isActive: Boolean = true,
    val sortOrder: Int = 0
) {
    companion object {
        fun defaults(): List<SubscriptionPlanConfig> = listOf(
            SubscriptionPlanConfig(
                code = "basic",
                name = "Basic Plan",
                description = "Essential attendance & fee tracking for small autos",
                pricePaise = 4900L,
                durationDays = 30,
                badge = "Starter",
                maxStudents = 25,
                allowAi = false,
                allowRouteMap = false,
                allowReports = true,
                allowQrShare = true,
                allowCloudSync = true,
                allowBackup = false,
                features = listOf(
                    "Up to 25 students",
                    "Daily attendance & fee ledger",
                    "WhatsApp reminders & QR share",
                    "Auto cloud sync"
                ),
                sortOrder = 1
            ),
            SubscriptionPlanConfig(
                code = "premium",
                name = "Premium Monthly",
                description = "All features unlocked — AI, Live Map, Unlimited students",
                pricePaise = 9900L,
                durationDays = 30,
                badge = "Popular",
                maxStudents = 0,
                allowAi = true,
                allowRouteMap = true,
                allowReports = true,
                allowQrShare = true,
                allowCloudSync = true,
                allowBackup = true,
                features = listOf(
                    "Unlimited students & schools",
                    "Live Route Map & GPS pins",
                    "Gemini AI Assistant & voice help",
                    "Full reports, backup & QR cards"
                ),
                sortOrder = 2
            ),
            SubscriptionPlanConfig(
                code = "premium_yearly",
                name = "Premium Yearly",
                description = "Best value annual plan — save over 2 months!",
                pricePaise = 99900L,
                durationDays = 365,
                badge = "Best Value",
                maxStudents = 0,
                allowAi = true,
                allowRouteMap = true,
                allowReports = true,
                allowQrShare = true,
                allowCloudSync = true,
                allowBackup = true,
                features = listOf(
                    "Everything in Premium for 365 days",
                    "Unlimited students, AI & Live Map",
                    "Priority updates & cloud backup"
                ),
                sortOrder = 3
            )
        )
    }
}

private val prefsJson = Json { ignoreUnknownKeys = true }

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "schoolauto_prefs")

data class UserPrefs(
    val driverId: String? = null,
    val driverEmail: String? = null,
    val language: AppLanguage = AppLanguage.ODIA,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val themeStyle: AppThemeStyle = AppThemeStyle.CLASSIC_AUTO,
    val cardStyle: CardStyle = CardStyle.SOFT_ROUNDED,
    val soundEffectsEnabled: Boolean = true,
    val biometricEnabled: Boolean = false,
    val pinHash: String? = null,
    val syncCursor: Long = 0L,
    val lastSyncedAtMs: Long? = null,
    val lastSyncError: String? = null,
    val lastServerTimeMs: Long? = null,
    val lastServerElapsedMs: Long? = null,
    val lastOnlineCheckMs: Long? = null,
    val morningReminderHour: Int = 7,
    val morningReminderMinute: Int = 0,
    val returnReminderHour: Int = 13,
    val returnReminderMinute: Int = 30,
    val feeReminderDay: Int = 5,
    val remindersEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val githubRepo: String = "",
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheckMs: Long? = null,
    val skippedVersionCode: Int = 0,
    val hasSeenWalkthrough: Boolean = false,
    val stopCoordsJson: String = "{}",
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-3.8-flash",
    val geminiUseManualModel: Boolean = false,
    val adminAiModelsJson: String = "[]",
    val driverCustomModelsJson: String = "[]",
    val adminClassesJson: String = "[]",
    val driverCustomClassesJson: String = "[]",
    val adminLocationsJson: String = "[]",
    val driverCustomLocationsJson: String = "[]",
    val billingCycleMode: BillingCycleMode = BillingCycleMode.CALENDAR_MONTH,
    val studentBillingModesJson: String = "{}",
    val activePlanCode: String = "premium",
    val subscriptionPlansJson: String = "[]",
    val aiMenuEnabled: Boolean = true,
    val aiChatSessionsJson: String = "[]",
    val customAppName: String = "",
    val lastExpiryReminderDate: String = "",
    val remotePaymentApiUrl: String = "",
    val paymentApiUrlOverride: String = "",
    val pendingPaymentId: String = "",
    val pendingPaymentSavedAtMs: Long = 0L,
    val pendingPaymentPlanCode: String = "",
    val cachedReferralCode: String = "",
    val cachedHasReferrer: Boolean = false,
    val cachedWalletBalancePaise: Long = 0L,
    val cachedDirectReferrals: Int = 0
) {
    val stopCoords: Map<String, StopCoord>
        get() = runCatching {
            prefsJson.decodeFromString<Map<String, StopCoord>>(stopCoordsJson)
        }.getOrDefault(emptyMap())

    val adminAiModels: List<AiModelConfigItem>
        get() = runCatching { prefsJson.decodeFromString<List<AiModelConfigItem>>(adminAiModelsJson) }.getOrDefault(emptyList())

    val driverCustomModels: List<String>
        get() = runCatching { prefsJson.decodeFromString<List<String>>(driverCustomModelsJson) }.getOrDefault(emptyList())

    val adminClasses: List<String>
        get() = runCatching { prefsJson.decodeFromString<List<String>>(adminClassesJson) }.getOrDefault(emptyList())

    val driverCustomClasses: List<String>
        get() = runCatching { prefsJson.decodeFromString<List<String>>(driverCustomClassesJson) }.getOrDefault(emptyList())

    val adminLocations: List<PickupLocationOption>
        get() = runCatching { prefsJson.decodeFromString<List<PickupLocationOption>>(adminLocationsJson) }.getOrDefault(emptyList())

    val driverCustomLocations: List<String>
        get() = runCatching { prefsJson.decodeFromString<List<String>>(driverCustomLocationsJson) }.getOrDefault(emptyList())

    val studentBillingModes: Map<String, String>
        get() = runCatching { prefsJson.decodeFromString<Map<String, String>>(studentBillingModesJson) }.getOrDefault(emptyMap())

    fun effectiveBillingModeFor(studentId: String): BillingCycleMode =
        studentBillingModes[studentId]?.let { BillingCycleMode.fromCode(it) } ?: billingCycleMode

    val subscriptionPlans: List<SubscriptionPlanConfig>
        get() = runCatching {
            prefsJson.decodeFromString<List<SubscriptionPlanConfig>>(subscriptionPlansJson)
        }.getOrDefault(emptyList()).filter { it.isActive }.sortedBy { it.sortOrder }

    val aiChatSessions: List<AiChatSessionRecord>
        get() = runCatching {
            prefsJson.decodeFromString<List<AiChatSessionRecord>>(aiChatSessionsJson)
        }.getOrDefault(emptyList()).sortedByDescending { it.updatedAtMs }
}

class AppPreferences(private val context: Context) {
    private object Keys {
        val DRIVER_ID = stringPreferencesKey("driver_id")
        val DRIVER_EMAIL = stringPreferencesKey("driver_email")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val CARD_STYLE = stringPreferencesKey("card_style")
        val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val SYNC_CURSOR = longPreferencesKey("sync_cursor")
        val LAST_SYNCED_MS = longPreferencesKey("last_synced_ms")
        val LAST_SYNC_ERROR = stringPreferencesKey("last_sync_error")
        val LAST_SERVER_TIME_MS = longPreferencesKey("last_server_time_ms")
        val LAST_SERVER_ELAPSED_MS = longPreferencesKey("last_server_elapsed_ms")
        val LAST_ONLINE_CHECK_MS = longPreferencesKey("last_online_check_ms")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val RETURN_HOUR = intPreferencesKey("return_hour")
        val RETURN_MINUTE = intPreferencesKey("return_minute")
        val FEE_REMINDER_DAY = intPreferencesKey("fee_reminder_day")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val SKIPPED_VERSION_CODE = intPreferencesKey("skipped_version_code")
        val HAS_SEEN_WALKTHROUGH = booleanPreferencesKey("has_seen_walkthrough")
        val STOP_COORDS_JSON = stringPreferencesKey("stop_coords_json")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val GEMINI_MANUAL_OVERRIDE = booleanPreferencesKey("gemini_manual_override")
        val ADMIN_AI_MODELS_JSON = stringPreferencesKey("admin_ai_models_json")
        val DRIVER_CUSTOM_MODELS_JSON = stringPreferencesKey("driver_custom_models_json")
        val ADMIN_CLASSES_JSON = stringPreferencesKey("admin_classes_json")
        val DRIVER_CUSTOM_CLASSES_JSON = stringPreferencesKey("driver_custom_classes_json")
        val ADMIN_LOCATIONS_JSON = stringPreferencesKey("admin_locations_json")
        val DRIVER_CUSTOM_LOCATIONS_JSON = stringPreferencesKey("driver_custom_locations_json")
        val BILLING_CYCLE_MODE = stringPreferencesKey("billing_cycle_mode")
        val STUDENT_BILLING_MODES_JSON = stringPreferencesKey("student_billing_modes_json")
        val ACTIVE_PLAN_CODE = stringPreferencesKey("active_plan_code")
        val SUBSCRIPTION_PLANS_JSON = stringPreferencesKey("subscription_plans_json")
        val AI_MENU_ENABLED = booleanPreferencesKey("ai_menu_enabled")
        val AI_CHAT_SESSIONS_JSON = stringPreferencesKey("ai_chat_sessions_json")
        val CUSTOM_APP_NAME = stringPreferencesKey("custom_app_name")
        val LAST_EXPIRY_REMINDER_DATE = stringPreferencesKey("last_expiry_reminder_date")
        val REMOTE_PAYMENT_API_URL = stringPreferencesKey("remote_payment_api_url")
        val PAYMENT_API_URL_OVERRIDE = stringPreferencesKey("payment_api_url_override")
        val PENDING_PAYMENT_ID = stringPreferencesKey("pending_payment_id")
        val PENDING_PAYMENT_SAVED_AT_MS = longPreferencesKey("pending_payment_saved_at_ms")
        val PENDING_PAYMENT_PLAN_CODE = stringPreferencesKey("pending_payment_plan_code")
        val CACHED_REFERRAL_CODE = stringPreferencesKey("cached_referral_code")
        val CACHED_HAS_REFERRER = booleanPreferencesKey("cached_has_referrer")
        val CACHED_WALLET_BALANCE_PAISE = longPreferencesKey("cached_wallet_balance_paise")
        val CACHED_DIRECT_REFERRALS = intPreferencesKey("cached_direct_referrals")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            driverId = p[Keys.DRIVER_ID],
            driverEmail = p[Keys.DRIVER_EMAIL],
            language = AppLanguage.fromCode(p[Keys.LANGUAGE]), // Defaults to ODIA
            themeMode = ThemeMode.fromCode(p[Keys.THEME_MODE]),
            themeStyle = AppThemeStyle.fromCode(p[Keys.THEME_STYLE]),
            cardStyle = CardStyle.fromCode(p[Keys.CARD_STYLE]),
            soundEffectsEnabled = p[Keys.SOUND_EFFECTS_ENABLED] ?: true,
            biometricEnabled = p[Keys.BIOMETRIC_ENABLED] ?: false,
            pinHash = p[Keys.PIN_HASH],
            syncCursor = p[Keys.SYNC_CURSOR] ?: 0L,
            lastSyncedAtMs = p[Keys.LAST_SYNCED_MS],
            lastSyncError = p[Keys.LAST_SYNC_ERROR],
            lastServerTimeMs = p[Keys.LAST_SERVER_TIME_MS],
            lastServerElapsedMs = p[Keys.LAST_SERVER_ELAPSED_MS],
            lastOnlineCheckMs = p[Keys.LAST_ONLINE_CHECK_MS],
            morningReminderHour = p[Keys.MORNING_HOUR] ?: 7,
            morningReminderMinute = p[Keys.MORNING_MINUTE] ?: 0,
            returnReminderHour = p[Keys.RETURN_HOUR] ?: 13,
            returnReminderMinute = p[Keys.RETURN_MINUTE] ?: 30,
            feeReminderDay = p[Keys.FEE_REMINDER_DAY] ?: 5,
            remindersEnabled = p[Keys.REMINDERS_ENABLED] ?: true,
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            githubRepo = p[Keys.GITHUB_REPO].orEmpty(),
            autoCheckUpdates = p[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastUpdateCheckMs = p[Keys.LAST_UPDATE_CHECK_MS],
            skippedVersionCode = p[Keys.SKIPPED_VERSION_CODE] ?: 0,
            hasSeenWalkthrough = p[Keys.HAS_SEEN_WALKTHROUGH] ?: false,
            stopCoordsJson = p[Keys.STOP_COORDS_JSON] ?: "{}",
            geminiApiKey = p[Keys.GEMINI_API_KEY].orEmpty(),
            geminiModel = (p[Keys.GEMINI_MODEL]?.trim().orEmpty()).let { raw ->
                when {
                    raw.isBlank() -> "gemini-3.8-flash"
                    raw.contains("gemini-2.0-flash", ignoreCase = true) -> "gemini-3.8-flash"
                    else -> raw
                }
            },
            geminiUseManualModel = p[Keys.GEMINI_MANUAL_OVERRIDE] ?: false,
            adminAiModelsJson = p[Keys.ADMIN_AI_MODELS_JSON] ?: "[]",
            driverCustomModelsJson = p[Keys.DRIVER_CUSTOM_MODELS_JSON] ?: "[]",
            adminClassesJson = p[Keys.ADMIN_CLASSES_JSON] ?: "[]",
            driverCustomClassesJson = p[Keys.DRIVER_CUSTOM_CLASSES_JSON] ?: "[]",
            adminLocationsJson = p[Keys.ADMIN_LOCATIONS_JSON] ?: "[]",
            driverCustomLocationsJson = p[Keys.DRIVER_CUSTOM_LOCATIONS_JSON] ?: "[]",
            billingCycleMode = BillingCycleMode.fromCode(p[Keys.BILLING_CYCLE_MODE]),
            studentBillingModesJson = p[Keys.STUDENT_BILLING_MODES_JSON] ?: "{}",
            activePlanCode = p[Keys.ACTIVE_PLAN_CODE]?.takeIf { it.isNotBlank() } ?: "premium",
            subscriptionPlansJson = p[Keys.SUBSCRIPTION_PLANS_JSON] ?: "[]",
            aiMenuEnabled = p[Keys.AI_MENU_ENABLED] ?: true,
            aiChatSessionsJson = p[Keys.AI_CHAT_SESSIONS_JSON] ?: "[]",
            customAppName = p[Keys.CUSTOM_APP_NAME].orEmpty(),
            lastExpiryReminderDate = p[Keys.LAST_EXPIRY_REMINDER_DATE].orEmpty(),
            remotePaymentApiUrl = p[Keys.REMOTE_PAYMENT_API_URL].orEmpty(),
            paymentApiUrlOverride = p[Keys.PAYMENT_API_URL_OVERRIDE].orEmpty(),
            pendingPaymentId = p[Keys.PENDING_PAYMENT_ID].orEmpty(),
            pendingPaymentSavedAtMs = p[Keys.PENDING_PAYMENT_SAVED_AT_MS] ?: 0L,
            pendingPaymentPlanCode = p[Keys.PENDING_PAYMENT_PLAN_CODE].orEmpty(),
            cachedReferralCode = p[Keys.CACHED_REFERRAL_CODE].orEmpty(),
            cachedHasReferrer = p[Keys.CACHED_HAS_REFERRER] ?: false,
            cachedWalletBalancePaise = p[Keys.CACHED_WALLET_BALANCE_PAISE] ?: 0L,
            cachedDirectReferrals = p[Keys.CACHED_DIRECT_REFERRALS] ?: 0
        )
    }

    suspend fun current(): UserPrefs = prefsFlow.first()

    suspend fun setSession(driverId: String, email: String) {
        context.dataStore.edit {
            it[Keys.DRIVER_ID] = driverId
            it[Keys.DRIVER_EMAIL] = email
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit {
            it.remove(Keys.DRIVER_ID)
            it.remove(Keys.DRIVER_EMAIL)
            it.remove(Keys.SYNC_CURSOR)
            it.remove(Keys.LAST_SYNCED_MS)
            it.remove(Keys.LAST_SYNC_ERROR)
            it.remove(Keys.LAST_SERVER_TIME_MS)
            it.remove(Keys.LAST_SERVER_ELAPSED_MS)
            it.remove(Keys.LAST_ONLINE_CHECK_MS)
            it.remove(Keys.PENDING_PAYMENT_ID)
            it.remove(Keys.PENDING_PAYMENT_SAVED_AT_MS)
            it.remove(Keys.PENDING_PAYMENT_PLAN_CODE)
            it.remove(Keys.CACHED_REFERRAL_CODE)
            it.remove(Keys.CACHED_HAS_REFERRER)
            it.remove(Keys.CACHED_WALLET_BALANCE_PAISE)
            it.remove(Keys.CACHED_DIRECT_REFERRALS)
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setThemeStyle(style: AppThemeStyle) {
        context.dataStore.edit { it[Keys.THEME_STYLE] = style.code }
    }

    suspend fun setCardStyle(style: CardStyle) {
        context.dataStore.edit { it[Keys.CARD_STYLE] = style.code }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_EFFECTS_ENABLED] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setPinHash(pinHash: String?) {
        context.dataStore.edit {
            if (pinHash == null) it.remove(Keys.PIN_HASH) else it[Keys.PIN_HASH] = pinHash
        }
    }

    suspend fun setSyncStatus(cursor: Long?, syncedAtMs: Long?, error: String?) {
        context.dataStore.edit {
            if (cursor != null) it[Keys.SYNC_CURSOR] = cursor
            if (syncedAtMs != null) it[Keys.LAST_SYNCED_MS] = syncedAtMs
            if (error == null) it.remove(Keys.LAST_SYNC_ERROR) else it[Keys.LAST_SYNC_ERROR] = error
        }
    }

    suspend fun recordServerClock(serverTimeMs: Long, elapsedRealtimeMs: Long) {
        context.dataStore.edit {
            it[Keys.LAST_SERVER_TIME_MS] = serverTimeMs
            it[Keys.LAST_SERVER_ELAPSED_MS] = elapsedRealtimeMs
            it[Keys.LAST_ONLINE_CHECK_MS] = serverTimeMs
        }
    }

    suspend fun setReminderSettings(
        enabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        returnHour: Int,
        returnMinute: Int,
        feeDay: Int
    ) {
        context.dataStore.edit {
            it[Keys.REMINDERS_ENABLED] = enabled
            it[Keys.MORNING_HOUR] = morningHour.coerceIn(4, 12)
            it[Keys.MORNING_MINUTE] = morningMinute.coerceIn(0, 59)
            it[Keys.RETURN_HOUR] = returnHour.coerceIn(11, 20)
            it[Keys.RETURN_MINUTE] = returnMinute.coerceIn(0, 59)
            it[Keys.FEE_REMINDER_DAY] = feeDay.coerceIn(1, 28)
        }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setGithubUpdateConfig(repoSlug: String, autoCheck: Boolean) {
        context.dataStore.edit {
            it[Keys.GITHUB_REPO] = repoSlug.trim()
            it[Keys.AUTO_CHECK_UPDATES] = autoCheck
        }
    }

    suspend fun recordUpdateCheck(timestampMs: Long) {
        context.dataStore.edit { it[Keys.LAST_UPDATE_CHECK_MS] = timestampMs }
    }

    suspend fun setSkippedVersionCode(versionCode: Int) {
        context.dataStore.edit { it[Keys.SKIPPED_VERSION_CODE] = versionCode }
    }

    suspend fun setHasSeenWalkthrough(seen: Boolean) {
        context.dataStore.edit { it[Keys.HAS_SEEN_WALKTHROUGH] = seen }
    }

    suspend fun setStopCoord(key: String, lat: Double, lng: Double) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                prefsJson.decodeFromString<Map<String, StopCoord>>(prefs[Keys.STOP_COORDS_JSON] ?: "{}")
            }.getOrDefault(emptyMap()).toMutableMap()
            current[key] = StopCoord(lat, lng)
            prefs[Keys.STOP_COORDS_JSON] = prefsJson.encodeToString(current)
        }
    }

    suspend fun removeStopCoord(key: String) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                prefsJson.decodeFromString<Map<String, StopCoord>>(prefs[Keys.STOP_COORDS_JSON] ?: "{}")
            }.getOrDefault(emptyMap()).toMutableMap()
            current.remove(key)
            prefs[Keys.STOP_COORDS_JSON] = prefsJson.encodeToString(current)
        }
    }

    suspend fun setGeminiConfig(apiKey: String, model: String, isManualOverride: Boolean = true) {
        val cleanModel = model.trim().removePrefix("models/").ifBlank { "gemini-3.8-flash" }
        context.dataStore.edit {
            it[Keys.GEMINI_API_KEY] = apiKey.trim()
            it[Keys.GEMINI_MODEL] = cleanModel
            it[Keys.GEMINI_MANUAL_OVERRIDE] = isManualOverride
        }
    }

    suspend fun addDriverCustomModel(modelId: String) {
        val clean = modelId.trim().removePrefix("models/")
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = runCatching {
                prefsJson.decodeFromString<List<String>>(prefs[Keys.DRIVER_CUSTOM_MODELS_JSON] ?: "[]")
            }.getOrDefault(emptyList()).toMutableList()
            if (current.none { it.equals(clean, ignoreCase = true) }) {
                current.add(0, clean)
            }
            prefs[Keys.DRIVER_CUSTOM_MODELS_JSON] = prefsJson.encodeToString(current)
            prefs[Keys.GEMINI_MODEL] = clean
            prefs[Keys.GEMINI_MANUAL_OVERRIDE] = true
        }
    }

    suspend fun saveAdminAiModels(models: List<AiModelConfigItem>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ADMIN_AI_MODELS_JSON] = prefsJson.encodeToString(models)
            val useManual = prefs[Keys.GEMINI_MANUAL_OVERRIDE] ?: false
            val defaultModel = models.firstOrNull { it.isDefault } ?: models.firstOrNull()
            if (!useManual && defaultModel != null) {
                prefs[Keys.GEMINI_MODEL] = defaultModel.modelId.removePrefix("models/")
            }
        }
    }

    suspend fun saveAdminClasses(classes: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ADMIN_CLASSES_JSON] = prefsJson.encodeToString(classes.distinct())
        }
    }

    suspend fun addDriverCustomClass(className: String) {
        val clean = className.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = runCatching {
                prefsJson.decodeFromString<List<String>>(prefs[Keys.DRIVER_CUSTOM_CLASSES_JSON] ?: "[]")
            }.getOrDefault(emptyList()).toMutableList()
            if (current.none { it.equals(clean, ignoreCase = true) }) {
                current.add(0, clean)
            }
            prefs[Keys.DRIVER_CUSTOM_CLASSES_JSON] = prefsJson.encodeToString(current)
        }
    }

    suspend fun saveAdminLocations(locations: List<PickupLocationOption>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ADMIN_LOCATIONS_JSON] = prefsJson.encodeToString(locations)
        }
    }

    suspend fun addDriverCustomLocation(locationName: String) {
        val clean = locationName.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = runCatching {
                prefsJson.decodeFromString<List<String>>(prefs[Keys.DRIVER_CUSTOM_LOCATIONS_JSON] ?: "[]")
            }.getOrDefault(emptyList()).toMutableList()
            if (current.none { it.equals(clean, ignoreCase = true) }) {
                current.add(0, clean)
            }
            prefs[Keys.DRIVER_CUSTOM_LOCATIONS_JSON] = prefsJson.encodeToString(current)
        }
    }

    suspend fun setBillingCycleMode(mode: BillingCycleMode) {
        context.dataStore.edit { it[Keys.BILLING_CYCLE_MODE] = mode.code }
    }

    suspend fun setStudentBillingMode(studentId: String, mode: BillingCycleMode?) {
        context.dataStore.edit { prefs ->
            val current = runCatching {
                prefsJson.decodeFromString<Map<String, String>>(prefs[Keys.STUDENT_BILLING_MODES_JSON] ?: "{}")
            }.getOrDefault(emptyMap()).toMutableMap()
            if (mode == null) current.remove(studentId) else current[studentId] = mode.code
            prefs[Keys.STUDENT_BILLING_MODES_JSON] = prefsJson.encodeToString(current)
        }
    }

    suspend fun setActivePlanCode(planCode: String) {
        context.dataStore.edit {
            it[Keys.ACTIVE_PLAN_CODE] = planCode.trim().lowercase().ifBlank { "premium" }
        }
    }

    suspend fun saveSubscriptionPlans(plans: List<SubscriptionPlanConfig>) {
        context.dataStore.edit {
            it[Keys.SUBSCRIPTION_PLANS_JSON] = prefsJson.encodeToString(plans)
        }
    }

    suspend fun setAiMenuEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.AI_MENU_ENABLED] = enabled
        }
    }

    suspend fun saveAiChatSessions(sessions: List<AiChatSessionRecord>) {
        val capped = sessions
            .sortedByDescending { it.updatedAtMs }
            .take(30)
            .map { s ->
                if (s.messages.size > 80) s.copy(messages = s.messages.takeLast(80)) else s
            }
        context.dataStore.edit {
            it[Keys.AI_CHAT_SESSIONS_JSON] = prefsJson.encodeToString(capped)
        }
    }

    suspend fun clearLastSyncError() {
        context.dataStore.edit {
            it.remove(Keys.LAST_SYNC_ERROR)
        }
    }

    suspend fun setCustomAppName(name: String) {
        context.dataStore.edit {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) it.remove(Keys.CUSTOM_APP_NAME) else it[Keys.CUSTOM_APP_NAME] = trimmed
        }
    }

    suspend fun setLastExpiryReminderDate(isoDate: String) {
        context.dataStore.edit {
            it[Keys.LAST_EXPIRY_REMINDER_DATE] = isoDate.trim()
        }
    }

    suspend fun setRemotePaymentApiUrl(url: String) {
        context.dataStore.edit {
            val clean = url.trim().trimEnd('/')
            if (clean.isEmpty()) it.remove(Keys.REMOTE_PAYMENT_API_URL)
            else it[Keys.REMOTE_PAYMENT_API_URL] = clean
        }
    }

    suspend fun setPaymentApiUrlOverride(url: String) {
        context.dataStore.edit {
            val clean = url.trim().trimEnd('/')
            if (clean.isEmpty()) it.remove(Keys.PAYMENT_API_URL_OVERRIDE)
            else it[Keys.PAYMENT_API_URL_OVERRIDE] = clean
        }
    }

    suspend fun savePendingPayment(paymentId: String, planCode: String, savedAtMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit {
            val cleanId = paymentId.trim()
            if (cleanId.isEmpty()) {
                it.remove(Keys.PENDING_PAYMENT_ID)
                it.remove(Keys.PENDING_PAYMENT_SAVED_AT_MS)
                it.remove(Keys.PENDING_PAYMENT_PLAN_CODE)
            } else {
                it[Keys.PENDING_PAYMENT_ID] = cleanId
                it[Keys.PENDING_PAYMENT_SAVED_AT_MS] = savedAtMs
                it[Keys.PENDING_PAYMENT_PLAN_CODE] = planCode.trim().lowercase()
            }
        }
    }

    suspend fun clearPendingPayment() {
        context.dataStore.edit {
            it.remove(Keys.PENDING_PAYMENT_ID)
            it.remove(Keys.PENDING_PAYMENT_SAVED_AT_MS)
            it.remove(Keys.PENDING_PAYMENT_PLAN_CODE)
        }
    }

    suspend fun saveCachedReferral(code: String, hasReferrer: Boolean, balancePaise: Long, directReferrals: Int) {
        context.dataStore.edit {
            it[Keys.CACHED_REFERRAL_CODE] = code.trim().uppercase()
            it[Keys.CACHED_HAS_REFERRER] = hasReferrer
            it[Keys.CACHED_WALLET_BALANCE_PAISE] = balancePaise.coerceAtLeast(0L)
            it[Keys.CACHED_DIRECT_REFERRALS] = directReferrals.coerceAtLeast(0)
        }
    }
}
