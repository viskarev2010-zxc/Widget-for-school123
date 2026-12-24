package com.example.widget.sync

import android.content.Context
import android.webkit.CookieManager

/**
 * Хранит все cookie дневника edu.gounn.ru, полученные после входа через ЕСИА.
 */
object DiaryCookieStore {

    private const val PREFS_NAME = "diary_prefs"
    private const val KEY_COOKIES = "cookies"
    private const val BASE_URL = "https://edu.gounn.ru"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveCookies(context: Context, cookieHeader: String?) {
        val editor = prefs(context).edit()
        if (cookieHeader.isNullOrBlank()) {
            editor.remove(KEY_COOKIES)
        } else {
            editor.putString(KEY_COOKIES, cookieHeader)
        }
        editor.apply()
    }

    fun getCookies(context: Context): String? =
        prefs(context).getString(KEY_COOKIES, null)?.takeIf { it.isNotBlank() }

    fun hasSession(context: Context): Boolean = getCookies(context) != null

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_COOKIES).apply()
    }

    /**
     * Забирает все cookie из системного CookieManager (после входа в WebView) и сохраняет их.
     */
    fun saveCurrentFromCookieManager(context: Context): Boolean {
        val cookieManager = CookieManager.getInstance()
        val cookies = cookieManager.getCookie(BASE_URL)
        if (cookies.isNullOrBlank()) return false
        cookieManager.flush()
        saveCookies(context, cookies)
        return true
    }
}
