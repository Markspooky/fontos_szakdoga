package hu.unicon.szakdoga.model

import hu.unicon.szakdoga.data.SeedData
import hu.unicon.szakdoga.db.TicketEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TicketTest {

    @Test
    fun ticketCategoryFromValue_parsesKnownValuesAndFallsBackToOther() {
        assertEquals(TicketCategory.MATERIAL_SHORTAGE, TicketCategory.fromValue("material_shortage"))
        assertEquals(TicketCategory.MACHINE_FAULT, TicketCategory.fromValue(" MACHINE_FAULT "))
        assertEquals(TicketCategory.DOC_ISSUE, TicketCategory.fromValue("DOC_ISSUE"))
        assertEquals(TicketCategory.OTHER, TicketCategory.fromValue("UNKNOWN"))
        assertEquals(TicketCategory.OTHER, TicketCategory.fromValue(null))
    }

    @Test
    fun ticketStatusFromValue_parsesAndComputesUnresolvedState() {
        assertEquals(TicketStatus.OPEN, TicketStatus.fromValue("open"))
        assertEquals(TicketStatus.IN_PROGRESS, TicketStatus.fromValue(" IN_PROGRESS "))
        assertEquals(TicketStatus.RESOLVED, TicketStatus.fromValue("RESOLVED"))
        assertEquals(TicketStatus.OPEN, TicketStatus.fromValue("INVALID"))
        assertEquals(TicketStatus.OPEN, TicketStatus.fromValue(null))

        assertTrue(TicketStatus.OPEN.isUnresolved)
        assertTrue(TicketStatus.IN_PROGRESS.isUnresolved)
        assertFalse(TicketStatus.RESOLVED.isUnresolved)
        assertTrue(TicketStatus.OPEN.sortWeight > TicketStatus.IN_PROGRESS.sortWeight)
        assertTrue(TicketStatus.IN_PROGRESS.sortWeight > TicketStatus.RESOLVED.sortWeight)
    }

    @Test
    fun ticketEntityRoundTrip_preservesAllFields() {
        val now = 1_700_000_000_000L
        val original = Ticket(
            id = 42L,
            title = "Készlethiány: Gütermann Mara",
            description = "Elfogyott a fekete 120-as orsó az 1-es soron.",
            category = TicketCategory.MATERIAL_SHORTAGE.name,
            status = TicketStatus.IN_PROGRESS.name,
            reporterName = "Szabó János",
            relatedItemRef = "SKU: GUT-120-BLK",
            handledBy = "Kovács Péter",
            createdAt = now,
            updatedAt = now + 5_000L,
        )

        val roundTripped = TicketEntity.fromModel(original).toModel()
        assertEquals(original, roundTripped)
        assertEquals(TicketCategory.MATERIAL_SHORTAGE, roundTripped.ticketCategory)
        assertEquals(TicketStatus.IN_PROGRESS, roundTripped.ticketStatus)
        assertTrue(roundTripped.isUnresolved)
    }

    @Test
    fun seedDataDefaultTickets_areUnresolvedAndContainContextReferences() {
        val seeded = SeedData.defaultTickets(1_700_000_000_000L)
        assertEquals(2, seeded.size)
        assertTrue(seeded.all { it.isUnresolved })
        assertTrue(seeded.any { it.relatedItemRef?.startsWith("SKU:") == true })
        assertTrue(seeded.any { it.relatedItemRef?.startsWith("PDF:") == true })
    }
}
