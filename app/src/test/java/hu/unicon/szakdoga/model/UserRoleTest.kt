package hu.unicon.szakdoga.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserRoleTest {

    @Test
    fun canonicalRoleNames_mapToCorrectEnumAndDisplayName() {
        assertEquals(UserRole.DOLGOZO, UserRole.fromValue("DOLGOZO"))
        assertEquals("Dolgozó", UserRole.DOLGOZO.displayName)

        assertEquals(UserRole.MUSZAKVEZETO, UserRole.fromValue("MUSZAKVEZETO"))
        assertEquals("Műszakvezető", UserRole.MUSZAKVEZETO.displayName)

        assertEquals(UserRole.ADMIN, UserRole.fromValue("ADMIN"))
        assertEquals("Admin", UserRole.ADMIN.displayName)
    }

    @Test
    fun legacyAndAliasRoleNames_mapToCanonicalRole_caseInsensitive() {
        assertEquals(UserRole.DOLGOZO, UserRole.fromValue("worker"))
        assertEquals(UserRole.DOLGOZO, UserRole.fromValue("  dolgozo "))
        assertEquals(UserRole.MUSZAKVEZETO, UserRole.fromValue("muszi"))
        assertEquals(UserRole.MUSZAKVEZETO, UserRole.fromValue("MUESZI"))
        assertEquals(UserRole.MUSZAKVEZETO, UserRole.fromValue("SHIFT_MANAGER"))
        assertEquals(UserRole.ADMIN, UserRole.fromValue("admin"))
    }

    @Test
    fun unknownOrNullRole_defaultsToDolgozo_leastPrivilege() {
        assertEquals(UserRole.DOLGOZO, UserRole.fromValue(null))
        assertEquals(UserRole.DOLGOZO, UserRole.fromValue(""))
        assertEquals(UserRole.DOLGOZO, UserRole.fromValue("SUPERUSER"))
    }

    @Test
    fun regression_B2_muszakvezetoUserDisplaysMuszakvezeto_notDolgozo() {
        val user = User(id = 2L, username = "muszakvezeto", name = "Kovács Péter", role = "MUSZAKVEZETO")
        assertEquals(UserRole.MUSZAKVEZETO, user.userRole)
        assertEquals("Műszakvezető", user.getRoleDisplayName())
    }

    @Test
    fun rbacPermissionMatrix_enforcesDistinctCapabilitiesPerRole() {
        // DOLGOZO: read catalog/announcements + report tickets, NO management or system config
        assertTrue(UserRole.DOLGOZO.hasPermission(RolePermission.BROWSE_CATALOG))
        assertTrue(UserRole.DOLGOZO.hasPermission(RolePermission.VIEW_ANNOUNCEMENTS))
        assertTrue(UserRole.DOLGOZO.hasPermission(RolePermission.REPORT_TICKET))
        assertFalse(UserRole.DOLGOZO.canManageAnnouncements)
        assertFalse(UserRole.DOLGOZO.canManageTickets)
        assertFalse(UserRole.DOLGOZO.canConfigureSystem)

        // MUSZAKVEZETO: manages announcements & tickets, NO system config / telemetry
        assertTrue(UserRole.MUSZAKVEZETO.hasPermission(RolePermission.VIEW_ANNOUNCEMENTS))
        assertTrue(UserRole.MUSZAKVEZETO.canManageAnnouncements)
        assertTrue(UserRole.MUSZAKVEZETO.canManageTickets)
        assertFalse(UserRole.MUSZAKVEZETO.canConfigureSystem)
        assertFalse(UserRole.MUSZAKVEZETO.hasPermission(RolePermission.VIEW_TELEMETRY))

        // ADMIN: full permissions including datasource config & telemetry
        assertTrue(UserRole.ADMIN.canManageAnnouncements)
        assertTrue(UserRole.ADMIN.canManageTickets)
        assertTrue(UserRole.ADMIN.canConfigureSystem)
        assertTrue(UserRole.ADMIN.hasPermission(RolePermission.VIEW_TELEMETRY))
    }
}
