package com.example

import com.example.config.SupabaseConfig
import com.example.domain.SubscriptionAccessStatus
import com.example.domain.SubscriptionGuard
import com.example.security.AppIntegrityGuard
import com.example.security.IntegrityIssue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIntegrityGuardTest {
    private val legitimatePkg = "com.aistudio.schoolauto.odkxrq"
    private val debugSha256 = "4A69C11470070B89D27E393653203F5C1998A144FDC4F0BC5312F7D1D4E95C5D"
    private val aospTestSha256 = "A40DA80A59D170CAA950CF15C18C454D47A39B26989D8B640ECD745BA71BF5DC"
    private val uploadReleaseSha256 = "9F86D081884C7D659A2FEAA0C55AD015A3BF4F1B2B0B822CD15D6C15B0F00A08"

    @Test
    fun `vault decoder reconstructs supabase url and publishable key accurately`() {
        assertEquals("https://zrwqcigybfqelbtenenv.supabase.co", SupabaseConfig.SUPABASE_URL)
        assertTrue(SupabaseConfig.SUPABASE_PUBLISHABLE_KEY.startsWith("sb_publishable_"))
        assertEquals("sb_publishable_k9zWQrXpPeQzCZOU8TxNWg_Z0N7vckb", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY)
    }

    @Test
    fun `genuine debug and release signatures are trusted`() {
        val debugVerdict = AppIntegrityGuard.evaluateSignals(
            actualPackageName = legitimatePkg,
            certSha256List = listOf(debugSha256),
            isDebugBuild = true,
            isDebuggableFlagSet = true,
            isDebuggerAttached = false,
            hasHookIndicators = false
        )
        assertTrue(debugVerdict.isTrusted)
        assertTrue(debugVerdict.issues.isEmpty())

        val releaseVerdict = AppIntegrityGuard.evaluateSignals(
            actualPackageName = legitimatePkg,
            certSha256List = listOf(uploadReleaseSha256),
            isDebugBuild = false,
            isDebuggableFlagSet = false,
            isDebuggerAttached = false,
            hasHookIndicators = false,
            expectedReleaseCertSha256 = uploadReleaseSha256
        )
        assertTrue(releaseVerdict.isTrusted)
        assertTrue(releaseVerdict.issues.isEmpty())
    }

    @Test
    fun `repackaged cloned or tampered apk triggers integrity failure`() {
        val cloned = AppIntegrityGuard.evaluateSignals(
            actualPackageName = "com.mod.autosaathi.cracked",
            certSha256List = listOf(uploadReleaseSha256),
            isDebugBuild = false,
            isDebuggableFlagSet = false,
            isDebuggerAttached = false,
            hasHookIndicators = false
        )
        assertFalse(cloned.isTrusted)
        assertTrue(IntegrityIssue.PACKAGE_CLONED in cloned.issues)

        val testKeyResigned = AppIntegrityGuard.evaluateSignals(
            actualPackageName = legitimatePkg,
            certSha256List = listOf(aospTestSha256),
            isDebugBuild = false,
            isDebuggableFlagSet = false,
            isDebuggerAttached = false,
            hasHookIndicators = false
        )
        assertFalse(testKeyResigned.isTrusted)
        assertTrue(IntegrityIssue.SIGNATURE_TAMPERED in testKeyResigned.issues)

        val debugKeyInRelease = AppIntegrityGuard.evaluateSignals(
            actualPackageName = legitimatePkg,
            certSha256List = listOf(debugSha256),
            isDebugBuild = false,
            isDebuggableFlagSet = false,
            isDebuggerAttached = false,
            hasHookIndicators = false
        )
        assertFalse(debugKeyInRelease.isTrusted)
        assertTrue(IntegrityIssue.SIGNATURE_TAMPERED in debugKeyInRelease.issues)

        val debuggableAndHooked = AppIntegrityGuard.evaluateSignals(
            actualPackageName = legitimatePkg,
            certSha256List = listOf(uploadReleaseSha256),
            isDebugBuild = false,
            isDebuggableFlagSet = true,
            isDebuggerAttached = true,
            hasHookIndicators = true,
            expectedReleaseCertSha256 = uploadReleaseSha256
        )
        assertFalse(debuggableAndHooked.isTrusted)
        assertTrue(IntegrityIssue.DEBUGGABLE_MODIFIED in debuggableAndHooked.issues)
        assertTrue(IntegrityIssue.DEBUGGER_ATTACHED in debuggableAndHooked.issues)
        assertTrue(IntegrityIssue.HOOK_FRAMEWORK_DETECTED in debuggableAndHooked.issues)
    }

    @Test
    fun `untrusted integrity immediately blocks subscription access`() {
        val now = 1_750_000_000_000L
        val eval = SubscriptionGuard.evaluate(
            trialEndsAtMs = now + 86_400_000L * 3,
            paidUntilMs = now + 86_400_000L * 365,
            graceDays = 3,
            isBlocked = false,
            lastServerTimeMs = now,
            lastServerElapsedRealtimeMs = 1_000L,
            currentDeviceTimeMs = now,
            currentElapsedRealtimeMs = 1_000L,
            lastOnlineCheckMs = now,
            isNewLocalAccount = false,
            hasApprovedPayment = true,
            integrityTrusted = false
        )
        assertTrue(eval.isReadOnly)
        assertEquals(SubscriptionAccessStatus.BLOCKED, eval.status)
    }
}
