package hu.unicon.szakdoga.analytics

import hu.unicon.szakdoga.db.PerformanceMetricEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsManagerTest {

    @Test
    fun calculateSuccessRate_handlesZeroAndPartialCounts() {
        assertEquals(0.0, AnalyticsManager.calculateSuccessRate(total = 0, success = 0), 0.001)
        assertEquals(100.0, AnalyticsManager.calculateSuccessRate(total = 8, success = 8), 0.001)
        assertEquals(75.0, AnalyticsManager.calculateSuccessRate(total = 4, success = 3), 0.001)
    }

    @Test
    fun buildCsv_includesDurationNsAndEscapesQuotesAndFormulas() {
        val metrics = listOf(
            PerformanceMetricEntity(
                id = 1,
                operationType = "SEARCH_MATERIAL",
                dataSourceMode = "LOCAL_SQLITE",
                durationMs = 12,
                durationNs = 12_345_678L,
                isSuccess = true,
                queryText = "Gütermann \"120\"",
                timestamp = 1700000000000L,
            ),
            PerformanceMetricEntity(
                id = 2,
                operationType = "SEARCH_MATERIAL",
                dataSourceMode = "ORACLE_REST",
                durationMs = 210,
                durationNs = 210_000_000L,
                isSuccess = true,
                queryText = "=CMD|' /C calc'!A0",
                timestamp = 1700000001000L,
            ),
        )

        val csv = AnalyticsManager.buildCsv(metrics)
        val lines = csv.trimEnd().lines()

        assertEquals(AnalyticsManager.CSV_HEADER, lines[0])
        assertEquals(
            "1,1700000000000,SEARCH_MATERIAL,LOCAL_SQLITE,12,12345678,true,\"Gütermann \"\"120\"\"\"",
            lines[1],
        )
        // Képletinjekció ('=') aposztróffal semlegesítve
        assertTrue(lines[2].endsWith("\"'=CMD|' /C calc'!A0\""))
    }
}
