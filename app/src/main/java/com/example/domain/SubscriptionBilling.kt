package com.example.domain

import java.util.Locale
import kotlin.math.roundToLong

data class SubscriptionPriceBreakdown(
    val basePaise: Long,
    val gstPercent: Double,
    val gstPaise: Long,
    val totalPaise: Long,
    val monthlyEquivalentPaise: Long,
    val durationDays: Int,
    val referralBonusDays: Int
) {
    val hasGst: Boolean get() = gstPercent > 0.0 && gstPaise > 0L

    val gstLabel: String
        get() = SubscriptionBilling.formatGstPercent(gstPercent)
}

object SubscriptionBilling {

    fun calculateBreakdown(
        basePricePaise: Long,
        gstPercent: Double,
        durationDays: Int,
        referralBonusDays: Int = 0
    ): SubscriptionPriceBreakdown {
        val safeBase = basePricePaise.coerceAtLeast(0L)
        val safeDays = durationDays.coerceAtLeast(1)
        val safeGst = gstPercent.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0
        val gstPaise = if (safeGst > 0.0) {
            ((safeBase * safeGst) / 100.0).roundToLong().coerceAtLeast(0L)
        } else {
            0L
        }
        val totalPaise = safeBase + gstPaise
        val monthlyEquivalent = (totalPaise * 30L) / safeDays
        return SubscriptionPriceBreakdown(
            basePaise = safeBase,
            gstPercent = safeGst,
            gstPaise = gstPaise,
            totalPaise = totalPaise,
            monthlyEquivalentPaise = monthlyEquivalent,
            durationDays = safeDays,
            referralBonusDays = referralBonusDays.coerceAtLeast(0)
        )
    }

    fun formatGstPercent(gstPercent: Double): String {
        val safe = gstPercent.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0
        return if (safe % 1.0 == 0.0) {
            "${safe.toInt()}%"
        } else {
            val formatted = String.format(Locale.ENGLISH, "%.2f", safe)
                .trimEnd('0')
                .trimEnd('.')
            "$formatted%"
        }
    }
}
