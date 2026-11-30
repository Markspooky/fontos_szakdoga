package hu.unicon.szakdoga.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class DataSourcePreferencesTest {

    @Test
    fun getMode_defaultsToOracleRest_whenUnset() {
        val prefs = FakeSharedPreferences()
        assertEquals(DataSourceMode.ORACLE_REST, DataSourcePreferences.getMode(prefs))
    }

    @Test
    fun setModeAndGetMode_roundTripsThroughProductionCode() {
        val prefs = FakeSharedPreferences()

        DataSourcePreferences.setMode(prefs, DataSourceMode.LOCAL_SQLITE)
        assertEquals(DataSourceMode.LOCAL_SQLITE, DataSourcePreferences.getMode(prefs))

        DataSourcePreferences.setMode(prefs, DataSourceMode.ORACLE_REST)
        assertEquals(DataSourceMode.ORACLE_REST, DataSourcePreferences.getMode(prefs))
    }

    @Test
    fun getMode_fallsBackToOracleRest_onCorruptedPreferenceValue() {
        val prefs = FakeSharedPreferences()
        prefs.edit().putString(DataSourcePreferences.KEY_DATA_SOURCE_MODE, "INVALID_MODE").apply()

        assertEquals(DataSourceMode.ORACLE_REST, DataSourcePreferences.getMode(prefs))
    }
}
