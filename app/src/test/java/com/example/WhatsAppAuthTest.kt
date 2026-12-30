package com.example

import com.example.data.remote.DriverEligibility
import com.example.data.remote.WhatsAppGatewayService
import com.example.domain.PhoneNumberHelper
import com.example.domain.SecurityUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppAuthTest {

    @Test
    fun normalizeTo10Digits_handlesVariousFormats() {
        // Standard 10 digits
        assertEquals("9876543210", PhoneNumberHelper.normalizeTo10Digits("9876543210"))

        // With +91 country prefix
        assertEquals("9876543210", PhoneNumberHelper.normalizeTo10Digits("+919876543210"))

        // With spaces and formatting
        assertEquals("9876543210", PhoneNumberHelper.normalizeTo10Digits("+91 98765 43210"))
        assertEquals("9876543210", PhoneNumberHelper.normalizeTo10Digits("98765-43210"))

        // With leading 0 (trunk prefix)
        assertEquals("9876543210", PhoneNumberHelper.normalizeTo10Digits("09876543210"))

        // With 91 prefix without plus
        assertEquals("9876543210", PhoneNumberHelper.normalizeTo10Digits("919876543210"))
    }

    @Test
    fun formatDisplay_formats10DigitsNicely() {
        assertEquals("+91 98765 43210", PhoneNumberHelper.formatDisplay("9876543210"))
        assertEquals("+91 98765 43210", PhoneNumberHelper.formatDisplay("+919876543210"))
        assertEquals("123", PhoneNumberHelper.formatDisplay("123"))
    }

    @Test
    fun derivePhoneSecret_isDeterministicAndSecure() {
        val phoneA = "9876543210"
        val phoneB = "9876543211"

        val secretA1 = SecurityUtils.derivePhoneSecret(phoneA)
        val secretA2 = SecurityUtils.derivePhoneSecret(phoneA)
        val secretB = SecurityUtils.derivePhoneSecret(phoneB)

        // Idempotent
        assertEquals(secretA1, secretA2)

        // Distinct across different phones
        assertNotEquals(secretA1, secretB)

        // Sufficient length and entropy for Supabase Auth password requirements
        assertTrue("Secret must be >= 16 chars", secretA1.length >= 16)
        assertTrue("Secret must contain lowercase", secretA1.any { it.isLowerCase() })
        assertTrue("Secret must contain uppercase", secretA1.any { it.isUpperCase() })
        assertTrue("Secret must contain digit", secretA1.any { it.isDigit() })
    }

    @Test
    fun generateSecureOtp_producesValid6Digits() {
        val otp = SecurityUtils.generateSecureOtp()
        assertEquals(6, otp.length)
        assertTrue("OTP must be all digits", otp.all { it.isDigit() })

        // Generate multiple to ensure diversity
        val otpSet = (1..10).map { SecurityUtils.generateSecureOtp() }.toSet()
        assertTrue("Multiple OTPs should not all be identical", otpSet.size > 1)
    }

    @Test
    fun driverEligibility_statesRepresentApprovalAndRegistration() {
        val approved = DriverEligibility.Approved("d-123", "Ramesh Sahu")
        assertEquals("d-123", approved.driverId)
        assertEquals("Ramesh Sahu", approved.driverName)

        val notRegistered = DriverEligibility.NotRegistered
        assertTrue(notRegistered is DriverEligibility)

        val blocked = DriverEligibility.NotApproved("Account suspended by admin")
        assertEquals("Account suspended by admin", blocked.message)

        val netErr = DriverEligibility.NetworkError("No internet connection")
        assertEquals("No internet connection", netErr.message)
    }

    @Test
    fun extractLogicalError_detectsGatewayFailurePayloads() {
        assertNull(WhatsAppGatewayService.extractLogicalError("""{"ok":true,"sent":true}"""))
        assertNull(WhatsAppGatewayService.extractLogicalError("""{"success":true,"status":"sent"}"""))
        assertEquals(
            "Instance disconnected",
            WhatsAppGatewayService.extractLogicalError("""{"ok":false,"message":"Instance disconnected"}""")
        )
        assertEquals(
            "Rate limited",
            WhatsAppGatewayService.extractLogicalError("""{"success":false,"error":"Rate limited"}""")
        )
        assertNull(WhatsAppGatewayService.extractLogicalError("plain ok"))
    }

    @Test
    fun toFriendlyErrorMessage_hidesRawPayloads() {
        assertEquals(
            "No internet connection. Check your network and try again.",
            WhatsAppGatewayService.toFriendlyErrorMessage("Unable to resolve host claude-kv0j.onrender.com")
        )
        assertEquals(
            "Request timed out. Please resend the code.",
            WhatsAppGatewayService.toFriendlyErrorMessage("Socket timeout after 30s")
        )
        val raw = WhatsAppGatewayService.toFriendlyErrorMessage("<html>502 Bad Gateway</html>")
        assertTrue(!raw.contains("<html"))
    }

    @Test
    fun remoteDriverUpsert_serializesCoreFieldsWithoutSyncCursorOrIsApproved() {
        val payload = com.example.data.remote.RemoteDriverUpsert(
            id = "driver-uuid-1",
            name = "Ramesh Sahu",
            phone = "9876543210",
            vehicleNo = "OD-02-AB-1234",
            upiId = "ramesh@upi",
            language = "en",
            createdAt = 1700000000000L,
            updatedAt = 1700000000000L,
            deletedAt = null,
            version = 1
        )
        val encoded = com.example.data.remote.SupabaseClientProvider.json.encodeToString(
            com.example.data.remote.RemoteDriverUpsert.serializer(),
            payload
        )
        assertTrue("Expected id in payload: $encoded", encoded.contains("\"id\":\"driver-uuid-1\""))
        assertTrue("Expected name in payload: $encoded", encoded.contains("\"name\":\"Ramesh Sahu\""))
        assertTrue("Expected phone in payload: $encoded", encoded.contains("\"phone\":\"9876543210\""))
        assertTrue("Expected vehicle_no in payload: $encoded", encoded.contains("\"vehicle_no\":\"OD-02-AB-1234\""))
        assertTrue("Expected upi_id in payload: $encoded", encoded.contains("\"upi_id\":\"ramesh@upi\""))
        assertTrue("Expected language in payload: $encoded", encoded.contains("\"language\":\"en\""))
        assertTrue("sync_cursor must be omitted: $encoded", !encoded.contains("sync_cursor"))
        assertTrue("is_approved must be omitted: $encoded", !encoded.contains("is_approved"))
    }

    @Test
    fun phoneEligibilityRpcResponse_decodesStatusBooleans() {
        val decoded = com.example.data.remote.SupabaseClientProvider.json.decodeFromString(
            com.example.data.remote.PhoneEligibilityRpcResponse.serializer(),
            """{"exists":true,"is_approved":false,"is_blocked":false,"is_deleted":false}"""
        )
        assertTrue(decoded.exists)
        assertTrue(!decoded.isApproved)
        assertTrue(!decoded.isBlocked)
        assertTrue(!decoded.isDeleted)
    }
}
