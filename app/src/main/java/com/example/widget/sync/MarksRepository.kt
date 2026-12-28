package com.example.widget.sync

import android.content.Context
import com.example.widget.data.AppDatabase
import com.example.widget.data.Mark
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Загружает оценки с https://edu.gounn.ru/?show=home по сохранённым cookie.
 * При сетевых/серверных ошибках делает до 3 попыток с exponential backoff.
 * При истечении сессии возвращает Result.failure(SessionExpiredException).
 * Последние успешные оценки остаются в Room (кэш).
 */
object MarksRepository {

    private const val MARKS_URL = "https://edu.gounn.ru/?show=home"
    private const val PREFS_NAME = "diary_prefs"
    private const val KEY_LAST_SYNC = "last_sync"
    private const val KEY_LAST_ERROR = "last_error"

    private const val MAX_ATTEMPTS = 3
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 15_000

    fun lastSyncTime(context: Context): Long =
        prefs(context).getLong(KEY_LAST_SYNC, 0L)

    fun lastError(context: Context): String? =
        prefs(context).getString(KEY_LAST_ERROR, null)

    fun isSessionExpired(context: Context): Boolean {
        val error = lastError(context) ?: return false
        return error.contains("сессия", ignoreCase = true)
    }

    suspend fun syncMarks(context: Context): Result<List<Mark>> = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val cookies = DiaryCookieStore.getCookies(appContext)
            ?: return@withContext Result.failure(SessionExpiredException())

        var attempt = 0
        var lastError: Throwable? = null

        while (attempt < MAX_ATTEMPTS) {
            try {
                val html = fetchMarksPage(cookies)
                validateHtml(html)

                val marks = DiaryParser.parseMarks(html)
                val dao = AppDatabase.getInstance(appContext).markDao()
                dao.replaceAll(marks)

                prefs(appContext).edit()
                    .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
                    .remove(KEY_LAST_ERROR)
                    .apply()

                return@withContext Result.success(marks)
            } catch (e: CancellationException) {
                throw e
            } catch (e: SessionExpiredException) {
                prefs(appContext).edit().putString(KEY_LAST_ERROR, e.message).apply()
                return@withContext Result.failure(e)
            } catch (e: HttpException) {
                lastError = e
                val retriable = e.code in 500..599
                if (!retriable || attempt >= MAX_ATTEMPTS - 1) {
                    prefs(appContext).edit().putString(KEY_LAST_ERROR, e.message).apply()
                    return@withContext Result.failure(e)
                }
            } catch (e: IOException) {
                lastError = e
                if (attempt >= MAX_ATTEMPTS - 1) {
                    prefs(appContext).edit().putString(KEY_LAST_ERROR, e.message).apply()
                    return@withContext Result.failure(e)
                }
            } catch (e: Exception) {
                prefs(appContext).edit().putString(KEY_LAST_ERROR, e.message).apply()
                return@withContext Result.failure(e)
            }

            // Exponential backoff: 1s, 2s, 4s...
            delay(1000L * (1L shl attempt))
            attempt++
        }

        Result.failure(lastError ?: IllegalStateException("Не удалось загрузить оценки"))
    }

    private fun fetchMarksPage(cookies: String): String {
        val connection = (URL(MARKS_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Cookie", cookies)
            setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            setRequestProperty("Accept-Language", "ru-RU,ru;q=0.9")
            setRequestProperty("Referer", MARKS_URL)
            setRequestProperty("Sec-Fetch-Site", "same-origin")
            setRequestProperty("Sec-Fetch-Mode", "navigate")
            setRequestProperty("Sec-Fetch-Dest", "document")
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) " +
                    "Chrome/120.0 Mobile Safari/537.36"
            )
        }

        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            when {
                code in 500..599 -> throw HttpException(code)
                code == 401 || code == 403 -> throw SessionExpiredException()
                code !in 200..299 -> throw HttpException(code)
            }
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun validateHtml(html: String) {
        if (DiaryParser.isServerUnavailable(html)) throw HttpException(503)
        if (DiaryParser.isSessionExpired(html)) throw SessionExpiredException()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
