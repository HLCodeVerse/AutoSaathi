package com.example.config

import com.example.BuildConfig

/**
 * Central configuration for GitHub Releases self-updates.
 *
 * How it works:
 * 1. Push code changes to GitHub (`main` branch).
 * 2. `.github/workflows/android-release.yml` automatically builds the APK,
 *    computes its SHA-256 checksum, injects `-PgithubRepo`, and publishes
 *    a GitHub Release with `version.json` + the APK.
 * 3. Inside AutoSaathi, the app checks GitHub for a newer `versionCode` and
 *    shows a 1-tap "Download & Install" prompt.
 *
 * Users can also set or override the `owner/repo` slug inside Settings -> App Updates.
 */
object AppUpdateConfig {
    const val FALLBACK_GITHUB_REPO: String = "HLCodeVerse/AutoSaathi"
    val DEFAULT_GITHUB_REPO: String = BuildConfig.GITHUB_REPO.ifBlank { FALLBACK_GITHUB_REPO }

    const val MAX_APK_BYTES: Long = 200L * 1024L * 1024L
    const val AUTO_CHECK_INTERVAL_MS: Long = 15L * 60L * 1000L

    val ALLOWED_HOSTS: Set<String> = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    fun isValidRepoSlug(slug: String): Boolean {
        return REPO_SLUG_REGEX.matches(normalizeRepoSlug(slug))
    }

    fun normalizeRepoSlug(slug: String): String =
        slug.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("git@github.com:")
            .removeSuffix("/")
            .removeSuffix(".git")
            .removeSuffix("/")
            .trim()
}
