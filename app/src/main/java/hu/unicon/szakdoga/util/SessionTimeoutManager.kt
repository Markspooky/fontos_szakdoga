package hu.unicon.szakdoga.util

import android.app.Dialog
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Window
import java.util.Locale
import kotlin.math.ceil

/**
 * Központi, alacsony erőforrás-igényű munkamenet-időzítő (10 perces inaktivitási auto-logout).
 *
 * Egyetlen monoton óra-időbélyeget ([SystemClock.elapsedRealtime]) tárol, és kizárólag akkor
 * futtat másodpercenkénti UI-frissítést, amikor egy hitelesített képernyő előtérben van.
 */
object SessionTimeoutManager {

    const val DEFAULT_TIMEOUT_MS = 10 * 60 * 1000L
    const val WARNING_THRESHOLD_SECONDS = 60
    const val CRITICAL_THRESHOLD_SECONDS = 30
    private const val TICK_INTERVAL_MS = 1_000L
    private const val MOVE_THROTTLE_MS = 500L

    enum class TimerVisualState {
        NORMAL,
        WARNING,
        CRITICAL,
    }

    interface Listener {
        fun onTimerTick(remainingSeconds: Int, formattedText: String, state: TimerVisualState)
        fun onSessionExpired()
    }

    var timeoutDurationMs: Long = DEFAULT_TIMEOUT_MS
    var clockMs: () -> Long = { SystemClock.elapsedRealtime() }

    private val mainHandler: Handler by lazy { Handler(Looper.getMainLooper()) }
    private var lastInteractionRealtimeMs: Long = 0L
    private var isRunning: Boolean = false
    private var activeListener: Listener? = null

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val listener = activeListener ?: return
            val elapsed = (clockMs() - lastInteractionRealtimeMs).coerceAtLeast(0L)
            if (elapsed >= timeoutDurationMs) {
                stop()
                listener.onSessionExpired()
                return
            }
            val remainingSeconds = computeRemainingSeconds(elapsed, timeoutDurationMs)
            listener.onTimerTick(
                remainingSeconds = remainingSeconds,
                formattedText = formatMmSs(remainingSeconds),
                state = resolveVisualState(remainingSeconds),
            )
            mainHandler.postDelayed(this, TICK_INTERVAL_MS)
        }
    }

    fun startOrReset() {
        lastInteractionRealtimeMs = clockMs()
        isRunning = true
        if (activeListener != null) {
            rescheduleTicksAndNotifyNow()
        }
    }

    fun stop() {
        isRunning = false
        lastInteractionRealtimeMs = 0L
        mainHandler.removeCallbacks(tickRunnable)
    }

    fun onUserInteraction(isContinuousMove: Boolean = false) {
        if (!isRunning) return
        val now = clockMs()
        if (isContinuousMove && (now - lastInteractionRealtimeMs) < MOVE_THROTTLE_MS) {
            return
        }
        lastInteractionRealtimeMs = now
        if (activeListener != null) {
            rescheduleTicksAndNotifyNow()
        }
    }

    fun attachListener(listener: Listener, isLoggedIn: Boolean) {
        if (!isLoggedIn) {
            stop()
            activeListener = null
            return
        }
        activeListener = listener
        if (!isRunning || lastInteractionRealtimeMs == 0L) {
            lastInteractionRealtimeMs = clockMs()
            isRunning = true
        }

        val elapsed = (clockMs() - lastInteractionRealtimeMs).coerceAtLeast(0L)
        if (elapsed >= timeoutDurationMs) {
            stop()
            activeListener = null
            listener.onSessionExpired()
            return
        }
        rescheduleTicksAndNotifyNow()
    }

    fun detachListener(listener: Listener) {
        if (activeListener === listener) {
            activeListener = null
            mainHandler.removeCallbacks(tickRunnable)
        }
    }

    private fun rescheduleTicksAndNotifyNow() {
        mainHandler.removeCallbacks(tickRunnable)
        val listener = activeListener ?: return
        val elapsed = (clockMs() - lastInteractionRealtimeMs).coerceAtLeast(0L)
        val remainingSeconds = computeRemainingSeconds(elapsed, timeoutDurationMs)
        listener.onTimerTick(
            remainingSeconds = remainingSeconds,
            formattedText = formatMmSs(remainingSeconds),
            state = resolveVisualState(remainingSeconds),
        )
        mainHandler.postDelayed(tickRunnable, TICK_INTERVAL_MS)
    }

    fun computeRemainingSeconds(elapsedMs: Long, timeoutMs: Long = DEFAULT_TIMEOUT_MS): Int {
        val remainingMs = (timeoutMs - elapsedMs).coerceAtLeast(0L)
        val maxSeconds = (timeoutMs / 1_000L).toInt()
        return ceil(remainingMs / 1_000.0).toInt().coerceIn(0, maxSeconds)
    }

    fun resolveVisualState(remainingSeconds: Int): TimerVisualState = when {
        remainingSeconds <= CRITICAL_THRESHOLD_SECONDS -> TimerVisualState.CRITICAL
        remainingSeconds <= WARNING_THRESHOLD_SECONDS -> TimerVisualState.WARNING
        else -> TimerVisualState.NORMAL
    }

    fun formatMmSs(remainingSeconds: Int): String {
        val clamped = remainingSeconds.coerceAtLeast(0)
        val minutes = clamped / 60
        val seconds = clamped % 60
        return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    }
}

/**
 * Felugró [Dialog] ablakok érintéseit és billentyűleütéseit is beköti az inaktivitási időzítőbe,
 * így dialógusban való gépelés vagy böngészés közben sem jár le a munkamenet.
 */
fun Dialog.watchUserInteraction() {
    val win: Window = window ?: return
    val delegate: Window.Callback = win.callback ?: return
    if (delegate is InteractionWatchingWindowCallback) return
    win.callback = InteractionWatchingWindowCallback(delegate)
}

private class InteractionWatchingWindowCallback(
    private val delegate: Window.Callback,
) : Window.Callback by delegate {

    override fun dispatchTouchEvent(event: MotionEvent?): Boolean {
        SessionTimeoutManager.onUserInteraction(
            isContinuousMove = event?.actionMasked == MotionEvent.ACTION_MOVE,
        )
        return delegate.dispatchTouchEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
        SessionTimeoutManager.onUserInteraction(isContinuousMove = false)
        return delegate.dispatchKeyEvent(event)
    }

    override fun onProvideKeyboardShortcuts(
        data: MutableList<android.view.KeyboardShortcutGroup>?,
        menu: android.view.Menu?,
        deviceId: Int,
    ) {
        delegate.onProvideKeyboardShortcuts(data, menu, deviceId)
    }

    @androidx.annotation.RequiresApi(android.os.Build.VERSION_CODES.O)
    override fun onPointerCaptureChanged(hasCapture: Boolean) {
        delegate.onPointerCaptureChanged(hasCapture)
    }
}
