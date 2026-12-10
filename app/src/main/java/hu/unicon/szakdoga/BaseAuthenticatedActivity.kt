package hu.unicon.szakdoga

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import hu.unicon.szakdoga.api.UserSession
import hu.unicon.szakdoga.util.SessionTimeoutManager
import hu.unicon.szakdoga.util.SessionTimeoutManager.TimerVisualState

/**
 * Közös ősosztály a bejelentkezett képernyőkhöz:
 * - minden érintést és billentyűleütést (pl. USB vonalkódolvasó) továbbít a [SessionTimeoutManager]-nek
 *   anélkül, hogy elnyelné az eseményt;
 * - frissíti a fejlécbeli visszaszámlálót (főképernyőn folyamatosan, alképernyőkön az utolsó 60 mp-ben
 *   figyelmeztető sávként);
 * - 10 perc tétlenség után biztonságosan kijelentkeztet és visszairányít a [LoginActivity]-re.
 */
abstract class BaseAuthenticatedActivity : AppCompatActivity(), SessionTimeoutManager.Listener {

    private var floatingWarningPill: TextView? = null

    override fun onResume() {
        super.onResume()
        SessionTimeoutManager.attachListener(this, UserSession.isLoggedIn(this))
    }

    override fun onPause() {
        SessionTimeoutManager.detachListener(this)
        super.onPause()
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        SessionTimeoutManager.onUserInteraction(
            isContinuousMove = ev?.actionMasked == MotionEvent.ACTION_MOVE,
        )
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        SessionTimeoutManager.onUserInteraction(isContinuousMove = false)
        return super.dispatchKeyEvent(event)
    }

    @SuppressLint("SetTextI18n")
    override fun onTimerTick(
        remainingSeconds: Int,
        formattedText: String,
        state: TimerVisualState,
    ) {
        val headerContainer = findViewById<View>(R.id.sessionTimerContainer)
        val headerText = findViewById<TextView>(R.id.tvSessionTimer)
        val headerIcon = findViewById<ImageView>(R.id.ivSessionTimerIcon)

        if (headerContainer != null && headerText != null) {
            headerContainer.visibility = View.VISIBLE
            headerText.text = formattedText
            applyPillColors(headerContainer, headerText, headerIcon, state)
        } else {
            updateFloatingWarningOverlay(formattedText, state)
        }
    }

    override fun onSessionExpired() {
        UserSession.logout(this)
        Toast.makeText(
            this,
            "Inaktivitás miatt automatikusan kijelentkeztetve",
            Toast.LENGTH_LONG,
        ).show()
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun applyPillColors(
        container: View,
        textView: TextView,
        iconView: ImageView?,
        state: TimerVisualState,
    ) {
        val (textColorRes, bgColorRes, strokeColorRes) = resolveStateColorRes(state)
        val textColor = ContextCompat.getColor(this, textColorRes)
        val bgColor = ContextCompat.getColor(this, bgColorRes)
        val strokeColor = ContextCompat.getColor(this, strokeColorRes)

        textView.setTextColor(textColor)
        iconView?.setColorFilter(
            if (state == TimerVisualState.NORMAL) {
                ContextCompat.getColor(this, R.color.primary_light)
            } else {
                textColor
            },
        )
        val density = resources.displayMetrics.density
        (container.background?.mutate() as? GradientDrawable)?.apply {
            setColor(bgColor)
            setStroke((1f * density).toInt().coerceAtLeast(1), strokeColor)
        }
    }

    @SuppressLint("SetTextI18n")
    private fun updateFloatingWarningOverlay(formattedText: String, state: TimerVisualState) {
        if (state == TimerVisualState.NORMAL) {
            floatingWarningPill?.visibility = View.GONE
            return
        }
        val contentRoot = findViewById<ViewGroup>(android.R.id.content) ?: return
        val pill = floatingWarningPill ?: createFloatingWarningPill(contentRoot).also {
            floatingWarningPill = it
        }
        pill.text = "Kijelentkezés: $formattedText"
        applyPillColors(pill, pill, null, state)
        pill.visibility = View.VISIBLE
    }

    private fun createFloatingWarningPill(parent: ViewGroup): TextView {
        val density = resources.displayMetrics.density
        return TextView(this).apply {
            background = ContextCompat.getDrawable(context, R.drawable.bg_timer_pill)?.mutate()
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 12.5f
            val padH = (12 * density).toInt()
            val padV = (6 * density).toInt()
            setPadding(padH, padV, padH, padV)
            elevation = 10f * density
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL,
            ).apply {
                topMargin = (52 * density).toInt()
            }
            parent.addView(this)
        }
    }

    private fun resolveStateColorRes(state: TimerVisualState): Triple<Int, Int, Int> = when (state) {
        TimerVisualState.NORMAL -> Triple(
            R.color.text_muted,
            R.color.surface_card,
            R.color.surface_card_stroke,
        )
        TimerVisualState.WARNING -> Triple(
            R.color.accent_warning,
            R.color.accent_warning_bg,
            R.color.accent_warning,
        )
        TimerVisualState.CRITICAL -> Triple(
            R.color.accent_danger,
            R.color.accent_danger_bg,
            R.color.accent_danger,
        )
    }
}
