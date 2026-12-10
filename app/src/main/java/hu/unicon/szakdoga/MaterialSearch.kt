package hu.unicon.szakdoga

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import hu.unicon.szakdoga.adapter.MaterialAdapter
import hu.unicon.szakdoga.api.UserSession
import hu.unicon.szakdoga.model.Material
import hu.unicon.szakdoga.model.TicketCategory
import hu.unicon.szakdoga.repository.RepositoryProvider
import hu.unicon.szakdoga.util.TicketDialogHelper

class MaterialSearch : BaseAuthenticatedActivity() {
    private var searchEditText: EditText? = null
    private var recyclerView: RecyclerView? = null
    private var loader: ProgressBar? = null
    private var emptyStateTextView: TextView? = null
    private var resultCountTextView: TextView? = null

    private lateinit var materialAdapter: MaterialAdapter
    private val searchHandler = Handler(Looper.getMainLooper())
    private var searchRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContentView(R.layout.activity_material_search)
        
        val mainView = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.btnBack)?.setOnClickListener { finish() }

        searchEditText = findViewById(R.id.searchEditText)
        recyclerView = findViewById(R.id.materialsRecyclerView)
        loader = findViewById(R.id.loader)
        emptyStateTextView = findViewById(R.id.emptyStateTextView)
        resultCountTextView = findViewById(R.id.resultCountTextView)

        val reportCallback: ((Material) -> Unit)? = if (UserSession.canReportTickets(this)) {
            { material ->
                val ref = if (!material.skuCode.isNullOrBlank()) {
                    "SKU: ${material.skuCode} • ${material.name}"
                } else {
                    material.name
                }
                TicketDialogHelper.showReportDialog(
                    activity = this,
                    options = TicketDialogHelper.PreFillOptions(
                        defaultCategory = TicketCategory.MATERIAL_SHORTAGE,
                        prefilledTitle = "Készlethiány: ${material.name}",
                        relatedItemRef = ref,
                    ),
                )
            }
        } else {
            null
        }
        materialAdapter = MaterialAdapter(onReportShortage = reportCallback)

        recyclerView?.layoutManager = LinearLayoutManager(this)
        recyclerView?.adapter = materialAdapter

        searchEditText?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable) {
                searchRunnable?.let { searchHandler.removeCallbacks(it) }
                searchRunnable = Runnable {
                    fetchMaterialsFromApi(s.toString().trim())
                }
                searchHandler.postDelayed(searchRunnable!!, 300)
            }
        })

        fetchMaterialsFromApi("")
    }

    override fun onDestroy() {
        super.onDestroy()
        searchRunnable?.let { searchHandler.removeCallbacks(it) }
    }

    private fun fetchMaterialsFromApi(query: String) {
        loader?.visibility = View.VISIBLE
        emptyStateTextView?.visibility = View.GONE

        val searchQuery = if (query.isBlank()) null else query
        val repository = RepositoryProvider.getRepository(this)

        repository.getMaterials(searchQuery) { result ->
            loader?.visibility = View.GONE
            result.onSuccess { materials ->
                materialAdapter.updateItems(materials)
                resultCountTextView?.text = "${materials.size} találat"
                if (materials.isEmpty()) {
                    emptyStateTextView?.visibility = View.VISIBLE
                    recyclerView?.visibility = View.GONE
                } else {
                    emptyStateTextView?.visibility = View.GONE
                    recyclerView?.visibility = View.VISIBLE
                }
            }.onFailure { t ->
                Log.e("MaterialSearch", "Adatlekérési hiba", t)
                showErrorSnackbar("Hiba az adatok lekérésekor") {
                    fetchMaterialsFromApi(query)
                }
            }
        }
    }

    private fun showErrorSnackbar(message: String, onRetry: () -> Unit) {
        val mainView = findViewById<View>(R.id.main) ?: return
        Snackbar.make(mainView, message, Snackbar.LENGTH_INDEFINITE)
            .setAction("ÚJRA") { onRetry() }
            .show()
    }
}
