package hu.unicon.szakdoga.analytics

import android.content.Context
import hu.unicon.szakdoga.db.AppDatabase
import hu.unicon.szakdoga.db.PerformanceMetricEntity
import hu.unicon.szakdoga.repository.DataSourceMode
import java.util.concurrent.Executors

object AnalyticsManager {
    private val executor = Executors.newSingleThreadExecutor()

    const val CSV_HEADER = "ID,Timestamp,Operation,DataSourceMode,DurationMs,DurationNs,IsSuccess,QueryText"
    private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')

    /**
     * Művelet rögzítése nanoszekundumos időtartammal (`durationNs`).
     * A kompatibilitás miatt a kerekített ezredmásodperces érték (`durationMs`) is mentésre kerül.
     */
    fun trackOperation(
        context: Context,
        operationType: String,
        mode: DataSourceMode,
        durationNs: Long,
        isSuccess: Boolean,
        queryText: String? = null,
    ) {
        val safeNs = durationNs.coerceAtLeast(0L)
        val durationMs = Stopwatch.nanosToMillis(safeNs)
        executor.execute {
            try {
                val db = AppDatabase.getInstance(context)
                val metric = PerformanceMetricEntity(
                    operationType = operationType,
                    dataSourceMode = mode.name,
                    durationMs = durationMs,
                    durationNs = safeNs,
                    isSuccess = isSuccess,
                    queryText = queryText,
                    timestamp = System.currentTimeMillis(),
                )
                db.performanceMetricDao().insertMetric(metric)
            } catch (_: Exception) {
                // Background telemetry logging error should never disrupt user experience
            }
        }
    }

    fun getSummary(context: Context): AnalyticsSummary {
        val db = AppDatabase.getInstance(context)
        val dao = db.performanceMetricDao()

        val total = dao.getTotalCount()
        val success = dao.getSuccessCount()
        val failure = dao.getFailureCount()
        val successRate = calculateSuccessRate(total, success)

        val avgMaterialOracle = dao.getAverageDurationMs("SEARCH_MATERIAL", DataSourceMode.ORACLE_REST.name) ?: 0.0
        val avgMaterialSqlite = dao.getAverageDurationMs("SEARCH_MATERIAL", DataSourceMode.LOCAL_SQLITE.name) ?: 0.0

        val avgDocumentOracle = dao.getAverageDurationForOpsMs("GET_DOCUMENTS", "SEARCH_DOCUMENT", DataSourceMode.ORACLE_REST.name) ?: 0.0
        val avgDocumentSqlite = dao.getAverageDurationForOpsMs("GET_DOCUMENTS", "SEARCH_DOCUMENT", DataSourceMode.LOCAL_SQLITE.name) ?: 0.0

        return AnalyticsSummary(
            totalOperations = total,
            successCount = success,
            failureCount = failure,
            successRatePercent = successRate,
            avgMaterialOracleRestMs = avgMaterialOracle,
            avgMaterialLocalSqliteMs = avgMaterialSqlite,
            avgDocumentOracleRestMs = avgDocumentOracle,
            avgDocumentLocalSqliteMs = avgDocumentSqlite,
        )
    }

    fun generateCsvReport(context: Context): String {
        val db = AppDatabase.getInstance(context)
        val metrics = db.performanceMetricDao().getAllMetrics()
        return buildCsv(metrics)
    }

    /** Tiszta (Android-független) sikerességi arány számítás. */
    internal fun calculateSuccessRate(total: Int, success: Int): Double =
        if (total > 0) (success.toDouble() / total.toDouble()) * 100.0 else 0.0

    /** Tiszta (Android-független) CSV-generáló függvény – RFC 4180 idézőjel-escape és képletinjekció elleni védelemmel. */
    internal fun buildCsv(metrics: List<PerformanceMetricEntity>): String {
        val sb = StringBuilder()
        sb.append(CSV_HEADER).append('\n')
        for (m in metrics) {
            val escapedQuery = escapeCsvField(m.queryText.orEmpty())
            sb.append("${m.id},${m.timestamp},${m.operationType},${m.dataSourceMode},${m.durationMs},${m.durationNs},${m.isSuccess},$escapedQuery\n")
        }
        return sb.toString()
    }

    internal fun escapeCsvField(raw: String): String {
        val sanitized = if (raw.isNotEmpty() && raw[0] in FORMULA_PREFIXES) "'$raw" else raw
        val doubledQuotes = sanitized.replace("\"", "\"\"")
        return "\"$doubledQuotes\""
    }

    fun clearAll(context: Context) {
        executor.execute {
            try {
                AppDatabase.getInstance(context).performanceMetricDao().clearAllMetrics()
            } catch (_: Exception) {
            }
        }
    }
}

data class AnalyticsSummary(
    val totalOperations: Int,
    val successCount: Int,
    val failureCount: Int,
    val successRatePercent: Double,
    val avgMaterialOracleRestMs: Double,
    val avgMaterialLocalSqliteMs: Double,
    val avgDocumentOracleRestMs: Double,
    val avgDocumentLocalSqliteMs: Double,
)
