package com.example.widget.sync

import java.net.HttpURLConnection
import java.net.URL

/**
 * HTTP-запрос страницы оценок дневника edu.gounn.ru.
 */
internal object DiaryHttpClient {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/120.0 Mobile Safari/537.36"

    fun fetchMarksPage(cookies: String): String {
        val connection = (URL(DiaryContract.MARKS_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Cookie", cookies)
            setRequestProperty(
                "Accept",
                "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8"
            )
            setRequestProperty("Accept-Language", "ru-RU,ru;q=0.9")
            setRequestProperty("Referer", DiaryContract.MARKS_URL)
            setRequestProperty("Sec-Fetch-Site", "same-origin")
            setRequestProperty("Sec-Fetch-Mode", "navigate")
            setRequestProperty("Sec-Fetch-Dest", "document")
            setRequestProperty("User-Agent", USER_AGENT)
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
}
