package hu.unicon.szakdoga.model

import java.util.Locale

/**
 * Üzemi hibabejelentések / hiányjelzések kategóriái.
 */
enum class TicketCategory(val displayName: String) {
    MATERIAL_SHORTAGE("Anyaghiány"),
    MACHINE_FAULT("Géphiba"),
    DOC_ISSUE("Dokumentáció hiba"),
    OTHER("Egyéb észrevétel");

    companion object {
        fun fromValue(value: String?): TicketCategory {
            val normalized = value?.trim()?.uppercase(Locale.ROOT) ?: return OTHER
            return entries.firstOrNull { it.name == normalized } ?: OTHER
        }
    }
}

/**
 * Hibajegy életciklus-állapotai.
 */
enum class TicketStatus(
    val displayName: String,
    val sortWeight: Int,
) {
    OPEN("Nyitott", 3),
    IN_PROGRESS("Folyamatban", 2),
    RESOLVED("Megoldva", 1);

    val isUnresolved: Boolean
        get() = this != RESOLVED

    companion object {
        fun fromValue(value: String?): TicketStatus {
            val normalized = value?.trim()?.uppercase(Locale.ROOT) ?: return OPEN
            return entries.firstOrNull { it.name == normalized } ?: OPEN
        }
    }
}

/**
 * Üzemi hibabejelentés / hiányjelzés modell.
 */
data class Ticket(
    val id: Long,
    val title: String,
    val description: String,
    val category: String,
    val status: String,
    val reporterName: String,
    val relatedItemRef: String? = null,
    val handledBy: String? = null,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
) {
    val ticketCategory: TicketCategory
        get() = TicketCategory.fromValue(category)

    val ticketStatus: TicketStatus
        get() = TicketStatus.fromValue(status)

    val isUnresolved: Boolean
        get() = ticketStatus.isUnresolved
}

/**
 * Új hibajegy beküldési kérés (REST API és helyi SQLite réteg között egységes).
 */
data class CreateTicketRequest(
    val title: String,
    val description: String,
    val category: String,
    val reporterName: String,
    val relatedItemRef: String? = null,
)

/**
 * Hibajegy státuszfrissítési kérés (csak Műszakvezető és Admin jogosultsággal).
 */
data class UpdateTicketStatusRequest(
    val status: String,
    val handledBy: String? = null,
)

data class StatusUpdateResponse(
    val updated: Boolean,
)
