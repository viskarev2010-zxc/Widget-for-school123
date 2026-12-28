package com.example.widget.sync

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.webkit.CookieManager
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.widget.data.PrefsKeys

/**
 * Хранит все cookie дневника edu.gounn.ru, полученные после входа через ЕСИА.
 *
 * Cookie шифруются через EncryptedSharedPreferences. Старые значения из
 * открытого файла diary_prefs переносятся при первом обращении и удаляются.
 */
object DiaryCookieStore {

    private const val TAG = "DiaryCookieStore"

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
                    PrefsKeys.DIARY_SECURE_PREFS,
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
        context.applicationContext.getSharedPreferences(PrefsKeys.DIARY_PREFS, Context.MODE_PRIVATE)

    fun saveCookies(context: Context, cookieHeader: String?) {
        val prefs = securePrefs(context)
        if (prefs == null) {
            // Крайний случай: Keystore недоступен — сохраняем в старый файл,
            // чтобы вход не ломался; предупреждение уже записано в лог.
            legacyPrefs(context).edit().apply {
                if (cookieHeader.isNullOrBlank()) remove(PrefsKeys.KEY_COOKIES) else putString(PrefsKeys.KEY_COOKIES, cookieHeader)
            }.apply()
            return
        }

        prefs.edit().apply {
            if (cookieHeader.isNullOrBlank()) remove(PrefsKeys.KEY_COOKIES) else putString(PrefsKeys.KEY_COOKIES, cookieHeader)
        }.apply()
        legacyPrefs(context).edit().remove(PrefsKeys.KEY_COOKIES).apply()
    }

    fun getCookies(context: Context): String? {
        val prefs = securePrefs(context)
        if (prefs != null) {
            val stored = runCatching { prefs.getString(PrefsKeys.KEY_COOKIES, null) }
                .onFailure { error -> Log.w(TAG, "Не удалось прочитать cookie", error) }
                .getOrNull()
            if (!stored.isNullOrBlank()) return stored

            val legacy = legacyPrefs(context).getString(PrefsKeys.KEY_COOKIES, null)
            if (!legacy.isNullOrBlank()) {
                saveCookies(context, legacy)
                return legacy
            }
            return null
        }

        // Если шифрованное хранилище недоступно, не теряем сохранённую сессию.
        return legacyPrefs(context).getString(PrefsKeys.KEY_COOKIES, null)?.takeIf { it.isNotBlank() }
    }

    fun hasSession(context: Context): Boolean = getCookies(context) != null

    fun clear(context: Context) {
        securePrefs(context)?.edit()?.remove(PrefsKeys.KEY_COOKIES)?.apply()
        legacyPrefs(context).edit().remove(PrefsKeys.KEY_COOKIES).apply()
    }

    /**
     * Забирает все cookie из системного CookieManager (после входа в WebView) и сохраняет их.
     */
    fun saveCurrentFromCookieManager(context: Context): Boolean {
        val cookieManager = CookieManager.getInstance()
        val cookies = cookieManager.getCookie(DiaryContract.BASE_URL)
        if (cookies.isNullOrBlank()) return false
        cookieManager.flush()
        saveCookies(context, cookies)
        return true
    }
}
