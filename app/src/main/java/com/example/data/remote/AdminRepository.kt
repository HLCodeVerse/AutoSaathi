package com.example.data.remote

import com.example.config.SupabaseConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.android.Android
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class AdminPaymentRow(
    val id: String,
    val driverId: String,
    val driverName: String,
    val driverPhone: String,
    val planCode: String,
    val planMonths: Int,
    val amountPaise: Long,
    val utr: String,
    val status: String,
    val receiptUrl: String?,
    val submittedAtIso: String?,
    val reviewedAtIso: String?
)

data class AdminDriverRow(
    val driverId: String,
    val name: String,
    val phone: String,
    val vehicleNo: String,
    val planCode: String,
    val trialEndsAtIso: String?,
    val paidUntilIso: String?,
    val isBlocked: Boolean
)

data class AdminOverviewData(
    val payments: List<AdminPaymentRow> = emptyList(),
    val drivers: List<AdminDriverRow> = emptyList(),
    val planConfig: RemotePlanConfig = RemotePlanConfig(),
    val plans: List<RemoteSubscriptionPlan> = emptyList(),
    val aiModels: List<RemoteAiModel> = emptyList(),
    val classes: List<RemoteSchoolClass> = emptyList(),
    val locations: List<RemotePickupLocation> = emptyList()
)

@Serializable
private data class AdminPlanConfigUpdate(
    @SerialName("owner_upi_id") val ownerUpiId: String,
    @SerialName("owner_name") val ownerName: String,
    @SerialName("monthly_price_paise") val monthlyPricePaise: Long,
    @SerialName("trial_days") val trialDays: Int,
    @SerialName("grace_days") val graceDays: Int
)

/**
 * Owner/Admin repository wrapping every SECURITY DEFINER RPC and admin-RLS table
 * defined in `supabase_schema.sql` inside the isolated `autosaathi` schema.
 *
 * Security: All authorization is strictly enforced server-side by Postgres RLS and
 * `autosaathi.is_admin()`. This client never hardcodes admin credentials or IDs.
 */
