package hu.unicon.szakdoga.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiClientTest {

    @Test
    fun `normalizeBaseUrl adds http scheme and trailing slash for bare LAN ip`() {
        assertEquals(
            "http://192.168.1.50:8080/api/",
            ApiClient.normalizeBaseUrl("192.168.1.50:8080/api")
        )
    }

    @Test
    fun `normalizeBaseUrl preserves https scheme and appends trailing slash`() {
        assertEquals(
            "https://oracle.unicon.local/ords/unicon/",
            ApiClient.normalizeBaseUrl("  https://oracle.unicon.local/ords/unicon  ")
        )
    }

    @Test
    fun `normalizeBaseUrl rejects empty and non-http schemes`() {
        assertNull(ApiClient.normalizeBaseUrl(""))
        assertNull(ApiClient.normalizeBaseUrl("   "))
        assertNull(ApiClient.normalizeBaseUrl("ftp://192.168.1.50/api/"))
        assertNull(ApiClient.normalizeBaseUrl("http://not a valid host"))
    }
}
