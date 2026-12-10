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
import hu.unicon.szakdoga.adapter.TicketAdapter
import hu.unicon.szakdoga.api.UserSession
import hu.unicon.szakdoga.model.Ticket
import hu.unicon.szakdoga.model.TicketCategory
import hu.unicon.szakdoga.model.TicketStatus
import hu.unicon.szakdoga.repository.RepositoryProvider
import hu.unicon.szakdoga.util.TicketDialogHelper
import hu.unicon.szakdoga.util.watchUserInteraction

class TicketBoardActivity : BaseAuthenticatedActivity() {

    private enum class TicketFilter { ACTIVE, RESOLVED, ALL }

    private data class SwipeDrawStyle(
        val cornerRadius: Float,
        val iconSize: Int,
        val horizontalPadding: Int,
        val textGap: Float,
        val bgPaint: Paint,
        val textPaint: Paint,
    )

    private var recyclerView: RecyclerView? = null
    private var emptyTextView: TextView? = null
    private var summaryCountTextView: TextView? = null
    private var swipeHintTextView: TextView? = null
    private var btnFilterActive: MaterialButton? = null
    private var btnFilterResolved: MaterialButton? = null
    private var btnFilterAll: MaterialButton? = null
    private var loader: ProgressBar? = null

    private lateinit var adapter: TicketAdapter
    private var allTickets: List<Ticket> = emptyList()
    private var currentFilter: TicketFilter = TicketFilter.ACTIVE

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
        setContentView(R.layout.activity_ticket_board)

