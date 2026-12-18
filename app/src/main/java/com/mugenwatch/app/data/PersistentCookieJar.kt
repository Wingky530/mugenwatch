package com.mugenwatch.app.data

import android.content.Context
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

class PersistentCookieJar(context: Context) : CookieJar {
    private val preferences = context.applicationContext
        .getSharedPreferences("mugen_cookies", Context.MODE_PRIVATE)

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val key = url.host
        val stored = (preferences.getStringSet(key, emptySet()) ?: emptySet<String>()).toMutableSet()
        cookies.forEach { cookie ->
            stored.removeAll { existing -> existing.startsWith("${cookie.name}=") }
            stored.add(cookie.toString())
        }
        preferences.edit().putStringSet(key, stored).apply()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val stored = preferences.getStringSet(url.host, emptySet()) ?: emptySet<String>()
        return stored.mapNotNull { raw -> Cookie.parse(url, raw) }
    }
}
