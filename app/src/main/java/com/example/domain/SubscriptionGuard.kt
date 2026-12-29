package com.example.domain

import com.example.config.SupabaseConfig
import kotlin.math.ceil

object SubscriptionGuard {
    private const val MS_PER_DAY = 86_400_000L
    private const val CLOCK_ROLLBACK_TOLERANCE_MS = 10 * 60 * 1000L // 10 minutes

    /**
     * Evaluates subscription state strictly using cached server time + monotonic clock delta.
     * Detects clock rollbacks and enforces one online check every 7 days.
     */
    fun evaluate(
        trialEndsAtMs: Long?,
        paidUntilMs: Long?,
        graceDays: Int = SupabaseConfig.DEFAULT_GRACE_DAYS,
        isBlocked: Boolean = false,
        lastServerTimeMs: Long?,
        lastServerElapsedRealtimeMs: Long?,
        currentDeviceTimeMs: Long,
        currentElapsedRealtimeMs: Long,
        lastOnlineCheckMs: Long?,
        isNewLocalAccount: Boolean = false,
        hasApprovedPayment: Boolean = false,
        integrityTrusted: Boolean = true
    ): SubscriptionEvaluation {
        if (isBlocked || !integrityTrusted) {
            return SubscriptionEvaluation(
                status = SubscriptionAccessStatus.BLOCKED,
                isReadOnly = true,
                daysRemaining = 0L,
                expiryEpochMs = paidUntilMs ?: trialEndsAtMs,
                isTrial = false,
                expiresSoon = true
            )
        }

        // Before first cloud sync of a brand-new offline setup, grant local trial window gracefully
        if (trialEndsAtMs == null && paidUntilMs == null && isNewLocalAccount) {
            return SubscriptionEvaluation(
                status = SubscriptionAccessStatus.TRIAL,
                isReadOnly = false,
                daysRemaining = SupabaseConfig.DEFAULT_TRIAL_DAYS.toLong(),
                expiryEpochMs = currentDeviceTimeMs + SupabaseConfig.DEFAULT_TRIAL_DAYS * MS_PER_DAY,
                isTrial = true,
                expiresSoon = false
            )
        }

        // Detect device clock rollback relative to last server sync snapshot
        val effectiveNowMs: Long = if (lastServerTimeMs != null && lastServerElapsedRealtimeMs != null) {
            val elapsedDelta = currentElapsedRealtimeMs - lastServerElapsedRealtimeMs
            if (elapsedDelta >= 0L) {
                val estimatedServerNow = lastServerTimeMs + elapsedDelta
                // If device clock is far behind server estimate, flag tampering
                if (currentDeviceTimeMs + CLOCK_ROLLBACK_TOLERANCE_MS < estimatedServerNow) {
                    return SubscriptionEvaluation(
                        status = SubscriptionAccessStatus.CLOCK_TAMPERED,
                        isReadOnly = true,
                        daysRemaining = 0L,
                        expiryEpochMs = maxOf(trialEndsAtMs ?: 0L, paidUntilMs ?: 0L).takeIf { it > 0L },
                        isTrial = !hasApprovedPayment && (paidUntilMs == null || paidUntilMs <= 0L),
                        expiresSoon = true
                    )
                }
                estimatedServerNow
            } else {
                // Device rebooted since last server check: trust device time only if not earlier than lastServerTimeMs
                if (currentDeviceTimeMs + CLOCK_ROLLBACK_TOLERANCE_MS < lastServerTimeMs) {
                    return SubscriptionEvaluation(
                        status = SubscriptionAccessStatus.CLOCK_TAMPERED,
                        isReadOnly = true,
                        daysRemaining = 0L,
                        expiryEpochMs = maxOf(trialEndsAtMs ?: 0L, paidUntilMs ?: 0L).takeIf { it > 0L },
                        isTrial = !hasApprovedPayment && (paidUntilMs == null || paidUntilMs <= 0L),
                        expiresSoon = true
                    )
                }
                currentDeviceTimeMs
            }
        } else {
            currentDeviceTimeMs
        }

        // Require one online check every 7 days once synced at least once
        if (lastOnlineCheckMs != null) {
            val maxOfflineMs = SupabaseConfig.MAX_OFFLINE_CHECK_DAYS * MS_PER_DAY
            if (effectiveNowMs - lastOnlineCheckMs > maxOfflineMs) {
                return SubscriptionEvaluation(
                    status = SubscriptionAccessStatus.ONLINE_CHECK_REQUIRED,
                    isReadOnly = true,
                    daysRemaining = 0L,
                    expiryEpochMs = maxOf(trialEndsAtMs ?: 0L, paidUntilMs ?: 0L).takeIf { it > 0L },
                    isTrial = false,
                    expiresSoon = true
                )
            }
        }

        val effectiveExpiry = maxOf(trialEndsAtMs ?: 0L, paidUntilMs ?: 0L)
        if (effectiveExpiry <= 0L) {
            return SubscriptionEvaluation(
                status = SubscriptionAccessStatus.TRIAL,
                isReadOnly = false,
                daysRemaining = SupabaseConfig.DEFAULT_TRIAL_DAYS.toLong(),
                expiryEpochMs = null,
                isTrial = true,
                expiresSoon = false
            )
        }

        // A driver with any paid expiry timestamp or approved payment is a paid member, never stuck on trial.
        val isTrial = !hasApprovedPayment && (paidUntilMs == null || paidUntilMs <= 0L)
        val graceEndMs = effectiveExpiry + graceDays * MS_PER_DAY
        val msLeft = effectiveExpiry - effectiveNowMs
        val daysLeft = if (msLeft > 0L) ceil(msLeft.toDouble() / MS_PER_DAY.toDouble()).toLong() else 0L

        return when {
            effectiveNowMs <= effectiveExpiry -> SubscriptionEvaluation(
                status = if (isTrial) SubscriptionAccessStatus.TRIAL else SubscriptionAccessStatus.ACTIVE,
                isReadOnly = false,
                daysRemaining = daysLeft,
                expiryEpochMs = effectiveExpiry,
                isTrial = isTrial,
                expiresSoon = daysLeft <= 7L
            )
            effectiveNowMs <= graceEndMs -> {
                val graceDaysLeft = ceil((graceEndMs - effectiveNowMs).toDouble() / MS_PER_DAY.toDouble()).toLong()
                SubscriptionEvaluation(
                    status = SubscriptionAccessStatus.GRACE,
                    isReadOnly = false,
                    daysRemaining = graceDaysLeft,
                    expiryEpochMs = effectiveExpiry,
                    isTrial = isTrial,
                    expiresSoon = true
                )
            }
            else -> SubscriptionEvaluation(
                status = SubscriptionAccessStatus.EXPIRED_READ_ONLY,
                isReadOnly = true,
                daysRemaining = 0L,
                expiryEpochMs = effectiveExpiry,
                isTrial = isTrial,
                expiresSoon = true
            )
        }
    }
}
