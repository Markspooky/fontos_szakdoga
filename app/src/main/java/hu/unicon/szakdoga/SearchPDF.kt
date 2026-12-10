package hu.unicon.szakdoga

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.snackbar.Snackbar
import hu.unicon.szakdoga.adapter.ExplorerAdapter
import hu.unicon.szakdoga.adapter.ExplorerItem
import hu.unicon.szakdoga.model.Document
import hu.unicon.szakdoga.model.Folder
import hu.unicon.szakdoga.repository.RepositoryProvider
import hu.unicon.szakdoga.util.SafeFiles
import java.io.File
import java.io.FileOutputStream

class SearchPDF : AppCompatActivity() {
    private var searchEditText: EditText? = null
    private var recyclerView: RecyclerView? = null
    private var loader: ProgressBar? = null
    private var emptyStateTextView: TextView? = null
    private var breadcrumbChipGroup: ChipGroup? = null

    private var currentFolderId: Long? = null
    private val folderStack = mutableListOf<Pair<Long?, String>>()
    private var activeLoadToken: Long = 0L

    private val currentFolders = mutableListOf<Folder>()
    private val currentDocuments = mutableListOf<Document>()

    private lateinit var explorerAdapter: ExplorerAdapter
    private val searchHandler = Handler(Looper.getMainLooper())
    private var searchRunnable: Runnable? = null

    private val localPdfPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (e: SecurityException) {
                Log.w("SearchPDF", "Persistable URI permission not granted", e)
            }
            val displayName = resolveDisplayName(uri) ?: "Helyi PDF dokumentum"
            val viewerIntent = Intent(this, PDFOpen::class.java).apply {
                putExtra("PDF_URI", uri.toString())
                putExtra("PDF_TITLE", displayName)
                putExtra("PDF_ID", -1L)
            }
            startActivity(viewerIntent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContentView(R.layout.activity_search_pdf)

        val mainView = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.btnBack)?.setOnClickListener { finish() }
        findViewById<View>(R.id.btnLocalPdf)?.setOnClickListener {
            localPdfPicker.launch(arrayOf("application/pdf"))
        }

        loader = findViewById(R.id.loader)
        searchEditText = findViewById(R.id.searchEditText)
        recyclerView = findViewById(R.id.explorerRecyclerView)
        emptyStateTextView = findViewById(R.id.emptyStateTextView)
        breadcrumbChipGroup = findViewById(R.id.breadcrumbChipGroup)

        explorerAdapter = ExplorerAdapter { item ->
            when (item) {
                is ExplorerItem.Back -> {
                    if (folderStack.isNotEmpty()) {
                        folderStack.removeAt(folderStack.size - 1)
                        currentFolderId = folderStack.lastOrNull()?.first
                        loadCurrentFolderContent()
                    }
                }
                is ExplorerItem.FolderItem -> {
                    folderStack.add(Pair(item.folder.id, item.folder.name))
                    currentFolderId = item.folder.id
                    loadCurrentFolderContent()
                }
                is ExplorerItem.DocumentItem -> {
                    downloadPdfAndOpen(item.document)
                }
            }
        }

        recyclerView?.layoutManager = LinearLayoutManager(this)
        recyclerView?.adapter = explorerAdapter

