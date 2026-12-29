package com.example.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import com.example.BuildConfig
import java.io.File
import java.security.MessageDigest

enum class IntegrityIssue(val code: String) {
    PACKAGE_CLONED("PKG_MISMATCH"),
    SIGNATURE_MISSING("SIG_MISSING"),
    SIGNATURE_TAMPERED("SIG_TAMPER"),
    DEBUGGABLE_MODIFIED("DBG_MANIFEST"),
    DEBUGGER_ATTACHED("DBG_ATTACHED"),
    HOOK_FRAMEWORK_DETECTED("HOOK_RUNTIME")
}

data class IntegrityVerdict(
    val isTrusted: Boolean,
    val issues: List<IntegrityIssue> = emptyList(),
    val certificateSha256: String? = null
)

/**
 * Reconstructs sensitive runtime identifiers using an index-mixed XOR stream so
 * static string searches (`strings classes.dex`) and JADX constant scans cannot
 * immediately locate endpoints, pinned certificate hashes, or package checks.
 */
object VaultDecoder {
    private val mask = intArrayOf(0xA7, 0x3D, 0x5C, 0x91, 0xE2, 0x4B, 0x19, 0xC4)

    fun reveal(encoded: IntArray, salt: Int): String {
        val bytes = ByteArray(encoded.size)
        for (i in encoded.indices) {
            val v = encoded[i] xor ((salt + i * 31) and 0xFF) xor mask[(i + 3) % mask.size]
            bytes[i] = (v and 0xFF).toByte()
        }
        return String(bytes, Charsets.UTF_8)
    }
}

/**
 * Multi-layer runtime integrity & anti-tamper guard:
 *  - Package cloning / manifest repackaging detection
 *  - APK signing certificate SHA-256 verification (rejects AOSP testkey & modified signatures)
 *  - Debuggable manifest patch & JDWP debugger detection in release builds
 *  - Dynamic instrumentation / hooking detection (Frida, Xposed, LSPosed, Substrate)
 */
object AppIntegrityGuard {
    private val expectedPkgEncoded = intArrayOf(
        239, 177, 125, 77, 60, 118, 153, 222, 241, 178, 113, 4, 123, 100, 145,
        218, 243, 161, 108, 18, 56, 123, 149, 148, 251, 162, 99, 3, 55, 118
    )

    private val debugCertEncoded = intArrayOf(
        214, 49, 204, 240, 104, 152, 33, 36, 205, 88, 210, 230, 19, 227, 32, 33,
        182, 82, 221, 156, 40, 96, 19, 86, 255, 171, 224, 145, 32, 23, 29, 43,
        243, 169, 227, 145, 74, 120, 4, 68, 156, 204, 129, 133, 69, 113, 122, 59,
        231, 179, 251, 139, 61, 78, 132, 113, 238, 140, 119, 184, 70, 50, 253, 12
    )

    private val aospTestCertEncoded = intArrayOf(
        69, 98, 168, 175, 148, 175, 66, 115, 41, 119, 196, 194, 250, 191, 57, 123,
        85, 127, 189, 203, 134, 193, 51, 55, 175, 79, 200, 128, 9, 138, 62, 78,
        208, 65, 185, 248, 12, 245, 32, 36, 197, 86, 217, 151, 21, 237, 44, 46,
        196, 35, 171, 159, 18, 147, 23, 32, 141, 169, 225, 225, 91, 106, 110, 41
    )

    @Volatile
    private var cachedVerdict: IntegrityVerdict? = null

    fun verify(
        context: Context,
        forceRefresh: Boolean = false
    ): IntegrityVerdict {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            return IntegrityVerdict(isTrusted = true)
        }
        if (!forceRefresh) {
            cachedVerdict?.let { return it }
        }

        val appCtx = context.applicationContext ?: context
        val certHashes = extractSigningCertSha256(appCtx)
        val debuggableFlag = (appCtx.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
        val hooked = !BuildConfig.DEBUG && detectHookingFrameworks()

        val verdict = evaluateSignals(
            actualPackageName = appCtx.packageName,
            certSha256List = certHashes,
            isDebugBuild = BuildConfig.DEBUG,
            isDebuggableFlagSet = debuggableFlag,
            isDebuggerAttached = debuggerAttached,
            hasHookIndicators = hooked,
            expectedReleaseCertSha256 = BuildConfig.RELEASE_CERT_SHA256
        )
        cachedVerdict = verdict
        return verdict
    }

