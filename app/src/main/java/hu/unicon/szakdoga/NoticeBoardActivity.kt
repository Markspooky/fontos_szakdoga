package hu.unicon.szakdoga

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.ProgressBar
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withSave
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import hu.unicon.szakdoga.adapter.AnnouncementAdapter
import hu.unicon.szakdoga.api.UserSession
import hu.unicon.szakdoga.model.Announcement
import hu.unicon.szakdoga.model.AnnouncementPriority
import hu.unicon.szakdoga.model.CreateAnnouncementRequest
import hu.unicon.szakdoga.repository.RepositoryProvider
import hu.unicon.szakdoga.util.watchUserInteraction

class NoticeBoardActivity : BaseAuthenticatedActivity() {

    private var recyclerView: RecyclerView? = null
    private var emptyTextView: TextView? = null
    private var countTextView: TextView? = null
    private var swipeHintTextView: TextView? = null
    private var btnTabActive: MaterialButton? = null
    private var btnTabArchived: MaterialButton? = null
    private var loader: ProgressBar? = null
    private val adapter = AnnouncementAdapter()
    private var showingArchived: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!UserSession.isLoggedIn(this)) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContentView(R.layout.activity_notice_board)

        val mainView = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.btnBack)?.setOnClickListener { finish() }

        recyclerView = findViewById(R.id.announcementsRecyclerView)
        emptyTextView = findViewById(R.id.emptyNoticeTextView)
        countTextView = findViewById(R.id.tvNoticeCount)
        swipeHintTextView = findViewById(R.id.tvSwipeHint)
        btnTabActive = findViewById(R.id.btnTabActive)
        btnTabArchived = findViewById(R.id.btnTabArchived)
        loader = findViewById(R.id.noticeLoader)

        recyclerView?.layoutManager = LinearLayoutManager(this)
        recyclerView?.adapter = adapter

        val canManage = UserSession.canManageAnnouncements(this)
        setupRoleControls(canManage)
        loadAnnouncements()
    }

    private fun setupRoleControls(canManage: Boolean) {
        val btnNew = findViewById<MaterialButton>(R.id.btnNewAnnouncement)
        val managerControls = findViewById<View>(R.id.managerControlsContainer)

        if (canManage) {
            btnNew.visibility = View.VISIBLE
            btnNew.setOnClickListener { showCreateAnnouncementDialog() }
            managerControls.visibility = View.VISIBLE

            btnTabActive?.setOnClickListener {
                if (showingArchived) {
                    showingArchived = false
                    updateTabSelectionUI()
                    loadAnnouncements()
                }
            }
            btnTabArchived?.setOnClickListener {
                if (!showingArchived) {
                    showingArchived = true
                    updateTabSelectionUI()
                    loadAnnouncements()
                }
            }
            attachSwipeGestures()
        } else {
            btnNew.visibility = View.GONE
            managerControls.visibility = View.GONE
        }
    }

    private fun updateTabSelectionUI() {
        val activeBg = ContextCompat.getColor(this, R.color.surface_card_elevated)
        val inactiveBg = ContextCompat.getColor(this, R.color.surface_card)
        val activeStroke = ContextCompat.getColor(this, R.color.primary_light)
        val inactiveStroke = ContextCompat.getColor(this, R.color.surface_card_stroke)
        val primaryText = ContextCompat.getColor(this, R.color.text_primary)
        val secondaryText = ContextCompat.getColor(this, R.color.text_secondary)

        btnTabActive?.apply {
            backgroundTintList = ColorStateList.valueOf(if (!showingArchived) activeBg else inactiveBg)
            strokeColor = ColorStateList.valueOf(if (!showingArchived) activeStroke else inactiveStroke)
            setTextColor(if (!showingArchived) primaryText else secondaryText)
            setTypeface(null, if (!showingArchived) Typeface.BOLD else Typeface.NORMAL)
        }
        btnTabArchived?.apply {
            backgroundTintList = ColorStateList.valueOf(if (showingArchived) activeBg else inactiveBg)
            strokeColor = ColorStateList.valueOf(if (showingArchived) activeStroke else inactiveStroke)
            setTextColor(if (showingArchived) primaryText else secondaryText)
            setTypeface(null, if (showingArchived) Typeface.BOLD else Typeface.NORMAL)
        }
        swipeHintTextView?.text = if (showingArchived) {
            "Jobbra húzás: visszaállítás  •  Balra húzás: végleges törlés"
        } else {
            "Jobbra húzás: archiválás  •  Balra húzás: törlés"
        }
    }

    private data class SwipeDrawStyle(
        val cornerRadius: Float,
        val iconSize: Int,
        val horizontalPadding: Int,
        val textGap: Float,
        val bgPaint: Paint,
        val textPaint: Paint,
    )

    private fun attachSwipeGestures() {
        val rv = recyclerView ?: return
        val density = resources.displayMetrics.density
        val style = SwipeDrawStyle(
            cornerRadius = 12f * density,
            iconSize = (22f * density).toInt(),
            horizontalPadding = (18f * density).toInt(),
            textGap = 10f * density,
            bgPaint = Paint(Paint.ANTI_ALIAS_FLAG),
            textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_SP,
                    13.5f,
                    resources.displayMetrics,
                )
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            },
        )

        val callback = object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT,
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder,
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val pos = viewHolder.bindingAdapterPosition
                val item = adapter.getItemAt(pos)
                if (item == null) {
                    if (pos != RecyclerView.NO_POSITION) adapter.notifyItemChanged(pos)
                    return
                }
                if (direction == ItemTouchHelper.RIGHT) {
                    handleArchiveSwipe(pos, item)
                } else if (direction == ItemTouchHelper.LEFT) {
                    confirmDeleteSwipe(pos, item)
                }
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean,
            ) {
                if ((actionState == ItemTouchHelper.ACTION_STATE_SWIPE) && (dX != 0f)) {
                    drawSwipeBackground(c, viewHolder.itemView, dX, style)
                }
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(rv)
    }

    private fun drawSwipeBackground(
        canvas: Canvas,
        itemView: View,
        dX: Float,
        style: SwipeDrawStyle,
    ) {
        val cardRect = RectF(
            itemView.left.toFloat(),
            itemView.top.toFloat(),
            itemView.right.toFloat(),
            itemView.bottom.toFloat(),
        )
        val centerY = (itemView.top + itemView.bottom) / 2
        val textBaseline = centerY - (style.textPaint.descent() + style.textPaint.ascent()) / 2f

        canvas.withSave {
            if (dX > 0f) {
                clipRect(cardRect.left, cardRect.top, cardRect.left + dX + style.cornerRadius, cardRect.bottom)
                val isUnarchive = showingArchived
                style.bgPaint.color = (if (isUnarchive) "#1D2C42" else "#1A332A").toColorInt()
                drawRoundRect(cardRect, style.cornerRadius, style.cornerRadius, style.bgPaint)

                val tintColor = ContextCompat.getColor(
                    this@NoticeBoardActivity,
                    if (isUnarchive) R.color.primary_light else R.color.accent_success,
                )
                val iconRes = if (isUnarchive) R.drawable.ic_unarchive else R.drawable.ic_archive
                val label = if (isUnarchive) "Visszaállítás" else "Archiválás"

                val iconLeft = itemView.left + style.horizontalPadding
                ContextCompat.getDrawable(this@NoticeBoardActivity, iconRes)?.mutate()?.let { drawable ->
                    DrawableCompat.setTint(drawable, tintColor)
                    drawable.setBounds(
                        iconLeft,
                        centerY - style.iconSize / 2,
                        iconLeft + style.iconSize,
                        centerY + style.iconSize / 2,
                    )
                    drawable.draw(this)
                }
                style.textPaint.color = tintColor
                style.textPaint.textAlign = Paint.Align.LEFT
                drawText(label, iconLeft + style.iconSize + style.textGap, textBaseline, style.textPaint)
            } else {
                clipRect(cardRect.right + dX - style.cornerRadius, cardRect.top, cardRect.right, cardRect.bottom)
                style.bgPaint.color = "#381B1F".toColorInt()
                drawRoundRect(cardRect, style.cornerRadius, style.cornerRadius, style.bgPaint)

                val dangerColor = ContextCompat.getColor(this@NoticeBoardActivity, R.color.accent_danger)
                val iconRight = itemView.right - style.horizontalPadding
                ContextCompat.getDrawable(this@NoticeBoardActivity, R.drawable.ic_delete)?.mutate()?.let { drawable ->
                    DrawableCompat.setTint(drawable, dangerColor)
                    drawable.setBounds(
                        iconRight - style.iconSize,
                        centerY - style.iconSize / 2,
                        iconRight,
                        centerY + style.iconSize / 2,
                    )
                    drawable.draw(this)
                }
                style.textPaint.color = dangerColor
                style.textPaint.textAlign = Paint.Align.RIGHT
                drawText("Törlés", iconRight - style.iconSize - style.textGap, textBaseline, style.textPaint)
            }
        }
    }

    private fun handleArchiveSwipe(position: Int, item: Announcement) {
        if (!UserSession.canManageAnnouncements(this)) {
            adapter.notifyItemChanged(position)
            return
        }
        val targetArchived = !showingArchived
        adapter.removeAt(position)
        refreshCountAndEmptyState()

        val repository = RepositoryProvider.getRepository(this)
        repository.setAnnouncementArchived(item.id, targetArchived) { result ->
            result.onSuccess {
                val root = findViewById<View>(R.id.main) ?: return@onSuccess
                val msg = if (targetArchived) "Közlemény archiválva" else "Közlemény visszaállítva"
                Snackbar.make(root, msg, Snackbar.LENGTH_LONG)
                    .setAction("VISSZAVONÁS") {
                        repository.setAnnouncementArchived(item.id, !targetArchived) {
                            loadAnnouncements()
                        }
                    }
                    .show()
            }.onFailure {
                Toast.makeText(this, "Nem sikerült módosítani a közleményt", Toast.LENGTH_SHORT).show()
                loadAnnouncements()
            }
        }
    }

    private fun confirmDeleteSwipe(position: Int, item: Announcement) {
        if (!UserSession.canManageAnnouncements(this)) {
            adapter.notifyItemChanged(position)
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Közlemény törlése")
            .setMessage("Biztosan végleg törlöd ezt a közleményt?\n\n„${item.title}”")
            .setOnCancelListener { adapter.notifyItemChanged(position) }
            .setNegativeButton("Mégse") { _, _ -> adapter.notifyItemChanged(position) }
            .setPositiveButton("Törlés") { _, _ ->
                adapter.removeAt(position)
                refreshCountAndEmptyState()
                RepositoryProvider.getRepository(this).deleteAnnouncement(item.id) { result ->
                    result.onSuccess {
                        Toast.makeText(this, "Közlemény törölve", Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        Toast.makeText(this, "Hiba a törlés során", Toast.LENGTH_SHORT).show()
                        loadAnnouncements()
                    }
                }
            }
            .show()
            .watchUserInteraction()
    }

    @SuppressLint("SetTextI18n")
    private fun refreshCountAndEmptyState() {
        val count = adapter.itemCount
        countTextView?.text = if (showingArchived) {
            "$count archivált közlemény"
        } else {
            "$count aktív közlemény"
        }
        if (count == 0) {
            emptyTextView?.text = if (showingArchived) {
                "Nincs archivált közlemény."
            } else {
                "Jelenleg nincs aktív üzemi közlemény."
            }
            emptyTextView?.visibility = View.VISIBLE
            recyclerView?.visibility = View.GONE
        } else {
            emptyTextView?.visibility = View.GONE
            recyclerView?.visibility = View.VISIBLE
        }
    }

    private fun loadAnnouncements() {
        loader?.visibility = View.VISIBLE
        emptyTextView?.visibility = View.GONE

        val repo = RepositoryProvider.getRepository(this)
        val callback: (Result<List<Announcement>>) -> Unit = { result ->
            loader?.visibility = View.GONE
            result.onSuccess { items ->
                adapter.updateItems(items)
                refreshCountAndEmptyState()
            }.onFailure { err ->
                Log.e("NoticeBoardActivity", "Hiba a közlemények lekérésekor", err)
                val root = findViewById<View>(R.id.main)
                if (root != null) {
                    Snackbar.make(root, "Hiba az üzenőfal betöltésekor", Snackbar.LENGTH_LONG)
                        .setAction("ÚJRA") { loadAnnouncements() }
                        .show()
                }
            }
        }

        if (showingArchived) {
            repo.getArchivedAnnouncements(callback)
        } else {
            repo.getAnnouncements(callback)
        }
    }

    private fun showCreateAnnouncementDialog() {
        if (!UserSession.canManageAnnouncements(this)) return

        val dialogView = layoutInflater.inflate(R.layout.dialog_create_announcement, null)
        val etTitle = dialogView.findViewById<TextInputEditText>(R.id.etAnnouncementTitle)
        val etContent = dialogView.findViewById<TextInputEditText>(R.id.etAnnouncementContent)
        val rgPriority = dialogView.findViewById<RadioGroup>(R.id.rgPriority)
        val rgExpiry = dialogView.findViewById<RadioGroup>(R.id.rgExpiry)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancelAnnouncement)
        val btnPublish = dialogView.findViewById<MaterialButton>(R.id.btnPublishAnnouncement)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnPublish.setOnClickListener {
            val title = etTitle.text?.toString()?.trim().orEmpty()
            val content = etContent.text?.toString()?.trim().orEmpty()

            if (title.isEmpty()) {
                etTitle.error = "Add meg a közlemény címét"
                return@setOnClickListener
            }
            if (content.isEmpty()) {
                etContent.error = "Add meg a közlemény szövegét"
                return@setOnClickListener
            }

            val priority = when (rgPriority.checkedRadioButtonId) {
                R.id.rbPriorityUrgent -> AnnouncementPriority.URGENT.name
                R.id.rbPriorityHigh -> AnnouncementPriority.HIGH.name
                else -> AnnouncementPriority.NORMAL.name
            }

            val expiresInHours = when (rgExpiry.checkedRadioButtonId) {
                R.id.rbExpiryShift -> 8
                R.id.rbExpiry24h -> 24
                R.id.rbExpiry7d -> 168
                else -> null
            }

            val author = UserSession.getUser(this)?.name ?: "Műszakvezető"
            val request = CreateAnnouncementRequest(
                title = title,
                content = content,
                priority = priority,
                authorName = author,
                expiresInHours = expiresInHours,
            )

            btnPublish.isEnabled = false
            RepositoryProvider.getRepository(this).createAnnouncement(request) { result ->
                btnPublish.isEnabled = true
                result.onSuccess {
                    Toast.makeText(this, "Közlemény közzétéve", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    if (showingArchived) {
                        showingArchived = false
                        updateTabSelectionUI()
                    }
                    loadAnnouncements()
                }.onFailure {
                    Toast.makeText(this, "Nem sikerült menteni a közleményt", Toast.LENGTH_LONG).show()
                }
            }
        }

        dialog.show()
        dialog.watchUserInteraction()
    }
}
