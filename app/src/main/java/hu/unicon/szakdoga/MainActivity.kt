package hu.unicon.szakdoga

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import hu.unicon.szakdoga.analytics.AnalyticsManager
import hu.unicon.szakdoga.api.ApiClient
import hu.unicon.szakdoga.api.UserSession
import hu.unicon.szakdoga.repository.DataSourceMode
import hu.unicon.szakdoga.repository.DataSourcePreferences
import hu.unicon.szakdoga.repository.RepositoryProvider
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private var configButton: Button? = null
    private var menuButton: ImageView? = null
    private var topBarSpacer: View? = null
    private var userBadgeTextView: TextView? = null

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Redirect if not logged in
        if (!UserSession.isLoggedIn(this)) {
            redirectToLogin()
            return
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContentView(R.layout.activity_main)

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

        configButton = findViewById(R.id.load_config_button)
        menuButton = findViewById(R.id.menubutton)
        topBarSpacer = findViewById(R.id.topBarSpacer)
        userBadgeTextView = findViewById(R.id.userBadgeTextView)

        val currentUser = UserSession.getUser(this)
        if (currentUser != null) {
            userBadgeTextView?.text = "Bejelentkezve: ${currentUser.name} (${currentUser.getRoleDisplayName()})"
        }

        // Role-based visibility: Config button is ONLY visible for Admin
        if (UserSession.isAdmin(this)) {
            configButton?.visibility = View.VISIBLE
            menuButton?.visibility = View.VISIBLE
            topBarSpacer?.visibility = View.GONE
            updateConfigButtonText()
        } else {
            configButton?.visibility = View.GONE
            menuButton?.visibility = View.GONE
            topBarSpacer?.visibility = View.VISIBLE
        }

        val title = findViewById<View>(R.id.title)
        val belepes = findViewById<View>(R.id.belepes)
        val pdfek = findViewById<View>(R.id.pdfek)

        val anim1 = AnimationUtils.loadAnimation(this, R.anim.fade_in_slide_up)
        val anim2 = AnimationUtils.loadAnimation(this, R.anim.fade_in_slide_up).apply { startOffset = 100 }
        val anim3 = AnimationUtils.loadAnimation(this, R.anim.fade_in_slide_up).apply { startOffset = 200 }

        title.startAnimation(anim1)
        belepes.startAnimation(anim2)
        pdfek.startAnimation(anim3)
    }

    private fun updateConfigButtonText() {
        val currentMode = DataSourcePreferences.getMode(this)
        if (currentMode == DataSourceMode.ORACLE_REST) {
            configButton?.text = "Oracle REST"
        } else {
            configButton?.text = "Helyi SQLite"
        }
    }

    fun logoutUser(view: View?) {
        UserSession.logout(this)
        Toast.makeText(this, "Kijelentkezve", Toast.LENGTH_SHORT).show()
        redirectToLogin()
    }

    private fun redirectToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        finish()
    }

    fun menuPoint(view: View?) {
        if (UserSession.isAdmin(this)) {
            showServerUrlDialog()
        }
    }

    fun selectConfigFromJsonFile(view: View?) {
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

        btnTelemetry.setOnClickListener {
            showAnalyticsDialog()
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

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
            updateConfigButtonText()
            Toast.makeText(this, "Adatforrás átállítva: ${selectedMode.displayName}", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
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
    }

    fun loggingIn(view: View?) {
        val intent = Intent(this, MaterialSearch::class.java)
        startActivity(intent)
    }

    fun pdfOpen(view: View?) {
        val intent = Intent(this, SearchPDF::class.java)
        startActivity(intent)
    }
}
