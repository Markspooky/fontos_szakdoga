package hu.unicon.szakdoga.model

import java.util.Locale

/**
 * Üzemi üzenőfal közleményeinek prioritási szintjei.
 */
enum class AnnouncementPriority(
    val displayName: String,
    val weight: Int,
) {
    NORMAL("Tájékoztató", 1),
    HIGH("Kiemelt", 2),
    URGENT("Sürgős", 3);

    companion object {
        fun fromValue(value: String?): AnnouncementPriority {
            val normalized = value?.trim()?.uppercase(Locale.ROOT) ?: return NORMAL
            return entries.firstOrNull { it.name == normalized } ?: NORMAL
        }
    }
}

/**
 * Üzemi hirdetmény / faliújság bejegyzés modell.
 */
data class Announcement(
    val id: Long,
    val title: String,
    val content: String,
    val priority: String,
    val authorName: String,
    val createdAt: Long,
    val expiresAt: Long? = null,
    val isArchived: Boolean = false,
) {
    val priorityLevel: AnnouncementPriority
        get() = AnnouncementPriority.fromValue(priority)

    fun isActive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        !isArchived && (expiresAt == null || expiresAt > nowMillis)
}

/**
 * Új közlemény létrehozási kérés (REST API és helyi SQLite réteg között egységes).
 */
data class CreateAnnouncementRequest(
    val title: String,
    val content: String,
    val priority: String,
    val authorName: String,
    val expiresInHours: Int? = null,
) {
    fun computeExpiresAt(nowMillis: Long): Long? =
        expiresInHours?.takeIf { it > 0 }?.let { nowMillis + it * MILLIS_PER_HOUR }

    companion object {
        const val MILLIS_PER_HOUR = 3_600_000L
    }
}

/**
 * Közlemény archiválási / visszaállítási kérés.
 */
data class ArchiveAnnouncementRequest(
    val archived: Boolean,
)

/**
 * Módosító / törlési művelet egyszerű JSON-válasza a REST végpontokhoz.
 */
data class DeleteResponse(
    val deleted: Boolean,
)

data class ArchiveResponse(
    val updated: Boolean,
)
