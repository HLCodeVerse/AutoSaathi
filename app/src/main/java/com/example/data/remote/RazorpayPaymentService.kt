package com.example.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Launch payload passed from ViewModel to the in-app Razorpay Checkout SDK.
 * Values come strictly from the `autosaathi-pay` Supabase Edge Function —
 * no custom payment server URL or Razorpay secret is stored in the app.
 */
@Serializable
data class RazorpayOrderResponse(
    @SerialName("payment_id") val paymentId: String = "",
    @SerialName("key_id") val keyId: String = "",
    @SerialName("order_id") val orderId: String = "",
    @SerialName("amount_paise") val amountPaise: Long = 0L,
    @SerialName("currency") val currency: String = "INR",
    @SerialName("plan_code") val planCode: String = "",
    @SerialName("plan_name") val planName: String = "",
    @SerialName("merchant_name") val merchantName: String = "AutoSaathi",
    @SerialName("description") val description: String = "",
    @SerialName("driver_name") val driverName: String = "",
    @SerialName("driver_email") val driverEmail: String = "",
    @SerialName("driver_phone") val driverPhone: String = ""
)

