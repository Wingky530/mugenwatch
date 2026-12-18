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
        val stored = preferences.getStringSet(key, emptySet()).orElse(emptySet()).toMutableSet()
        cookies.forEach { cookie ->
            stored.removeAll { existing -> existing.startsWith("${cookie.name}=") }
            stored.add(cookie.toString())
        }
        preferences.edit().putStringSet(key, stored).apply()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        return preferences.getStringSet(url.host, emptySet()).orElse(emptySet())
            .mapNotNull { raw -> Cookie.parse(url, raw) }
    }
}
