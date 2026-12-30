package com.example.data.remote

import android.content.Context
import android.content.SharedPreferences
import com.example.config.SupabaseConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private class PrefsSessionManager(
    private val prefs: SharedPreferences,
    private val json: Json
) : SessionManager {
    private val key = "supabase_user_session"

    override suspend fun saveSession(session: UserSession) {
        withContext(Dispatchers.IO) {
            runCatching {
                prefs.edit().putString(key, json.encodeToString(session)).commit()
            }
        }
    }

    suspend fun hasValidSavedSession(): Boolean = loadSessionOrNull() != null

    override suspend fun loadSessionOrNull(): UserSession? = withContext(Dispatchers.IO) {
        val raw = prefs.getString(key, null) ?: return@withContext null
        runCatching { json.decodeFromString<UserSession>(raw) }.getOrNull().also { parsed ->
            if (parsed == null) {
                prefs.edit().remove(key).apply()
            }
        }
    }

    override suspend fun loadSession(): UserSession {
        return loadSessionOrNull() ?: throw NoSuchElementException("No saved Supabase session")
    }

    override suspend fun deleteSession() {
        withContext(Dispatchers.IO) {
            prefs.edit().remove(key).commit()
        }
    }
}

object SupabaseClientProvider {
    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var prefsSessionManager: PrefsSessionManager? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = true
        coerceInputValues = true
    }

    val client: SupabaseClient by lazy {
        val ctx = appContext
        val sm = if (ctx != null) {
            val sp = ctx.getSharedPreferences("autosaathi_auth_session", Context.MODE_PRIVATE)
            PrefsSessionManager(sp, json).also { prefsSessionManager = it }
        } else {
            null
        }
        createSupabaseClient(
            supabaseUrl = SupabaseConfig.SUPABASE_URL,
            supabaseKey = SupabaseConfig.SUPABASE_PUBLISHABLE_KEY
        ) {
            defaultSerializer = KotlinXSerializer(json)
            install(Auth) {
                // Loaded safely via restoreSavedSessionIfPresent() so signed-out cold starts
                // and foreground resumes never throw NoSuchElementException inside AuthImpl.
                autoLoadFromStorage = false
                // Disable ProcessLifecycleOwner callbacks because supabase-kt's onStart hook
                // calls loadFromStorage() unconditionally even when autoLoadFromStorage = false.
                enableLifecycleCallbacks = false
                autoSaveToStorage = true
                alwaysAutoRefresh = true
                if (sm != null) {
                    sessionManager = sm
                }
            }
            install(Postgrest) {
                defaultSchema = SupabaseConfig.SUPABASE_SCHEMA
            }
        }
    }

    /**
     * Restores the persisted Supabase session only if a valid session actually exists on disk.
     * Avoids misleading `E/Supabase-Auth: Failed to load session` logs when signed out.
     */
    suspend fun restoreSavedSessionIfPresent(): Boolean {
        val auth = client.auth
        auth.awaitInitialization()
        if (auth.currentSessionOrNull() != null) return true
        val sm = prefsSessionManager ?: return false
        if (!sm.hasValidSavedSession()) return false
        return runCatching { auth.loadFromStorage() }.getOrDefault(false)
    }

    /**
     * Immediately removes any persisted Supabase session from disk and clears in-memory auth state.
     * Guarantees sign-out succeeds even when offline or when remote logout fails.
     */
    suspend fun clearSavedSession() {
        prefsSessionManager?.deleteSession()
        runCatching {
            val sp = appContext?.getSharedPreferences("autosaathi_auth_session", Context.MODE_PRIVATE)
            sp?.edit()?.remove("supabase_user_session")?.commit()
        }
        runCatching {
            val auth = client.auth
            auth.awaitInitialization()
            auth.clearSession()
        }
    }
}
