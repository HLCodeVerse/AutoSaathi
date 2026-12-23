package com.example.domain

import com.example.data.local.SubscriptionPlanConfig

data class PlanEntitlements(
    val planCode: String,
    val planName: String,
    val maxStudents: Int, // 0 = unlimited
    val allowAi: Boolean,
    val allowRouteMap: Boolean,
    val allowReports: Boolean,
    val allowQrShare: Boolean,
    val allowCloudSync: Boolean,
    val allowBackup: Boolean,
    val isTrialFullAccess: Boolean
) {
    fun canAddStudent(currentActiveCount: Int): Boolean =
        maxStudents <= 0 || currentActiveCount < maxStudents
}

object PlanFeatureGate {
    fun resolve(
        subscriptionEval: SubscriptionEvaluation,
        activePlanCode: String,
        plans: List<SubscriptionPlanConfig>
    ): PlanEntitlements {
        // Active trial gives drivers full Premium experience before upgrading
        if (subscriptionEval.isTrial && !subscriptionEval.isReadOnly) {
            return PlanEntitlements(
                planCode = "trial",
                planName = "Trial (Full Access)",
                maxStudents = 0,
                allowAi = true,
                allowRouteMap = true,
                allowReports = true,
                allowQrShare = true,
                allowCloudSync = true,
                allowBackup = true,
                isTrialFullAccess = true
            )
        }

        val normalizedCode = activePlanCode.trim().lowercase()
        val matched = plans.firstOrNull { it.code.equals(normalizedCode, ignoreCase = true) }
            ?: SubscriptionPlanConfig.defaults().firstOrNull { it.code.equals(normalizedCode, ignoreCase = true) }
            ?: SubscriptionPlanConfig.defaults().firstOrNull { it.code == "premium" }
            ?: plans.first()

        return PlanEntitlements(
            planCode = matched.code,
            planName = matched.name,
            maxStudents = matched.maxStudents,
            allowAi = matched.allowAi,
            allowRouteMap = matched.allowRouteMap,
            allowReports = matched.allowReports,
            allowQrShare = matched.allowQrShare,
            allowCloudSync = matched.allowCloudSync,
            allowBackup = matched.allowBackup,
            isTrialFullAccess = false
        )
    }
}