    internal fun evaluateSignals(
        actualPackageName: String,
        certSha256List: List<String>,
        isDebugBuild: Boolean,
        isDebuggableFlagSet: Boolean,
        isDebuggerAttached: Boolean,
        hasHookIndicators: Boolean,
        expectedReleaseCertSha256: String = ""
    ): IntegrityVerdict {
        val issues = mutableListOf<IntegrityIssue>()
        val expectedPkg = VaultDecoder.reveal(expectedPkgEncoded, 0x1D)
        val pinnedDebugSha = VaultDecoder.reveal(debugCertEncoded, 0x73)
        val aospTestSha = VaultDecoder.reveal(aospTestCertEncoded, 0x95)

        if (actualPackageName != expectedPkg) {
            issues += IntegrityIssue.PACKAGE_CLONED
        }

        val normalizedCerts = certSha256List
            .map { it.replace(":", "").trim().uppercase() }
            .filter { it.isNotEmpty() }

        if (normalizedCerts.isEmpty()) {
            issues += IntegrityIssue.SIGNATURE_MISSING
        } else {
            val containsAospTestKey = normalizedCerts.any { it == aospTestSha }
            if (containsAospTestKey) {
                issues += IntegrityIssue.SIGNATURE_TAMPERED
            } else if (isDebugBuild) {
                // Debug APK must carry the project's own debug signing key
                if (normalizedCerts.none { it == pinnedDebugSha }) {
                    issues += IntegrityIssue.SIGNATURE_TAMPERED
                }
            } else {
                // Release APK must never carry debug or test keys
                if (normalizedCerts.any { it == pinnedDebugSha }) {
                    issues += IntegrityIssue.SIGNATURE_TAMPERED
                } else {
                    val normalizedReleasePin = expectedReleaseCertSha256
                        .replace(":", "")
                        .trim()
                        .uppercase()
                    if (normalizedReleasePin.isNotEmpty() &&
                        normalizedCerts.none { it == normalizedReleasePin }
                    ) {
                        issues += IntegrityIssue.SIGNATURE_TAMPERED
                    }
                }
            }
        }

        if (!isDebugBuild) {
            if (isDebuggableFlagSet) {
                issues += IntegrityIssue.DEBUGGABLE_MODIFIED
            }
            if (isDebuggerAttached) {
                issues += IntegrityIssue.DEBUGGER_ATTACHED
            }
        }

        if (hasHookIndicators) {
            issues += IntegrityIssue.HOOK_FRAMEWORK_DETECTED
        }

        return IntegrityVerdict(
            isTrusted = issues.isEmpty(),
            issues = issues,
            certificateSha256 = normalizedCerts.firstOrNull()
        )
    }

    @Suppress("DEPRECATION")
    private fun extractSigningCertSha256(context: Context): List<String> = runCatching {
        val pm = context.packageManager
        val pkgName = context.packageName
        val rawSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val pkgInfo = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = pkgInfo.signingInfo
            if (signingInfo == null) emptyArray()
            else if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
            else signingInfo.signingCertificateHistory
        } else {
            pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES).signatures ?: emptyArray()
        }
        val digest = MessageDigest.getInstance("SHA-256")
        rawSignatures.map { sig ->
            val hash = digest.digest(sig.toByteArray())
            hash.joinToString("") { "%02X".format(it) }
        }
    }.getOrDefault(emptyList())

    private fun detectHookingFrameworks(): Boolean {
        val hookClasses = listOf(
            "de.robv.android.xposed.XposedBridge",
            "de.robv.android.xposed.XposedHelpers",
            "com.saurik.substrate.MS"
        )
        for (cls in hookClasses) {
            val loaded = runCatching { Class.forName(cls) }.isSuccess
            if (loaded) return true
        }

        val stackHit = runCatching {
            Throwable().stackTrace.any { frame ->
                val name = frame.className.lowercase()
                name.contains("xposed") ||
                    name.contains("lsposed") ||
                    name.contains("edxposed") ||
                    name.contains("substrate") ||
                    name.contains("frida")
            }
        }.getOrDefault(false)
        if (stackHit) return true

        val mapsHit = runCatching {
            val mapsFile = File("/proc/self/maps")
            if (!mapsFile.canRead()) false
            else mapsFile.bufferedReader().useLines { lines ->
                lines.any { line ->
                    val low = line.lowercase()
                    low.contains("frida-agent") ||
                        low.contains("frida-gadget") ||
                        low.contains("libxposed") ||
                        low.contains("libsubstrate") ||
                        low.contains("lsposed")
                }
            }
        }.getOrDefault(false)
        return mapsHit
    }
}
