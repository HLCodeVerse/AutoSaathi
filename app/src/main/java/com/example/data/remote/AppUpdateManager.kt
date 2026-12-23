package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.config.AppUpdateConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val apkName: String,
    val releaseNotes: String,
    val sha256: String?,
    val publishedAt: String?
)

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) : UpdateCheckResult
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val versionName: String, val versionCode: Int) : UpdateUiState
    data class Available(val info: AppUpdateInfo) : UpdateUiState
    data class Downloading(val info: AppUpdateInfo, val progressPercent: Int) : UpdateUiState
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

/**
 * Checks GitHub Releases for newer AutoSaathi APK builds, downloads over HTTPS
 * strictly from allowlisted GitHub hosts, verifies SHA-256 checksum when provided,
 * and launches the system package installer with user confirmation.
 */
object AppUpdateManager {
    private val json = Json { ignoreUnknownKeys = true }

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_REDIRECTS = 5

    fun effectiveRepoSlug(savedRepo: String): String {
        val candidate = savedRepo.ifBlank { AppUpdateConfig.DEFAULT_GITHUB_REPO }
        return AppUpdateConfig.normalizeRepoSlug(candidate)
    }

    suspend fun checkForUpdate(
        rawRepoSlug: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repoSlug = effectiveRepoSlug(rawRepoSlug)
        if (repoSlug.isBlank()) return@withContext UpdateCheckResult.NotConfigured
        if (!AppUpdateConfig.isValidRepoSlug(repoSlug)) {
            return@withContext UpdateCheckResult.Error("Invalid GitHub repo format. Use owner/repo.")
        }

        try {
            val root = fetchLatestReleaseObject(repoSlug)
                ?: return@withContext UpdateCheckResult.Error(
                    "No APK release published yet on GitHub ($repoSlug). Wait for GitHub Actions to finish building after pushing to main."
                )
            val tagName = root["tag_name"]?.jsonPrimitive?.content.orEmpty()
            val bodyNotes = root["body"]?.jsonPrimitive?.content.orEmpty()
            val publishedAt = root["published_at"]?.jsonPrimitive?.content
            val assets = root["assets"]?.jsonArray.orEmpty()

            var versionJsonUrl: String? = null
            var apkUrl: String? = null
            var apkName = "autosaathi-update.apk"

            for (assetEl in assets) {
                val assetObj = assetEl.jsonObject
                val name = assetObj["name"]?.jsonPrimitive?.content.orEmpty()
                val dlUrl = assetObj["browser_download_url"]?.jsonPrimitive?.content.orEmpty()
                if (!isAllowedHttpsUrl(dlUrl)) continue
                when {
                    name.equals("version.json", ignoreCase = true) -> versionJsonUrl = dlUrl
                    name.endsWith(".apk", ignoreCase = true) && apkUrl == null -> {
                        apkUrl = dlUrl
                        apkName = sanitizeFileName(name)
                    }
                }
            }

            if (apkUrl == null) {
                return@withContext UpdateCheckResult.Error("No APK found in latest GitHub release.")
            }

            var remoteVersionCode = parseVersionCodeFallback(tagName, currentVersionCode)
            var remoteVersionName = tagName.removePrefix("v").ifBlank { currentVersionName }
            var sha256: String? = null
            var notes = bodyNotes.take(360).trim()

            if (versionJsonUrl != null) {
                runCatching {
                    val metaText = fetchText(versionJsonUrl)
                    val metaObj = json.parseToJsonElement(metaText).jsonObject
                    metaObj["versionCode"]?.jsonPrimitive?.intOrNull?.let { remoteVersionCode = it }
                    metaObj["versionName"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let {
                        remoteVersionName = it
                    }
                    metaObj["sha256"]?.jsonPrimitive?.content?.trim()?.lowercase()?.takeIf {
                        it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' }
                    }?.let { sha256 = it }
                    metaObj["notes"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }?.let {
                        notes = it.take(360).trim()
                    }
                }
            }

            if (remoteVersionCode > currentVersionCode) {
                UpdateCheckResult.Available(
                    AppUpdateInfo(
                        versionCode = remoteVersionCode,
                        versionName = remoteVersionName,
                        apkUrl = apkUrl,
                        apkName = apkName,
                        releaseNotes = notes.ifBlank { "New update available on GitHub." },
                        sha256 = sha256,
                        publishedAt = publishedAt
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersionName, currentVersionCode)
            }
        } catch (e: Exception) {
            val msg = when {
                e.message?.contains("404") == true ->
                    "No APK release published yet on GitHub ($repoSlug). Wait for GitHub Actions to finish building after pushing to main."
                e.message?.contains("403") == true -> "GitHub rate limit reached. Try again in a few minutes."
                else -> e.message ?: "Could not check GitHub updates."
            }
            UpdateCheckResult.Error(msg)
        }
    }

    private fun fetchLatestReleaseObject(repoSlug: String): kotlinx.serialization.json.JsonObject? {
        val latestUrl = "https://api.github.com/repos/$repoSlug/releases/latest"
        return try {
            json.parseToJsonElement(fetchText(latestUrl)).jsonObject
        } catch (e: Exception) {
            if (e.message?.contains("404") != true) throw e
            val listUrl = "https://api.github.com/repos/$repoSlug/releases?per_page=5"
            val list = json.parseToJsonElement(fetchText(listUrl)).jsonArray
            list.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
                .firstOrNull { obj ->
                    val isDraft = obj["draft"]?.jsonPrimitive?.content.equals("true", ignoreCase = true)
                    !isDraft
                }
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isAllowedHttpsUrl(info.apkUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Untrusted update download URL."))
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean older cached APKs before downloading
        updatesDir.listFiles()?.forEach { old -> runCatching { old.delete() } }

        val targetFile = File(updatesDir, sanitizeFileName(info.apkName))
        val updatesCanonical = updatesDir.canonicalPath + File.separator
        if (!targetFile.canonicalPath.startsWith(updatesCanonical)) {
            return@withContext Result.failure(SecurityException("Invalid update file destination."))
        }

        var conn: HttpURLConnection? = null
        try {
            conn = openValidatedConnection(info.apkUrl, acceptHeader = "application/octet-stream")
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Download failed (HTTP $code)."))
            }
            val declaredLength = conn.contentLengthLong
            if (declaredLength > AppUpdateConfig.MAX_APK_BYTES) {
                return@withContext Result.failure(IllegalStateException("Update file exceeds safe size limit."))
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var totalBytes = 0L
            var lastReported = -1
            val buffer = ByteArray(16 * 1024)

            conn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > AppUpdateConfig.MAX_APK_BYTES) {
                            throw IllegalStateException("Update file exceeds safe size limit.")
                        }
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                        if (declaredLength > 0L) {
                            val pct = ((totalBytes * 100L) / declaredLength).toInt().coerceIn(0, 99)
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (totalBytes <= 0L) {
                targetFile.delete()
                return@withContext Result.failure(IllegalStateException("Downloaded APK is empty."))
            }

            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (!info.sha256.isNullOrBlank() && !actualSha.equals(info.sha256, ignoreCase = true)) {
                targetFile.delete()
                return@withContext Result.failure(SecurityException("Update checksum mismatch — download rejected."))
            }

            onProgress(100)
            Result.success(targetFile)
        } catch (e: Exception) {
            runCatching { targetFile.delete() }
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    /**
     * Launches the Android system package installer for the verified APK.
     * Returns true if the installer opened, false if unknown-source permission is needed first.
     */
    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!canInstallPackages(context)) {
            openInstallPermissionSettings(context)
            return false
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }

    private fun fetchText(urlString: String): String {
        val conn = openValidatedConnection(urlString, acceptHeader = "application/vnd.github+json")
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code from GitHub")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openValidatedConnection(urlString: String, acceptHeader: String): HttpURLConnection {
        var currentUrl = urlString
        var redirects = 0
        while (true) {
            if (!isAllowedHttpsUrl(currentUrl)) {
                throw SecurityException("Blocked untrusted URL host.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("User-Agent", "AutoSaathi-Android-Updater")
            }
            val status = conn.responseCode
            if (status in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank() || redirects >= MAX_REDIRECTS) {
                    throw IllegalStateException("Too many redirects while contacting GitHub.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
                continue
            }
            return conn
        }
    }

    internal fun isAllowedHttpsUrl(urlString: String): Boolean {
        return runCatching {
            val parsed = URL(urlString)
            parsed.protocol.equals("https", ignoreCase = true) &&
                parsed.host.lowercase() in AppUpdateConfig.ALLOWED_HOSTS
        }.getOrDefault(false)
    }

    internal fun parseVersionCodeFallback(tagName: String, currentVersionCode: Int): Int {
        val clean = tagName.trim().removePrefix("v").removePrefix("V")
        val parts = clean.split('.').mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        return when {
            parts.size >= 3 -> parts[2] + 1
            parts.size == 1 -> parts[0]
            else -> currentVersionCode
        }
    }

    internal fun sanitizeFileName(raw: String): String {
        val cleaned = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        return if (cleaned.endsWith(".apk", ignoreCase = true)) cleaned else "autosaathi-update.apk"
    }
}