class AdminRepository(
    private val client: SupabaseClient
) {
    suspend fun checkIsAdmin(): Boolean = withContext(Dispatchers.IO) {
        if (client.auth.currentSessionOrNull() == null) return@withContext false
        runCatching {
            client.postgrest.rpc("is_admin") {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }.decodeAs<Boolean>()
        }.getOrDefault(false)
    }

    suspend fun loadOverview(): Result<AdminOverviewData> = withContext(Dispatchers.IO) {
        runCatching {
            val driversList = runCatching {
                client.from("drivers").select().decodeList<RemoteDriver>()
            }.getOrDefault(emptyList())
            val driverById = driversList.associateBy { it.id }

            val paymentsRaw = runCatching {
                client.from("subscription_payments").select().decodeList<RemoteSubscriptionPayment>()
            }.getOrDefault(emptyList())

            val subsRaw = runCatching {
                client.from("subscriptions").select().decodeList<RemoteSubscription>()
            }.getOrDefault(emptyList())
            val subByDriver = subsRaw.associateBy { it.driverId }

            val planCfg = runCatching {
                client.from("plan_config").select {
                    filter { eq("id", 1) }
                }.decodeList<RemotePlanConfig>().firstOrNull()
            }.getOrNull() ?: RemotePlanConfig()

            val plans = runCatching {
                client.from("subscription_plans").select().decodeList<RemoteSubscriptionPlan>()
                    .sortedBy { it.sortOrder }
            }.getOrDefault(emptyList())

            val models = runCatching {
                client.from("ai_models").select().decodeList<RemoteAiModel>()
                    .sortedWith(compareByDescending<RemoteAiModel> { it.isDefault }.thenBy { it.sortOrder })
            }.getOrDefault(emptyList())

            val classes = runCatching {
                client.from("school_classes").select().decodeList<RemoteSchoolClass>()
                    .sortedBy { it.sortOrder }
            }.getOrDefault(emptyList())

            val locations = runCatching {
                client.from("pickup_locations").select().decodeList<RemotePickupLocation>()
                    .sortedBy { it.name.lowercase() }
            }.getOrDefault(emptyList())

            val paymentRows = paymentsRaw
                .sortedByDescending { it.submittedAt.orEmpty() }
                .map { p ->
                    val d = driverById[p.driverId]
                    AdminPaymentRow(
                        id = p.id,
                        driverId = p.driverId,
                        driverName = d?.name?.ifBlank { "Unnamed Driver" } ?: "Driver",
                        driverPhone = d?.phone.orEmpty(),
                        planCode = p.planCode,
                        planMonths = p.planMonths,
                        amountPaise = p.amountPaise,
                        utr = p.utr,
                        status = p.status,
                        receiptUrl = p.receiptUrl,
                        submittedAtIso = p.submittedAt,
                        reviewedAtIso = p.reviewedAt
                    )
                }

            val allDriverIds = (driversList.map { it.id } + subsRaw.map { it.driverId }).distinct()
            val driverRows = allDriverIds.map { id ->
                val d = driverById[id]
                val s = subByDriver[id]
                AdminDriverRow(
                    driverId = id,
                    name = d?.name?.ifBlank { "Unnamed Driver" } ?: "Driver",
                    phone = d?.phone.orEmpty(),
                    vehicleNo = d?.vehicleNo.orEmpty(),
                    planCode = s?.planCode ?: "premium",
                    trialEndsAtIso = s?.trialEndsAt,
                    paidUntilIso = s?.paidUntil,
                    isBlocked = s?.isBlocked ?: false
                )
            }.sortedBy { it.name.lowercase() }

            AdminOverviewData(
                payments = paymentRows,
                drivers = driverRows,
                planConfig = planCfg,
                plans = plans,
                aiModels = models,
                classes = classes,
                locations = locations
            )
        }
    }

    suspend fun fetchReceiptBytes(receiptUrl: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val accessToken = client.auth.currentSessionOrNull()?.accessToken
                ?.takeIf { it.isNotBlank() }
                ?: error("Missing session")
            val http = HttpClient(Android)
            try {
                val res = http.get(receiptUrl) {
                    header("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY)
                    header("Authorization", "Bearer $accessToken")
                }
                if (!res.status.isSuccess()) {
                    error("Could not load receipt (${res.status.value})")
                }
                res.body<ByteArray>()
            } finally {
                http.close()
            }
        }
    }

    suspend fun approvePayment(paymentId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest.rpc(
                function = "admin_approve_payment",
                parameters = buildJsonObject { put("p_payment_id", paymentId) }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }.decodeAs<String>()
        }
    }

    suspend fun rejectPayment(paymentId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest.rpc(
                function = "admin_reject_payment",
                parameters = buildJsonObject { put("p_payment_id", paymentId) }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }.decodeAs<String>()
        }
    }

    suspend fun setDriverBlocked(driverId: String, blocked: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest.rpc(
                function = "admin_set_driver_blocked",
                parameters = buildJsonObject {
                    put("p_driver_id", driverId)
                    put("p_blocked", blocked)
                }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }
            Unit
        }
    }

    suspend fun extendDriverTrial(driverId: String, days: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest.rpc(
                function = "admin_extend_driver_trial",
                parameters = buildJsonObject {
                    put("p_driver_id", driverId)
                    put("p_days", days.coerceAtLeast(1))
                }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }
            Unit
        }
    }

    suspend fun setDriverPlan(driverId: String, planCode: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest.rpc(
                function = "admin_set_driver_plan",
                parameters = buildJsonObject {
                    put("p_driver_id", driverId)
                    put("p_plan_code", planCode.trim().lowercase())
                }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }
            Unit
        }
    }

    suspend fun updatePlanConfig(
        ownerUpiId: String,
        ownerName: String,
        monthlyPricePaise: Long,
        trialDays: Int,
        graceDays: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.from("plan_config").update(
                AdminPlanConfigUpdate(
                    ownerUpiId = ownerUpiId.trim(),
                    ownerName = ownerName.trim().ifBlank { "AutoSaathi" },
                    monthlyPricePaise = monthlyPricePaise.coerceAtLeast(0L),
                    trialDays = trialDays.coerceAtLeast(0),
                    graceDays = graceDays.coerceAtLeast(0)
                )
            ) {
                filter { eq("id", 1) }
            }
            Unit
        }
    }

    suspend fun upsertPlan(
        code: String,
        name: String,
        description: String,
        pricePaise: Long,
        durationDays: Int,
        badge: String,
        maxStudents: Int,
        allowAi: Boolean,
        allowRouteMap: Boolean,
        allowReports: Boolean,
        allowQrShare: Boolean,
        allowCloudSync: Boolean,
        allowBackup: Boolean,
        features: List<String>,
        sortOrder: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest.rpc(
                function = "admin_add_plan",
                parameters = buildJsonObject {
                    put("p_code", code.trim().lowercase())
                    put("p_name", name.trim())
                    put("p_description", description.trim())
                    put("p_price_paise", pricePaise.coerceAtLeast(0L))
                    put("p_duration_days", durationDays.coerceAtLeast(1))
                    put("p_badge", badge.trim())
                    put("p_max_students", maxStudents.coerceAtLeast(0))
                    put("p_allow_ai", allowAi)
                    put("p_allow_route_map", allowRouteMap)
                    put("p_allow_reports", allowReports)
                    put("p_allow_qr_share", allowQrShare)
                    put("p_allow_cloud_sync", allowCloudSync)
                    put("p_allow_backup", allowBackup)
                    put("p_features", JsonArray(features.map { JsonPrimitive(it.trim()) }))
                    put("p_sort_order", sortOrder)
                }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }
            Unit
        }
    }

    suspend fun addAiModel(modelId: String, displayName: String, makeDefault: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest.rpc(
                function = "admin_add_ai_model",
                parameters = buildJsonObject {
                    put("p_model_id", modelId.trim())
                    put("p_display_name", displayName.trim())
                    put("p_make_default", makeDefault)
                }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }
            Unit
        }
    }

    suspend fun setDefaultAiModel(modelId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest.rpc(
                function = "admin_set_default_ai_model",
                parameters = buildJsonObject { put("p_model_id", modelId.trim()) }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }
            Unit
        }
    }

    suspend fun addSchoolClass(name: String, sortOrder: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest.rpc(
                function = "admin_add_class",
                parameters = buildJsonObject {
                    put("p_name", name.trim())
                    put("p_sort_order", sortOrder)
                }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }
            Unit
        }
    }

    suspend fun addPickupLocation(
        name: String,
        area: String,
        lat: Double?,
        lng: Double?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            client.postgrest.rpc(
                function = "admin_add_location",
                parameters = buildJsonObject {
                    put("p_name", name.trim())
                    put("p_area", area.trim())
                    if (lat != null) put("p_lat", lat)
                    if (lng != null) put("p_lng", lng)
                }
            ) {
                schema = SupabaseConfig.SUPABASE_SCHEMA
            }
            Unit
        }
    }
}
