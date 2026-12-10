package hu.unicon.szakdoga.model

import hu.unicon.szakdoga.data.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnouncementTest {

    @Test
    fun priorityFromValue_handlesCaseAndFallsBackToNormal() {
        assertEquals(AnnouncementPriority.URGENT, AnnouncementPriority.fromValue("urgent"))
        assertEquals(AnnouncementPriority.HIGH, AnnouncementPriority.fromValue(" HIGH "))
        assertEquals(AnnouncementPriority.NORMAL, AnnouncementPriority.fromValue("NORMAL"))
        assertEquals(AnnouncementPriority.NORMAL, AnnouncementPriority.fromValue("UNKNOWN"))
        assertEquals(AnnouncementPriority.NORMAL, AnnouncementPriority.fromValue(null))
    }

    @Test
    fun announcementIsActive_respectsArchivedFlagAndExpiry() {
        val now = 1_700_000_000_000L
        val permanent = Announcement(1, "Cím", "Szöveg", "NORMAL", "Admin", now, expiresAt = null)
        val active = Announcement(2, "Cím", "Szöveg", "HIGH", "Műszakvezető", now, expiresAt = now + 60_000L)
        val expired = Announcement(3, "Cím", "Szöveg", "URGENT", "Műszakvezető", now - 120_000L, expiresAt = now - 1L)
        val archived = Announcement(4, "Cím", "Szöveg", "HIGH", "Admin", now, expiresAt = null, isArchived = true)

        assertTrue(permanent.isActive(now))
        assertTrue(active.isActive(now))
        assertFalse(expired.isActive(now))
        assertFalse(archived.isActive(now))
    }

    @Test
    fun createAnnouncementRequest_computesExactExpiryTimestamp() {
        val now = 1_000_000L
        val shiftReq = CreateAnnouncementRequest("Teszt", "Tartalom", "HIGH", "Kovács Péter", expiresInHours = 8)
        assertEquals(now + 8 * 3_600_000L, shiftReq.computeExpiresAt(now))

        val permanentReq = CreateAnnouncementRequest("Teszt", "Tartalom", "NORMAL", "Admin", expiresInHours = null)
        assertNull(permanentReq.computeExpiresAt(now))
    }

    @Test
    fun seedDataDefaultAnnouncements_areActiveAtCreationTime() {
        val now = 1_700_000_000_000L
        val seeded = SeedData.defaultAnnouncements(now)
        assertTrue(seeded.isNotEmpty())
        assertTrue(seeded.all { it.isActive(now) && !it.isArchived })
    }
}
