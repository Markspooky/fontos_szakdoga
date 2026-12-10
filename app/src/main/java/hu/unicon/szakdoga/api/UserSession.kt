package hu.unicon.szakdoga.api

import android.content.Context
import com.google.gson.Gson
import hu.unicon.szakdoga.model.RolePermission
import hu.unicon.szakdoga.model.User
import hu.unicon.szakdoga.model.UserRole
import hu.unicon.szakdoga.util.SessionTimeoutManager

object UserSession {
    private const val PREFS_NAME = "user_session_prefs"
    private const val KEY_CURRENT_USER = "current_user"
    private val gson = Gson()

    fun getUser(context: Context): User? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_CURRENT_USER, null) ?: return null
        return try {
            gson.fromJson(json, User::class.java)
        } catch (_: Exception) {
            null
        }
    }

    fun saveUser(context: Context, user: User) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = gson.toJson(user)
        prefs.edit().putString(KEY_CURRENT_USER, json).apply()
        SessionTimeoutManager.startOrReset()
    }

    fun logout(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_CURRENT_USER).apply()
        SessionTimeoutManager.stop()
    }

    fun isLoggedIn(context: Context): Boolean = getUser(context) != null

    fun getRole(context: Context): UserRole? = getUser(context)?.userRole

    fun hasPermission(context: Context, permission: RolePermission): Boolean {
        val role = getRole(context) ?: return false
        return role.hasPermission(permission)
    }

    fun isAdmin(context: Context): Boolean =
        hasPermission(context, RolePermission.CONFIGURE_DATASOURCE)

    fun canManageAnnouncements(context: Context): Boolean =
        hasPermission(context, RolePermission.MANAGE_ANNOUNCEMENTS)

    fun canReportTickets(context: Context): Boolean =
        hasPermission(context, RolePermission.REPORT_TICKET)

    fun canManageTickets(context: Context): Boolean =
        hasPermission(context, RolePermission.MANAGE_TICKETS)
}