        searchEditText?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable) {
                searchRunnable?.let { searchHandler.removeCallbacks(it) }
                searchRunnable = Runnable {
                    val query = s.toString().trim()
                    if (query.isEmpty()) {
                        loadCurrentFolderContent()
                    } else if (query.length >= 2) {
                        searchDocumentsInApi(query)
                    }
                }
                searchHandler.postDelayed(searchRunnable!!, 300)
            }
        })

        loadCurrentFolderContent()
    }

    override fun onDestroy() {
        super.onDestroy()
        searchRunnable?.let { searchHandler.removeCallbacks(it) }
    }

    private fun loadCurrentFolderContent() {
        // Immediate UI feedback on touch/navigation
        loader?.visibility = View.VISIBLE
        emptyStateTextView?.visibility = View.GONE
        currentFolders.clear()
        currentDocuments.clear()
        displayCurrentDirectory()
        updateBreadcrumbsUI()

        val repository = RepositoryProvider.getRepository(this)
        val targetFolderId = currentFolderId
        val requestToken = ++activeLoadToken

        var foldersFetched = false
        var docsFetched = false
        var hasError = false

        fun checkAndDisplay() {
            if (requestToken != activeLoadToken || hasError) return
            if (foldersFetched && docsFetched) {
                loader?.visibility = View.GONE
                displayCurrentDirectory()
            }
        }

        // Parallel Request 1: Folders
        repository.getFolders(targetFolderId) { result ->
            if (requestToken != activeLoadToken) return@getFolders
            result.onSuccess { folders ->
                currentFolders.clear()
                currentFolders.addAll(folders)
                foldersFetched = true
                checkAndDisplay()
            }.onFailure { t ->
                if (!hasError) {
                    hasError = true
                    loader?.visibility = View.GONE
                    Log.e("SearchPDF", "Hiba a mappák lekérésekor", t)
                    showErrorSnackbar("Hiba a mappák betöltésekor") { loadCurrentFolderContent() }
                }
            }
        }

        // Parallel Request 2: Documents
        repository.getDocuments(targetFolderId) { result ->
            if (requestToken != activeLoadToken) return@getDocuments
            result.onSuccess { docs ->
                currentDocuments.clear()
                currentDocuments.addAll(docs)
                docsFetched = true
                checkAndDisplay()
            }.onFailure { t ->
                if (!hasError) {
                    hasError = true
                    loader?.visibility = View.GONE
                    Log.e("SearchPDF", "Hiba a dokumentumok lekérésekor", t)
                    showErrorSnackbar("Hiba a dokumentumok betöltésekor") { loadCurrentFolderContent() }
                }
            }
        }
    }

    private fun searchDocumentsInApi(query: String) {
        loader?.visibility = View.VISIBLE
        emptyStateTextView?.visibility = View.GONE

        val repository = RepositoryProvider.getRepository(this)

        repository.searchDocuments(query) { result ->
            loader?.visibility = View.GONE
            result.onSuccess { searchResults ->
                displaySearchResults(searchResults)
            }.onFailure { t ->
                Log.e("SearchPDF", "Hiba a kereséskor", t)
                showErrorSnackbar("Hiba a keresés során") {
                    searchDocumentsInApi(query)
                }
            }
        }
    }

    private fun updateBreadcrumbsUI() {
        breadcrumbChipGroup?.removeAllViews()

        val rootChip = Chip(this).apply {
            text = "📁 Gyökér"
            isCheckable = false
            setChipBackgroundColorResource(R.color.surface_card)
            setTextColor(getColor(R.color.accent_sku_text))
            setChipStrokeColorResource(R.color.surface_card_stroke)
            chipStrokeWidth = 2f
            setOnClickListener {
                folderStack.clear()
                currentFolderId = null
                loadCurrentFolderContent()
            }
        }
        breadcrumbChipGroup?.addView(rootChip)

        for (i in folderStack.indices) {
            val (folderId, folderName) = folderStack[i]
            val chip = Chip(this).apply {
                text = "› $folderName"
                isCheckable = false
                setChipBackgroundColorResource(R.color.surface_card)
                setTextColor(getColor(R.color.text_primary))
                setChipStrokeColorResource(R.color.surface_card_stroke)
                chipStrokeWidth = 2f
                setOnClickListener {
                    while (folderStack.size > i + 1) {
                        folderStack.removeAt(folderStack.size - 1)
                    }
                    currentFolderId = folderId
                    loadCurrentFolderContent()
                }
            }
            breadcrumbChipGroup?.addView(chip)
        }
    }

    private fun downloadPdfAndOpen(doc: Document) {
        loader?.visibility = View.VISIBLE
        val repository = RepositoryProvider.getRepository(this)

        repository.downloadDocument(doc.id) { result ->
            result.onSuccess { responseBody ->
                Thread {
                    try {
                        val tempFile = SafeFiles.pdfCacheFile(cacheDir, doc.id)
                        responseBody.byteStream().use { inputStream ->
                            FileOutputStream(tempFile).use { outputStream ->
                                inputStream.copyTo(outputStream)
                            }
                        }
                        runOnUiThread {
                            loader?.visibility = View.GONE
                            launchPdfViewer(tempFile.absolutePath, doc.title, doc.id)
                        }
                    } catch (e: Exception) {
                        Log.e("SearchPDF", "Fájl mentési hiba", e)
                        runOnUiThread {
                            loader?.visibility = View.GONE
                            showErrorSnackbar("Hiba a fájl mentésekor") {
                                downloadPdfAndOpen(doc)
                            }
                        }
                    }
                }.start()
            }.onFailure { t ->
                loader?.visibility = View.GONE
                Log.e("SearchPDF", "Hiba a letöltéskor", t)
                showErrorSnackbar("Hiba a PDF letöltésekor") {
                    downloadPdfAndOpen(doc)
                }
            }
        }
    }

    private fun launchPdfViewer(path: String, title: String, id: Long) {
        val fileUri = Uri.fromFile(File(path)).toString()
        val intent = Intent(this, PDFOpen::class.java).apply {
            putExtra("PDF_URI", fileUri)
            putExtra("PDF_TITLE", title)
            putExtra("PDF_ID", id)
        }
        startActivity(intent)
    }

    private fun displayCurrentDirectory() {
        val items = mutableListOf<ExplorerItem>()

        if (folderStack.isNotEmpty()) {
            items.add(ExplorerItem.Back)
        }

        for (folder in currentFolders) {
            items.add(ExplorerItem.FolderItem(folder))
        }

        for (doc in currentDocuments) {
            items.add(ExplorerItem.DocumentItem(doc))
        }

        if (items.isEmpty() || (items.size == 1 && items.first() is ExplorerItem.Back)) {
            if (loader?.visibility != View.VISIBLE) {
                emptyStateTextView?.text = "Üres mappa"
                emptyStateTextView?.visibility = View.VISIBLE
            } else {
                emptyStateTextView?.visibility = View.GONE
            }
            explorerAdapter.updateItems(items)
        } else {
            emptyStateTextView?.visibility = View.GONE
            explorerAdapter.updateItems(items)
        }
    }

    private fun displaySearchResults(docs: List<Document>) {
        if (docs.isEmpty()) {
            emptyStateTextView?.text = "Nincs a keresésnek megfelelő PDF"
            emptyStateTextView?.visibility = View.VISIBLE
            explorerAdapter.updateItems(emptyList())
        } else {
            emptyStateTextView?.visibility = View.GONE
            val items = docs.map { ExplorerItem.DocumentItem(it) }
            explorerAdapter.updateItems(items)
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        } catch (e: Exception) {
            Log.w("SearchPDF", "Fájlnév lekérdezési hiba", e)
            null
        }
    }

    private fun showErrorSnackbar(message: String, onRetry: () -> Unit) {
        val mainView = findViewById<View>(R.id.main) ?: return
        Snackbar.make(mainView, message, Snackbar.LENGTH_INDEFINITE)
            .setAction("ÚJRA") { onRetry() }
            .show()
    }
}
