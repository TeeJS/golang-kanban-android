package com.schmitzplex.golangkanban.data.api

import com.schmitzplex.golangkanban.data.SessionManager
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PersistentCookieJar @Inject constructor(
    private val sessionManager: SessionManager
) : CookieJar {

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.find { it.name == "kanban_session" }?.let { cookie ->
            sessionManager.saveSession(cookie.value, cookie.expiresAt / 1000)
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val value = sessionManager.getSessionCookie() ?: return emptyList()
        return listOf(
            Cookie.Builder()
                .name("kanban_session")
                .value(value)
                .domain(url.host)
                .path("/")
                .build()
        )
    }
}
