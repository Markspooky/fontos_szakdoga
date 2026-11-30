package hu.unicon.szakdoga.model

data class User(
    val id: Long,
    val username: String,
    val name: String,
    /** Nyers szerepkör-szöveg (JSON / adatbázis kompatibilitás miatt marad String). */
    val role: String
) {
    /** Típusbiztos szerepkör – minden jogosultsági döntés ezt használja. */
    val userRole: UserRole
        get() = UserRole.fromValue(role)

    fun getRoleDisplayName(): String = userRole.displayName
}

data class LoginRequest(
    val username: String
)
