package hu.unicon.szakdoga.analytics

import org.junit.Assert.assertEquals
import org.junit.Test

class StopwatchTest {

    @Test
    fun elapsedNanos_computesExactMonotonicDifference() {
        var fakeNowNs = 1_000_000_000L
        val stopwatch = Stopwatch { fakeNowNs }

        fakeNowNs += 12_345_678L
        assertEquals(12_345_678L, stopwatch.elapsedNanos())
        assertEquals(12L, Stopwatch.nanosToMillis(stopwatch.elapsedNanos()))
    }
}
