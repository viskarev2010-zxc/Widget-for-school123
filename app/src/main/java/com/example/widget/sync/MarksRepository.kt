package com.example.widget.sync

import android.content.Context
import android.util.Log
import com.example.widget.data.AppDatabase
import com.example.widget.data.Mark
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Загружает оценки с https://edu.gounn.ru/?show=home по сохранённым cookie.
 * При сетевых/серверных ошибках делает до 3 попыток с exponential backoff.
 * При истечении сессии возвращает Result.failure(SessionExpiredException).
 * Последние успешные оценки остаются в Room (кэш).
 */
object MarksRepository {

    private const val TAG = "MarksRepository"
    private const val MAX_ATTEMPTS = 3
    private const val INITIAL_BACKOFF_MS = 1_000L

    fun lastSyncTime(context: Context): Long = DiarySyncState.lastSyncTime(context)

    fun lastError(context: Context): String? = DiarySyncState.lastError(context)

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
                val html = DiaryHttpClient.fetchMarksPage(cookies)
                validateHtml(html)

                val marks = DiaryParser.parseMarks(html)
                val dao = AppDatabase.getInstance(appContext).markDao()
                dao.replaceAll(marks)

                DiarySyncState.markSuccess(appContext)
                return@withContext Result.success(marks)
            } catch (e: CancellationException) {
                throw e
            } catch (e: SessionExpiredException) {
                DiarySyncState.markError(appContext, e.message)
                Log.w(TAG, "Сессия дневника истекла", e)
                return@withContext Result.failure(e)
            } catch (e: HttpException) {
                lastError = e
                val retriable = e.code in 500..599
                if (!retriable || attempt >= MAX_ATTEMPTS - 1) {
                    DiarySyncState.markError(appContext, e.message)
                    Log.w(TAG, "Ошибка HTTP при загрузке оценок", e)
                    return@withContext Result.failure(e)
                }
            } catch (e: IOException) {
                lastError = e
                if (attempt >= MAX_ATTEMPTS - 1) {
                    DiarySyncState.markError(appContext, e.message)
                    Log.w(TAG, "Сетевая ошибка при загрузке оценок", e)
                    return@withContext Result.failure(e)
                }
            } catch (e: Exception) {
                DiarySyncState.markError(appContext, e.message)
                Log.w(TAG, "Не удалось загрузить оценки", e)
                return@withContext Result.failure(e)
            }

            // Exponential backoff: 1s, 2s, 4s...
            delay(INITIAL_BACKOFF_MS * (1L shl attempt))
            attempt++
        }

        Result.failure(lastError ?: IllegalStateException("Не удалось загрузить оценки"))
    }

    private fun validateHtml(html: String) {
        if (DiaryParser.isServerUnavailable(html)) throw HttpException(503)
        if (DiaryParser.isSessionExpired(html)) throw SessionExpiredException()
    }
}