        val mainView = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.btnBack)?.setOnClickListener { finish() }

        recyclerView = findViewById(R.id.ticketsRecyclerView)
        emptyTextView = findViewById(R.id.emptyTicketsTextView)
        summaryCountTextView = findViewById(R.id.tvTicketSummaryCount)
        swipeHintTextView = findViewById(R.id.tvTicketSwipeHint)
        btnFilterActive = findViewById(R.id.btnFilterActive)
        btnFilterResolved = findViewById(R.id.btnFilterResolved)
        btnFilterAll = findViewById(R.id.btnFilterAll)
        loader = findViewById(R.id.ticketLoader)

        val canManage = UserSession.canManageTickets(this)
        adapter = TicketAdapter(
            canManage = canManage,
            onStatusChange = { ticket, newStatus -> changeTicketStatus(ticket, newStatus) },
        )
        recyclerView?.layoutManager = LinearLayoutManager(this)
        recyclerView?.adapter = adapter

        setupControls(canManage)
        loadTickets()
    }

    private fun setupControls(canManage: Boolean) {
        val btnNew = findViewById<MaterialButton>(R.id.btnNewTicket)
        if (UserSession.canReportTickets(this)) {
            btnNew.visibility = View.VISIBLE
            btnNew.setOnClickListener {
                TicketDialogHelper.showReportDialog(
                    activity = this,
                    options = TicketDialogHelper.PreFillOptions(defaultCategory = TicketCategory.MATERIAL_SHORTAGE),
                    onTicketCreated = {
                        if (currentFilter == TicketFilter.RESOLVED) {
                            currentFilter = TicketFilter.ACTIVE
                            updateFilterTabUI()
                        }
                        loadTickets()
                    },
                )
            }
        } else {
            btnNew.visibility = View.GONE
        }

        btnFilterActive?.setOnClickListener { switchFilter(TicketFilter.ACTIVE) }
        btnFilterResolved?.setOnClickListener { switchFilter(TicketFilter.RESOLVED) }
        btnFilterAll?.setOnClickListener { switchFilter(TicketFilter.ALL) }

        if (canManage) {
            swipeHintTextView?.visibility = View.VISIBLE
            attachSwipeGestures()
        } else {
            swipeHintTextView?.visibility = View.GONE
        }
    }

    private fun switchFilter(target: TicketFilter) {
        if (currentFilter != target) {
            currentFilter = target
            updateFilterTabUI()
            applyFilterToAdapter()
        }
    }

    private fun updateFilterTabUI() {
        val tabs = listOf(
            btnFilterActive to (currentFilter == TicketFilter.ACTIVE),
            btnFilterResolved to (currentFilter == TicketFilter.RESOLVED),
            btnFilterAll to (currentFilter == TicketFilter.ALL),
        )
        val activeBg = ContextCompat.getColor(this, R.color.surface_card_elevated)
        val inactiveBg = ContextCompat.getColor(this, R.color.surface_card)
        val activeStroke = ContextCompat.getColor(this, R.color.primary_light)
        val inactiveStroke = ContextCompat.getColor(this, R.color.surface_card_stroke)
        val primaryText = ContextCompat.getColor(this, R.color.text_primary)
        val secondaryText = ContextCompat.getColor(this, R.color.text_secondary)

        for ((button, isSelected) in tabs) {
            button?.apply {
                backgroundTintList = ColorStateList.valueOf(if (isSelected) activeBg else inactiveBg)
                strokeColor = ColorStateList.valueOf(if (isSelected) activeStroke else inactiveStroke)
                setTextColor(if (isSelected) primaryText else secondaryText)
                setTypeface(null, if (isSelected) Typeface.BOLD else Typeface.NORMAL)
            }
        }
    }

    private fun loadTickets() {
        loader?.visibility = View.VISIBLE
        emptyTextView?.visibility = View.GONE

        RepositoryProvider.getRepository(this).getTickets { result ->
            loader?.visibility = View.GONE
            result.onSuccess { items ->
                allTickets = items
                applyFilterToAdapter()
            }.onFailure { err ->
                Log.e("TicketBoardActivity", "Hiba a hibajegyek betöltésekor", err)
                findViewById<View>(R.id.main)?.let { root ->
                    Snackbar.make(root, "Hiba a hibajegyek betöltésekor", Snackbar.LENGTH_LONG)
                        .setAction("ÚJRA") { loadTickets() }
                        .show()
                }
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun applyFilterToAdapter() {
        val unresolvedCount = allTickets.count { it.isUnresolved }
        summaryCountTextView?.text = "$unresolvedCount nyitott / folyamatban lévő ügy"

        val filtered = when (currentFilter) {
            TicketFilter.ACTIVE -> allTickets.filter { it.isUnresolved }
            TicketFilter.RESOLVED -> allTickets.filter { !it.isUnresolved }
            TicketFilter.ALL -> allTickets
        }
        adapter.updateItems(filtered)

        if (filtered.isEmpty()) {
            emptyTextView?.text = when (currentFilter) {
                TicketFilter.ACTIVE -> "Jelenleg nincs nyitott hibajegy."
                TicketFilter.RESOLVED -> "Még nincs lezárt hibajegy."
                TicketFilter.ALL -> "Nincs rögzített hibajegy."
            }
            emptyTextView?.visibility = View.VISIBLE
            recyclerView?.visibility = View.GONE
        } else {
            emptyTextView?.visibility = View.GONE
            recyclerView?.visibility = View.VISIBLE
        }
    }

    private fun changeTicketStatus(ticket: Ticket, targetStatus: TicketStatus, showUndo: Boolean = false) {
        if (!UserSession.canManageTickets(this)) return

        val previousStatus = ticket.ticketStatus
        val previousHandler = ticket.handledBy
        val currentManager = UserSession.getUser(this)?.name ?: "Műszakvezető"
        val handlerName = if (targetStatus == TicketStatus.OPEN) null else currentManager

        RepositoryProvider.getRepository(this).updateTicketStatus(ticket.id, targetStatus, handlerName) { result ->
            result.onSuccess {
                loadTickets()
                if (showUndo) {
                    val root = findViewById<View>(R.id.main) ?: return@onSuccess
                    val msg = if (targetStatus == TicketStatus.RESOLVED) {
                        "Hibajegy lezárva (#${ticket.id})"
                    } else {
                        "Hibajegy újranyitva (#${ticket.id})"
                    }
                    Snackbar.make(root, msg, Snackbar.LENGTH_LONG)
                        .setAction("VISSZAVONÁS") {
                            RepositoryProvider.getRepository(this)
                                .updateTicketStatus(ticket.id, previousStatus, previousHandler) { loadTickets() }
                        }
                        .show()
                }
            }.onFailure {
                Toast.makeText(this, "Nem sikerült módosítani a státuszt", Toast.LENGTH_SHORT).show()
                loadTickets()
            }
        }
    }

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
                    val target = if (item.ticketStatus == TicketStatus.RESOLVED) {
                        TicketStatus.OPEN
                    } else {
                        TicketStatus.RESOLVED
                    }
                    changeTicketStatus(item, target, showUndo = true)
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
                    val swipedTicket = adapter.getItemAt(viewHolder.bindingAdapterPosition)
                    val isReopen = swipedTicket?.ticketStatus == TicketStatus.RESOLVED
                    drawSwipeBackground(c, viewHolder.itemView, dX, isReopen, style)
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
        isReopen: Boolean,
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
                style.bgPaint.color = (if (isReopen) "#1D2C42" else "#1A332A").toColorInt()
                drawRoundRect(cardRect, style.cornerRadius, style.cornerRadius, style.bgPaint)

                val tintColor = ContextCompat.getColor(
                    this@TicketBoardActivity,
                    if (isReopen) R.color.primary_light else R.color.accent_success,
                )
                val iconRes = if (isReopen) R.drawable.ic_unarchive else R.drawable.ic_check_circle
                val label = if (isReopen) "Újranyitás" else "Megoldva"

                val iconLeft = itemView.left + style.horizontalPadding
                ContextCompat.getDrawable(this@TicketBoardActivity, iconRes)?.mutate()?.let { drawable ->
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

                val dangerColor = ContextCompat.getColor(this@TicketBoardActivity, R.color.accent_danger)
                val iconRight = itemView.right - style.horizontalPadding
                ContextCompat.getDrawable(this@TicketBoardActivity, R.drawable.ic_delete)?.mutate()?.let { drawable ->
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

    private fun confirmDeleteSwipe(position: Int, item: Ticket) {
        if (!UserSession.canManageTickets(this)) {
            adapter.notifyItemChanged(position)
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Hibajegy törlése")
            .setMessage("Biztosan végleg törlöd ezt a hibajegyet?\n\n„${item.title}”")
            .setOnCancelListener { adapter.notifyItemChanged(position) }
            .setNegativeButton("Mégse") { _, _ -> adapter.notifyItemChanged(position) }
            .setPositiveButton("Törlés") { _, _ ->
                adapter.removeAt(position)
                RepositoryProvider.getRepository(this).deleteTicket(item.id) { result ->
                    result.onSuccess {
                        Toast.makeText(this, "Hibajegy törölve", Toast.LENGTH_SHORT).show()
                        loadTickets()
                    }.onFailure {
                        Toast.makeText(this, "Hiba a törlés során", Toast.LENGTH_SHORT).show()
                        loadTickets()
                    }
                }
            }
            .show()
            .watchUserInteraction()
    }
}
