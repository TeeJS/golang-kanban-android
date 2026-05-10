package com.schmitzplex.golangkanban.data

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("kanban_session_prefs", Context.MODE_PRIVATE)

    fun saveSession(cookieValue: String, expiresAtSeconds: Long) {
        prefs.edit()
            .putString(KEY_COOKIE, cookieValue)
            .putLong(KEY_EXPIRES, expiresAtSeconds)
            .apply()
    }

    fun getSessionCookie(): String? {
        val expires = prefs.getLong(KEY_EXPIRES, 0L)
        if (System.currentTimeMillis() / 1000 > expires) {
            clearSession()
            return null
        }
        return prefs.getString(KEY_COOKIE, null)
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    fun hasValidSession(): Boolean = getSessionCookie() != null

    companion object {
        private const val KEY_COOKIE = "cookie_value"
        private const val KEY_EXPIRES = "cookie_expires"
    }
}
