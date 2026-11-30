package hu.unicon.szakdoga.analytics

/**
 * Monoton, nanoszekundum felbontású stopper.
 *
 * A [System.nanoTime] monoton óra: a rendszeridő átállítása (NTP szinkron, kézi állítás, időzóna)
 * nem torzítja a mérést, szemben a `System.currentTimeMillis()` faliórával.
 * Az óra injektálható, így a stopper determinisztikusan unit-tesztelhető.
 */
class Stopwatch(private val clock: () -> Long = System::nanoTime) {
    private val startNs: Long = clock()

    fun elapsedNanos(): Long = clock() - startNs

    companion object {
        const val NANOS_PER_MILLI = 1_000_000L

        fun nanosToMillis(nanos: Long): Long = nanos / NANOS_PER_MILLI
    }
}
