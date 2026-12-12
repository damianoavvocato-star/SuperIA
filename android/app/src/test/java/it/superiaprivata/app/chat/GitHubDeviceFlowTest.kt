package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GitHubDeviceFlowTest {
    @Test fun parsesDeviceAuthorizationResponse() {
        val result = GitHubDeviceFlow.parseDeviceCode(
            """{"device_code":"opaque-device","user_code":"ABCD-1234","verification_uri":"https://github.com/login/device","expires_in":900,"interval":5}"""
        )
        assertEquals("opaque-device", result.deviceCode)
        assertEquals("ABCD-1234", result.userCode)
        assertEquals("https://github.com/login/device", result.verificationUri)
        assertEquals(900L, result.expiresInSeconds)
        assertEquals(5L, result.intervalSeconds)
    }

    @Test fun rejectsUnexpectedVerificationHostAndExpiry() {
        assertThrows(IllegalArgumentException::class.java) {
            GitHubDeviceFlow.parseDeviceCode(
                """{"device_code":"x","user_code":"Y","verification_uri":"https://example.com","expires_in":900}"""
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            GitHubDeviceFlow.parseDeviceCode(
                """{"device_code":"x","user_code":"Y","verification_uri":"https://github.com/login/device","expires_in":10}"""
            )
        }
    }

    @Test fun parsesPendingAndApprovedOAuthResponses() {
        assertEquals("authorization_pending", GitHubDeviceFlow.parseOAuthError("""{"error":"authorization_pending"}"""))
        assertEquals("access-token-value", GitHubDeviceFlow.parseAccessToken("""{"access_token":"access-token-value"}"""))
        assertNull(GitHubDeviceFlow.parseAccessToken("""{"error":"authorization_pending"}"""))
    }
}
