package hu.unicon.szakdoga.adapter

import android.annotation.SuppressLint
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import hu.unicon.szakdoga.R
import hu.unicon.szakdoga.model.Ticket
import hu.unicon.szakdoga.model.TicketStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TicketAdapter(
    private val canManage: Boolean,
    private val onStatusChange: (Ticket, TicketStatus) -> Unit,
) : RecyclerView.Adapter<TicketAdapter.TicketViewHolder>() {

    private val items = mutableListOf<Ticket>()

    fun updateItems(newItems: List<Ticket>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun getItemAt(position: Int): Ticket? = items.getOrNull(position)

    fun removeAt(position: Int): Ticket? {
        if (position !in items.indices) return null
        val removed = items.removeAt(position)
        notifyItemRemoved(position)
        return removed
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TicketViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_ticket, parent, false)
        return TicketViewHolder(view)
    }

    override fun onBindViewHolder(holder: TicketViewHolder, position: Int) {
        holder.bind(items[position], canManage, onStatusChange)
    }

    override fun getItemCount(): Int = items.size

    class TicketViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val statusStrip: View = itemView.findViewById(R.id.ticketStatusStrip)
        private val statusBadge: TextView = itemView.findViewById(R.id.tvTicketStatusBadge)
        private val categoryText: TextView = itemView.findViewById(R.id.tvTicketCategory)
        private val titleText: TextView = itemView.findViewById(R.id.tvTicketTitle)
        private val relatedRefText: TextView = itemView.findViewById(R.id.tvTicketRelatedRef)
        private val descText: TextView = itemView.findViewById(R.id.tvTicketDescription)
        private val metaText: TextView = itemView.findViewById(R.id.tvTicketMeta)
        private val managerActions: View = itemView.findViewById(R.id.ticketManagerActions)
        private val btnInProgress: MaterialButton = itemView.findViewById(R.id.btnTicketInProgress)
        private val btnResolveToggle: MaterialButton = itemView.findViewById(R.id.btnTicketResolveToggle)

        @SuppressLint("SetTextI18n")
        fun bind(
            item: Ticket,
            canManage: Boolean,
            onStatusChange: (Ticket, TicketStatus) -> Unit,
        ) {
            val ctx = itemView.context
            val status = item.ticketStatus
            val (accentColorRes, badgeBgColorRes) = when (status) {
                TicketStatus.OPEN -> R.color.accent_danger to R.color.accent_danger_bg
                TicketStatus.IN_PROGRESS -> R.color.accent_warning to R.color.accent_warning_bg
                TicketStatus.RESOLVED -> R.color.accent_success to R.color.accent_success_bg
            }

            val accentColor = ContextCompat.getColor(ctx, accentColorRes)
            val badgeBgColor = ContextCompat.getColor(ctx, badgeBgColorRes)
            statusStrip.setBackgroundColor(accentColor)
            statusBadge.text = status.displayName
            statusBadge.setTextColor(accentColor)
            (statusBadge.background?.mutate() as? GradientDrawable)?.setColor(badgeBgColor)

            categoryText.text = "#${item.id}  •  ${item.ticketCategory.displayName}"
            titleText.text = item.title
            descText.text = item.description

            if (!item.relatedItemRef.isNullOrBlank()) {
                relatedRefText.text = item.relatedItemRef
                relatedRefText.visibility = View.VISIBLE
            } else {
                relatedRefText.visibility = View.GONE
            }

            val dateFormatter = SimpleDateFormat("yyyy.MM.dd. HH:mm", Locale.forLanguageTag("hu-HU"))
            val createdStr = dateFormatter.format(Date(item.createdAt))
            val handlerSuffix = item.handledBy?.takeIf { it.isNotBlank() }?.let { "  •  Kezeli: $it" }.orEmpty()
            metaText.text = "Beküldte: ${item.reporterName}  •  $createdStr$handlerSuffix"

            if (canManage) {
                managerActions.visibility = View.VISIBLE
                bindManagerButtons(item, status, onStatusChange)
            } else {
                managerActions.visibility = View.GONE
            }
        }

        private fun bindManagerButtons(
            item: Ticket,
            status: TicketStatus,
            onStatusChange: (Ticket, TicketStatus) -> Unit,
        ) {
            val ctx = itemView.context
            if (status == TicketStatus.OPEN) {
                btnInProgress.visibility = View.VISIBLE
                btnInProgress.setOnClickListener { onStatusChange(item, TicketStatus.IN_PROGRESS) }
            } else {
                btnInProgress.visibility = View.GONE
            }

            if (status == TicketStatus.RESOLVED) {
                btnResolveToggle.text = "Újranyitás"
                btnResolveToggle.setTextColor(ContextCompat.getColor(ctx, R.color.primary_light))
                btnResolveToggle.setOnClickListener { onStatusChange(item, TicketStatus.OPEN) }
            } else {
                btnResolveToggle.text = "Megoldva"
                btnResolveToggle.setTextColor(ContextCompat.getColor(ctx, R.color.accent_success))
                btnResolveToggle.setOnClickListener { onStatusChange(item, TicketStatus.RESOLVED) }
            }
        }
    }
}
