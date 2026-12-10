package hu.unicon.szakdoga.adapter

import android.annotation.SuppressLint
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import hu.unicon.szakdoga.R
import hu.unicon.szakdoga.model.Announcement
import hu.unicon.szakdoga.model.AnnouncementPriority
import hu.unicon.szakdoga.model.CreateAnnouncementRequest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AnnouncementAdapter : RecyclerView.Adapter<AnnouncementAdapter.ViewHolder>() {

    private val items = mutableListOf<Announcement>()

    @SuppressLint("NotifyDataSetChanged")
    fun updateItems(newItems: List<Announcement>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun getItemAt(position: Int): Announcement? = items.getOrNull(position)

    fun removeAt(position: Int): Announcement? {
        if (position !in items.indices) return null
        val removed = items.removeAt(position)
        notifyItemRemoved(position)
        return removed
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_announcement, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val accentBar: View = itemView.findViewById(R.id.priorityAccentBar)
        private val priorityBadge: TextView = itemView.findViewById(R.id.tvPriorityBadge)
        private val expiryInfo: TextView = itemView.findViewById(R.id.tvExpiryInfo)
        private val titleText: TextView = itemView.findViewById(R.id.tvAnnouncementTitle)
        private val contentText: TextView = itemView.findViewById(R.id.tvAnnouncementContent)
        private val metaText: TextView = itemView.findViewById(R.id.tvAnnouncementMeta)

        @SuppressLint("SetTextI18n")
        fun bind(item: Announcement) {
            val ctx = itemView.context
            val level = item.priorityLevel
            val (barColorRes, badgeTextRes, badgeBgRes) = when (level) {
                AnnouncementPriority.URGENT -> Triple(
                    R.color.accent_danger,
                    R.color.accent_danger,
                    R.color.accent_danger_bg,
                )
                AnnouncementPriority.HIGH -> Triple(
                    R.color.accent_warning,
                    R.color.accent_warning,
                    R.color.accent_warning_bg,
                )
                AnnouncementPriority.NORMAL -> Triple(
                    R.color.primary_light,
                    R.color.accent_sku_text,
                    R.color.accent_sku_bg,
                )
            }

            accentBar.setBackgroundColor(ContextCompat.getColor(ctx, barColorRes))
            priorityBadge.text = level.displayName
            priorityBadge.setTextColor(ContextCompat.getColor(ctx, badgeTextRes))
            (priorityBadge.background?.mutate() as? GradientDrawable)?.setColor(
                ContextCompat.getColor(ctx, badgeBgRes)
            )

            expiryInfo.text = if (item.isArchived) {
                "Archivált"
            } else {
                formatRemainingValidity(item.expiresAt)
            }
            titleText.text = item.title
            contentText.text = item.content

            val dateFormatter = SimpleDateFormat("yyyy.MM.dd. HH:mm", Locale.ROOT)
            val formattedDate = dateFormatter.format(Date(item.createdAt))
            metaText.text = "Kiírta: ${item.authorName}  •  $formattedDate"
        }

        private fun formatRemainingValidity(expiresAt: Long?): String {
            val remainingMs = expiresAt?.minus(System.currentTimeMillis())
            val remainingHours = remainingMs?.div(CreateAnnouncementRequest.MILLIS_PER_HOUR)
            return when {
                expiresAt == null -> "Visszavonásig"
                remainingMs != null && remainingMs <= 0L -> "Lejárt"
                remainingHours != null && remainingHours >= 24L -> "Lejár: ${remainingHours / 24L} nap múlva"
                remainingHours != null && remainingHours >= 1L -> "Lejár: $remainingHours óra múlva"
                else -> "Lejár: <1 órán belül"
            }
        }
    }
}
