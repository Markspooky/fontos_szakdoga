package hu.unicon.szakdoga

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import hu.unicon.szakdoga.analytics.AnalyticsManager
import hu.unicon.szakdoga.api.ApiClient
import hu.unicon.szakdoga.api.UserSession
import hu.unicon.szakdoga.model.Announcement
import hu.unicon.szakdoga.model.AnnouncementPriority
import hu.unicon.szakdoga.model.RolePermission
import hu.unicon.szakdoga.model.UserRole
import hu.unicon.szakdoga.repository.DataSourceMode
import hu.unicon.szakdoga.repository.DataSourcePreferences
import hu.unicon.szakdoga.repository.RepositoryProvider
import hu.unicon.szakdoga.util.watchUserInteraction
import java.util.Locale

class MainActivity : BaseAuthenticatedActivity() {
    private var menuButton: ImageView? = null
    private var userBadgeTextView: TextView? = null

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!UserSession.isLoggedIn(this)) {
            redirectToLogin()
            return
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContentView(R.layout.activity_main)

        setupWindowInsets()

        menuButton = findViewById(R.id.menubutton)
        userBadgeTextView = findViewById(R.id.userBadgeTextView)

        val currentUser = UserSession.getUser(this)
        if (currentUser != null) {
            userBadgeTextView?.text = "Bejelentkezve: ${currentUser.name} (${currentUser.getRoleDisplayName()})"
        }

        findViewById<View>(R.id.btnPermissionsMatrix)?.setOnClickListener {
            showPermissionsMatrixDialog()
        }
        userBadgeTextView?.setOnClickListener {
            showPermissionsMatrixDialog()
        }

        menuButton?.visibility = if (UserSession.isAdmin(this)) View.VISIBLE else View.GONE

        runEntranceAnimations()
    }

    override fun onResume() {
        super.onResume()
        if (UserSession.isLoggedIn(this)) {
            refreshAnnouncementPreview()
            refreshTicketBadge()
        }
    }

    private fun setupWindowInsets() {
        val mainContainer = findViewById<View>(R.id.main)
        val padLeft = mainContainer.paddingLeft
        val padTop = mainContainer.paddingTop
        val padRight = mainContainer.paddingRight
        val padBottom = mainContainer.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(mainContainer) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                padLeft + systemBars.left,
                padTop + systemBars.top,
                padRight + systemBars.right,
                padBottom + systemBars.bottom
            )
            insets
        }
    }

    private fun runEntranceAnimations() {
        val title = findViewById<View>(R.id.title)
        val belepes = findViewById<View>(R.id.belepes)
        val pdfek = findViewById<View>(R.id.pdfek)
        val uzenofal = findViewById<View>(R.id.uzenofalCard)
        val hibajegyek = findViewById<View>(R.id.hibajegyekCard)

        val anim1 = AnimationUtils.loadAnimation(this, R.anim.fade_in_slide_up)
        val anim2 = AnimationUtils.loadAnimation(this, R.anim.fade_in_slide_up).apply { startOffset = 80 }
        val anim3 = AnimationUtils.loadAnimation(this, R.anim.fade_in_slide_up).apply { startOffset = 150 }
        val anim4 = AnimationUtils.loadAnimation(this, R.anim.fade_in_slide_up).apply { startOffset = 220 }
        val anim5 = AnimationUtils.loadAnimation(this, R.anim.fade_in_slide_up).apply { startOffset = 280 }

        title.startAnimation(anim1)
        belepes.startAnimation(anim2)
        pdfek.startAnimation(anim3)
        uzenofal?.startAnimation(anim4)
        hibajegyek?.startAnimation(anim5)
    }

    private fun refreshTicketBadge() {
        val badgeView = findViewById<TextView>(R.id.tvMainTicketBadge) ?: return
        RepositoryProvider.getRepository(this).getTickets { result ->
            result.onSuccess { tickets ->
                val activeCount = tickets.count { it.isUnresolved }
                if (activeCount > 0) {
                    badgeView.text = activeCount.toString()
                    badgeView.visibility = View.VISIBLE
                } else {
                    badgeView.visibility = View.GONE
                }
            }.onFailure {
                badgeView.visibility = View.GONE
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun refreshAnnouncementPreview() {
        val bannerCard = findViewById<View>(R.id.activeNoticeBanner) ?: return
        val badgeView = findViewById<TextView>(R.id.tvMainNoticeBadge)

        RepositoryProvider.getRepository(this).getAnnouncements { result ->
            result.onSuccess { list ->
                if (list.isEmpty()) {
                    bannerCard.visibility = View.GONE
                    badgeView?.visibility = View.GONE
                } else {
                    badgeView?.text = list.size.toString()
                    badgeView?.visibility = View.VISIBLE
                    val highlighted = list.firstOrNull {
                        it.priorityLevel == AnnouncementPriority.URGENT ||
                            it.priorityLevel == AnnouncementPriority.HIGH
                    }
                    if (highlighted != null) {
                        bindBannerAnnouncement(bannerCard, highlighted)
                    } else {
                        bannerCard.visibility = View.GONE
                    }
                }
            }.onFailure {
                bannerCard.visibility = View.GONE
            }
        }
    }

    private fun bindBannerAnnouncement(bannerCard: View, item: Announcement) {
        val strip = findViewById<View>(R.id.bannerPriorityStrip)
        val label = findViewById<TextView>(R.id.tvBannerLabel)
        val title = findViewById<TextView>(R.id.tvBannerTitle)
        val content = findViewById<TextView>(R.id.tvBannerContent)

        val isUrgent = item.priorityLevel == AnnouncementPriority.URGENT
        val accentColor = ContextCompat.getColor(
            this,
            if (isUrgent) R.color.accent_danger else R.color.accent_warning
        )
        strip?.setBackgroundColor(accentColor)
        label?.setTextColor(accentColor)
        label?.text = if (isUrgent) "SÜRGŐS KÖZLEMÉNY" else "KIEMELT KÖZLEMÉNY"
        title?.text = item.title
        content?.text = item.content
        bannerCard.visibility = View.VISIBLE
    }

    @SuppressLint("SetTextI18n")
    private fun showPermissionsMatrixDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_permissions, null)
        val currentRole = UserSession.getRole(this) ?: UserRole.DOLGOZO

        dialogView.findViewById<TextView>(R.id.tvActiveRoleSubtitle).text =
            "Aktív szerepkör: ${currentRole.displayName}"

        val highlightColor = ContextCompat.getColor(this, R.color.primary_light)
        when (currentRole) {
            UserRole.DOLGOZO -> dialogView.findViewById<TextView>(R.id.colHeaderDolgozo).setTextColor(highlightColor)
            UserRole.MUSZAKVEZETO -> dialogView.findViewById<TextView>(R.id.colHeaderMuszak).setTextColor(highlightColor)
            UserRole.ADMIN -> dialogView.findViewById<TextView>(R.id.colHeaderAdmin).setTextColor(highlightColor)
        }

        val container = dialogView.findViewById<LinearLayout>(R.id.permissionsTableContainer)
        val density = resources.displayMetrics.density
        val padH = (10 * density).toInt()
        val padV = (9 * density).toInt()

        RolePermission.entries.forEachIndexed { index, permission ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(padH, padV, padH, padV)
                if (index % 2 == 1) {
                    setBackgroundColor(ContextCompat.getColor(context, R.color.surface_input))
                }
            }

            val labelView = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.9f)
                text = permission.displayName
                textSize = 12.5f
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            }
            row.addView(labelView)

            val roleColumns = listOf(
                UserRole.DOLGOZO to 0.7f,
                UserRole.MUSZAKVEZETO to 0.8f,
                UserRole.ADMIN to 0.7f,
            )
            for ((role, weight) in roleColumns) {
                val allowed = role.hasPermission(permission)
                val cell = TextView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)
                    gravity = Gravity.CENTER
                    text = if (allowed) "Igen" else "–"
                    textSize = 12f
                    if (role == currentRole && allowed) {
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    setTextColor(
                        ContextCompat.getColor(
                            context,
                            if (allowed) R.color.accent_success else R.color.text_secondary
                        )
                    )
                }
                row.addView(cell)
            }
            container.addView(row)
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialogView.findViewById<MaterialButton>(R.id.btnClosePermissions).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
        dialog.watchUserInteraction()
    }

    fun logoutUser(view: View?) {
        UserSession.logout(this)
        Toast.makeText(this, "Kijelentkezve", Toast.LENGTH_SHORT).show()
        redirectToLogin()
    }

    private fun redirectToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    fun menuPoint(view: View?) {
        if (UserSession.isAdmin(this)) {
            showServerUrlDialog()
        }
    }

    private fun showServerUrlDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_datasource, null)
        val radioGroup = dialogView.findViewById<RadioGroup>(R.id.dataSourceRadioGroup)
        val rbOracle = dialogView.findViewById<RadioButton>(R.id.rbOracleRest)
        val rbSqlite = dialogView.findViewById<RadioButton>(R.id.rbLocalSqlite)
        val urlInputLayout = dialogView.findViewById<TextInputLayout>(R.id.serverUrlInputLayout)
        val inputUrl = dialogView.findViewById<TextInputEditText>(R.id.serverUrlEditText)
        val btnTelemetry = dialogView.findViewById<MaterialButton>(R.id.btnOpenTelemetry)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancelDataSource)
        val btnSave = dialogView.findViewById<MaterialButton>(R.id.btnSaveDataSource)

        val currentMode = DataSourcePreferences.getMode(this)
        val currentUrl = ApiClient.getBaseUrl(this)

        if (currentMode == DataSourceMode.ORACLE_REST) {
            rbOracle.isChecked = true
            urlInputLayout.visibility = View.VISIBLE
        } else {
            rbSqlite.isChecked = true
            urlInputLayout.visibility = View.GONE
        }

        inputUrl.setText(currentUrl)
        inputUrl.setSelection(currentUrl.length)

        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            urlInputLayout.visibility = if (checkedId == rbOracle.id) View.VISIBLE else View.GONE
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnTelemetry.setOnClickListener { showAnalyticsDialog() }
        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            val selectedMode = if (rbOracle.isChecked) DataSourceMode.ORACLE_REST else DataSourceMode.LOCAL_SQLITE
            if (selectedMode == DataSourceMode.ORACLE_REST) {
                val newUrl = inputUrl.text?.toString()?.trim().orEmpty()
                if (newUrl.isNotEmpty() && !ApiClient.setBaseUrl(this, newUrl)) {
                    Toast.makeText(
                        this,
                        "Érvénytelen szerver URL! Példa: http://192.168.1.50:8080/api/",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }
            }

            DataSourcePreferences.setMode(this, selectedMode)
            RepositoryProvider.reset()
            refreshAnnouncementPreview()
            refreshTicketBadge()
            Toast.makeText(this, "Adatforrás átállítva: ${selectedMode.displayName}", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
        dialog.watchUserInteraction()
    }

    @SuppressLint("SetTextI18n")
    private fun showAnalyticsDialog() {
        val summary = AnalyticsManager.getSummary(this)
        val dialogView = layoutInflater.inflate(R.layout.dialog_telemetry, null)

        dialogView.findViewById<TextView>(R.id.tvTotalOps).text = summary.totalOperations.toString()
        dialogView.findViewById<TextView>(R.id.tvSuccessFail).text =
            "${summary.successCount} / ${summary.failureCount}"
        dialogView.findViewById<TextView>(R.id.tvSuccessRate).text =
            String.format(Locale.US, "%.1f%%", summary.successRatePercent)
        dialogView.findViewById<TextView>(R.id.tvMaterialOracleMs).text =
            String.format(Locale.US, "%.1f ms", summary.avgMaterialOracleRestMs)
        dialogView.findViewById<TextView>(R.id.tvMaterialSqliteMs).text =
            String.format(Locale.US, "%.1f ms", summary.avgMaterialLocalSqliteMs)
        dialogView.findViewById<TextView>(R.id.tvDocOracleMs).text =
            String.format(Locale.US, "%.1f ms", summary.avgDocumentOracleRestMs)
        dialogView.findViewById<TextView>(R.id.tvDocSqliteMs).text =
            String.format(Locale.US, "%.1f ms", summary.avgDocumentLocalSqliteMs)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<MaterialButton>(R.id.btnCopyCsv).setOnClickListener {
            val csvData = AnalyticsManager.generateCsvReport(this)
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("Telemetry CSV", csvData)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "CSV adatok a vágólapra másolva!", Toast.LENGTH_LONG).show()
        }

        dialogView.findViewById<MaterialButton>(R.id.btnShareCsv).setOnClickListener {
            val csvData = AnalyticsManager.generateCsvReport(this)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Unicon Szakdoga - Telemetria CSV")
                putExtra(Intent.EXTRA_TEXT, csvData)
            }
            startActivity(Intent.createChooser(shareIntent, "Telemetria CSV megosztása"))
        }

        dialogView.findViewById<MaterialButton>(R.id.btnClearTelemetry).setOnClickListener {
            AnalyticsManager.clearAll(this)
            Toast.makeText(this, "Mérési adatok törölve", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialogView.findViewById<MaterialButton>(R.id.btnCloseTelemetry).setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
        dialog.watchUserInteraction()
    }

    fun loggingIn(view: View?) {
        startActivity(Intent(this, MaterialSearch::class.java))
    }

    fun pdfOpen(view: View?) {
        startActivity(Intent(this, SearchPDF::class.java))
    }

    fun openNoticeBoard(view: View?) {
        startActivity(Intent(this, NoticeBoardActivity::class.java))
    }

    fun openTicketBoard(view: View?) {
        startActivity(Intent(this, TicketBoardActivity::class.java))
    }
}
