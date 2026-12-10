package hu.unicon.szakdoga.model

import java.util.Locale

/**
 * Az alkalmazásban szerepkörhöz köthető elemi jogosultságok (RBAC mátrix).
 */
enum class RolePermission(val displayName: String) {
    BROWSE_CATALOG("Cérna- és PDF-katalógus használata"),
    VIEW_ANNOUNCEMENTS("Üzenőfal közleményeinek megtekintése"),
    REPORT_TICKET("Hibajegy / hiányjelzés beküldése"),
    MANAGE_ANNOUNCEMENTS("Üzenőfal közlemény kiírása és törlése"),
    MANAGE_TICKETS("Hibajegyek státuszának kezelése"),
    CONFIGURE_DATASOURCE("Adatforrás-váltás (Oracle REST / SQLite)"),
    VIEW_TELEMETRY("Telemetriai mérések és CSV export"),
}

/**
 * Az alkalmazás egységes (kanonikus) szerepkör-modellje és jogosultsági mátrixa.
 *
 * A szerver és a helyi adatbázis a szerepkört szövegként tárolja (`DOLGOZO`, `MUSZAKVEZETO`, `ADMIN`).
 * A [fromValue] toleráns leképezést végez: a korábbi / alternatív elnevezéseket is felismeri,
 * az ismeretlen vagy hiányzó értéket pedig a legkisebb jogosultságú [DOLGOZO] szerepkörre képezi
 * (legkisebb jogosultság elve – principle of least privilege).
 */
enum class UserRole(
    val displayName: String,
    val permissions: Set<RolePermission>,
) {
    DOLGOZO(
        displayName = "Dolgozó",
        permissions = setOf(
            RolePermission.BROWSE_CATALOG,
            RolePermission.VIEW_ANNOUNCEMENTS,
            RolePermission.REPORT_TICKET,
        ),
    ),
    MUSZAKVEZETO(
        displayName = "Műszakvezető",
        permissions = setOf(
            RolePermission.BROWSE_CATALOG,
            RolePermission.VIEW_ANNOUNCEMENTS,
            RolePermission.REPORT_TICKET,
            RolePermission.MANAGE_ANNOUNCEMENTS,
            RolePermission.MANAGE_TICKETS,
        ),
    ),
    ADMIN(
        displayName = "Admin",
        permissions = RolePermission.entries.toSet(),
    );

    fun hasPermission(permission: RolePermission): Boolean = permission in permissions

    val canManageAnnouncements: Boolean
        get() = hasPermission(RolePermission.MANAGE_ANNOUNCEMENTS)

    val canManageTickets: Boolean
        get() = hasPermission(RolePermission.MANAGE_TICKETS)

    val canConfigureSystem: Boolean
        get() = hasPermission(RolePermission.CONFIGURE_DATASOURCE)

    companion object {
        private val ALIASES: Map<String, UserRole> = mapOf(
            "DOLGOZO" to DOLGOZO,
            "WORKER" to DOLGOZO,
            "MUSZAKVEZETO" to MUSZAKVEZETO,
            "MUSZI" to MUSZAKVEZETO,
            "MUESZI" to MUSZAKVEZETO,
            "SHIFT_MANAGER" to MUSZAKVEZETO,
            "ADMIN" to ADMIN,
        )

        fun fromValue(value: String?): UserRole {
            val key = value?.trim()?.uppercase(Locale.ROOT) ?: return DOLGOZO
            return ALIASES[key] ?: DOLGOZO
        }
    }
}
