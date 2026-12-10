package hu.unicon.szakdoga.util

import hu.unicon.szakdoga.util.SessionTimeoutManager.TimerVisualState
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionTimeoutManagerTest {

    @Test
    fun computeRemainingSeconds_roundsUpPartialSecondsAndClampsBounds() {
        val tenMinMs = SessionTimeoutManager.DEFAULT_TIMEOUT_MS
        assertEquals(600, SessionTimeoutManager.computeRemainingSeconds(0L, tenMinMs))
        assertEquals(600, SessionTimeoutManager.computeRemainingSeconds(100L, tenMinMs))
        assertEquals(599, SessionTimeoutManager.computeRemainingSeconds(1_000L, tenMinMs))
        assertEquals(60, SessionTimeoutManager.computeRemainingSeconds(540_000L, tenMinMs))
        assertEquals(30, SessionTimeoutManager.computeRemainingSeconds(570_000L, tenMinMs))
        assertEquals(1, SessionTimeoutManager.computeRemainingSeconds(599_900L, tenMinMs))
        assertEquals(0, SessionTimeoutManager.computeRemainingSeconds(600_000L, tenMinMs))
        assertEquals(0, SessionTimeoutManager.computeRemainingSeconds(650_000L, tenMinMs))
    }

    @Test
    fun resolveVisualState_switchesToWarningAt60sAndCriticalAt30s() {
        assertEquals(TimerVisualState.NORMAL, SessionTimeoutManager.resolveVisualState(600))
        assertEquals(TimerVisualState.NORMAL, SessionTimeoutManager.resolveVisualState(61))
        assertEquals(TimerVisualState.WARNING, SessionTimeoutManager.resolveVisualState(60))
        assertEquals(TimerVisualState.WARNING, SessionTimeoutManager.resolveVisualState(31))
        assertEquals(TimerVisualState.CRITICAL, SessionTimeoutManager.resolveVisualState(30))
        assertEquals(TimerVisualState.CRITICAL, SessionTimeoutManager.resolveVisualState(1))
        assertEquals(TimerVisualState.CRITICAL, SessionTimeoutManager.resolveVisualState(0))
    }

    @Test
    fun formatMmSs_formatsZeroPaddedMinutesAndSeconds() {
        assertEquals("10:00", SessionTimeoutManager.formatMmSs(600))
        assertEquals("09:59", SessionTimeoutManager.formatMmSs(599))
        assertEquals("01:00", SessionTimeoutManager.formatMmSs(60))
        assertEquals("00:30", SessionTimeoutManager.formatMmSs(30))
        assertEquals("00:05", SessionTimeoutManager.formatMmSs(5))
        assertEquals("00:00", SessionTimeoutManager.formatMmSs(0))
    }
}
