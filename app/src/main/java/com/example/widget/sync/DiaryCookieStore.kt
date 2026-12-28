package com.example.widget.sync

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.webkit.CookieManager
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Хранит все cookie дневника edu.gounn.ru, полученные после входа через ЕСИА.
 *
 * Cookie шифруются через EncryptedSharedPreferences. Старые значения из
 * открытого файла diary_prefs переносятся при первом обращении и удаляются.
 */
object DiaryCookieStore {

    private const val TAG = "DiaryCookieStore"
    private const val SECURE_PREFS_NAME = "diary_secure_prefs"
    private const val LEGACY_PREFS_NAME = "diary_prefs"
    private const val KEY_COOKIES = "cookies"
    private const val BASE_URL = "https://edu.gounn.ru"

    @Volatile
    private var securePrefs: SharedPreferences? = null

    private fun securePrefs(context: Context): SharedPreferences? {
        securePrefs?.let { return it }
        return synchronized(this) {
            securePrefs ?: runCatching {
                val appContext = context.applicationContext
                val masterKey = MasterKey.Builder(appContext)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    appContext,
                    SECURE_PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            }.onFailure { error ->
                Log.w(TAG, "Не удалось открыть зашифрованные prefs", error)
            }.getOrNull()?.also { securePrefs = it }
        }
    }

    private fun legacyPrefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)

    fun saveCookies(context: Context, cookieHeader: String?) {
        val prefs = securePrefs(context)
        if (prefs == null) {
            // Крайний случай: Keystore недоступен — сохраняем в старый файл,
            // чтобы вход не ломался; предупреждение уже записано в лог.
            legacyPrefs(context).edit().apply {
                if (cookieHeader.isNullOrBlank()) remove(KEY_COOKIES) else putString(KEY_COOKIES, cookieHeader)
            }.apply()
            return
        }

        prefs.edit().apply {
            if (cookieHeader.isNullOrBlank()) remove(KEY_COOKIES) else putString(KEY_COOKIES, cookieHeader)
        }.apply()
        legacyPrefs(context).edit().remove(KEY_COOKIES).apply()
    }

    fun getCookies(context: Context): String? {
        val prefs = securePrefs(context)
        if (prefs != null) {
            val stored = runCatching { prefs.getString(KEY_COOKIES, null) }
                .onFailure { error -> Log.w(TAG, "Не удалось прочитать cookie", error) }
                .getOrNull()
            if (!stored.isNullOrBlank()) return stored

            val legacy = legacyPrefs(context).getString(KEY_COOKIES, null)
            if (!legacy.isNullOrBlank()) {
                saveCookies(context, legacy)
                return legacy
            }
            return null
        }

        // Если шифрованное хранилище недоступно, не теряем сохранённую сессию.
        return legacyPrefs(context).getString(KEY_COOKIES, null)?.takeIf { it.isNotBlank() }
    }

    fun hasSession(context: Context): Boolean = getCookies(context) != null

    fun clear(context: Context) {
        securePrefs(context)?.edit()?.remove(KEY_COOKIES)?.apply()
        legacyPrefs(context).edit().remove(KEY_COOKIES).apply()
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
