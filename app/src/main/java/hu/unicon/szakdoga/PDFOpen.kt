package hu.unicon.szakdoga

import android.annotation.SuppressLint
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.alamin5g.pdf.PDFView.FitPolicy
import com.alamin5g.pdf.scroll.DefaultScrollHandle
import hu.unicon.szakdoga.api.UserSession
import hu.unicon.szakdoga.databinding.PdfopenPageBinding
import hu.unicon.szakdoga.model.TicketCategory
import hu.unicon.szakdoga.util.TicketDialogHelper

class PDFOpen : BaseAuthenticatedActivity() {
    private lateinit var binding: PdfopenPageBinding

    private var documentId: Long = -1
    private var documentTitle: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        binding = PdfopenPageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        documentId = intent.getLongExtra("PDF_ID", -1)
        documentTitle = intent.getStringExtra("PDF_TITLE")

        val resolvedTitle = documentTitle?.takeIf { it.isNotBlank() } ?: "PDF Megjelenítő"
        supportActionBar?.title = resolvedTitle
        binding.title.text = resolvedTitle

        binding.btnBack.setOnClickListener { finish() }

        if (UserSession.canReportTickets(this)) {
            binding.btnReportPdfIssue.visibility = View.VISIBLE
            binding.btnReportPdfIssue.setOnClickListener {
                TicketDialogHelper.showReportDialog(
                    activity = this,
                    options = TicketDialogHelper.PreFillOptions(
                        defaultCategory = TicketCategory.DOC_ISSUE,
                        prefilledTitle = "Dokumentáció észrevétel: $resolvedTitle",
                        relatedItemRef = "PDF: $resolvedTitle",
                    ),
                )
            }
        }

        val uriString = intent.getStringExtra("PDF_URI")
        if (!uriString.isNullOrBlank()) {
            displayPdf(uriString.toUri())
        } else {
            Toast.makeText(this, "Nincs kiválasztott PDF dokumentum", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun displayPdf(uri: Uri) {
        binding.pdfView.fromUri(uri)
            .defaultPage(0)
            .enableSwipe(true)
            .swipeHorizontal(false)
            .enableDoubletap(true)
            .enableAntialiasing(true)
            .scrollHandle(DefaultScrollHandle(this))
            .pageFitPolicy(FitPolicy.WIDTH)
            .spacing(10)
            .onLoad { nbPages ->
                Log.i("PDF", "Sikeres betöltés: $nbPages oldal")
                if (nbPages > 0) {
                    binding.tvPageCount.text = "$nbPages oldal"
                    binding.tvPageCount.visibility = View.VISIBLE
                }
            }
            .onError { t ->
                Log.e("PDF", "Hiba a megjelenítéskor", t)
                Toast.makeText(this, "Hiba a PDF megnyitásakor!", Toast.LENGTH_SHORT).show()
            }
            .load()
    }
}
