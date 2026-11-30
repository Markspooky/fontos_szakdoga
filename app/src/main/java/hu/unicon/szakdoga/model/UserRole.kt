package hu.unicon.szakdoga.model

import java.util.Locale

/**
 * Az alkalmazás egységes (kanonikus) szerepkör-modellje.
 *
 * A szerver és a helyi adatbázis a szerepkört szövegként tárolja (`DOLGOZO`, `MUSZAKVEZETO`, `ADMIN`).
 * A [fromValue] toleráns leképezést végez: a korábbi / alternatív elnevezéseket is felismeri,
 * az ismeretlen vagy hiányzó értéket pedig a legkisebb jogosultságú [DOLGOZO] szerepkörre képezi
 * (legkisebb jogosultság elve – principle of least privilege).
 */
enum class UserRole(val displayName: String) {
    DOLGOZO("Dolgozó"),
    MUSZAKVEZETO("Műszakvezető"),
    ADMIN("Admin");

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
