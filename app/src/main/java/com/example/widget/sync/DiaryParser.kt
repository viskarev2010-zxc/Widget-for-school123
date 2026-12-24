package com.example.widget.sync

import com.example.widget.data.Mark
import org.jsoup.Jsoup
import java.time.LocalDate

/**
 * Парсер оценок со страницы https://edu.gounn.ru/?show=home.
 */
object DiaryParser {

    private const val USER_LABEL_CLASS = "navigation-top-item__label"
    private val PASSWORD_INPUT_REGEX = Regex(
        """<input[^>]+type\s*=\s*["']?password["']?""",
        RegexOption.IGNORE_CASE
    )
    private val MARK_DATE_REGEX = Regex(
        """\(\s*(\d{1,2})\.(\d{1,2})(?:\s*-\s*([^)]*))?\)"""
    )

    fun isSessionExpired(html: String): Boolean {
        if (PASSWORD_INPUT_REGEX.containsMatchIn(html)) return true
        val lower = html.lowercase()
        if (lower.contains("esia.gosuslugi.ru") || lower.contains("login.gosuslugi.ru")) return true
        if (lower.contains("journal-app/login") || lower.contains("auth/login")) return true
        return !html.contains(USER_LABEL_CLASS)
    }

    fun isServerUnavailable(html: String): Boolean {
        if (html.contains("Сервис недоступен", ignoreCase = true)) return true
        val lower = html.lowercase()
        return lower.contains("name=\"captcha\"") ||
            lower.contains("name='captcha'") ||
            lower.contains("id=\"captcha\"") ||
            lower.contains("g-recaptcha") ||
            lower.contains("class=\"captcha")
    }

    fun parseMarks(html: String, today: LocalDate = LocalDate.now()): List<Mark> {
        val document = Jsoup.parse(html)
        val result = mutableListOf<Mark>()

        document.select("ul.ej-accordions .ej-accordion__title").forEach { titleElement ->
            val subject = titleElement.text().trim()
            if (subject.isEmpty()) return@forEach

            val accordion = titleElement.closest(".ej-accordion") ?: titleElement.parent()
                ?: return@forEach

            accordion.select(".ej-accordion__content span.nobr").forEach { markElement ->
                val value = markElement.selectFirst("b")?.text()?.trim()
                    ?: markElement.text().substringBefore("(").trim()
                if (value.isEmpty() || value.equals("Н", ignoreCase = true)) {
                    return@forEach
                }

                val text = markElement.text()
                val match = MARK_DATE_REGEX.find(text) ?: return@forEach
                val day = match.groupValues[1].toIntOrNull() ?: return@forEach
                val month = match.groupValues[2].toIntOrNull() ?: return@forEach
                val comment = match.groupValues.getOrNull(3)
                    ?.trim()
                    ?.trimEnd(',')
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }

                val epochDay = toEpochDay(day, month, today) ?: return@forEach

                result += Mark(
                    subject = subject,
                    value = value,
                    date = epochDay,
                    comment = comment
                )
            }
        }

        return result.distinctBy { listOf(it.subject, it.value, it.date, it.comment) }
    }

    private fun toEpochDay(day: Int, month: Int, today: LocalDate): Long? {
        val year = if (month > today.monthValue) today.year - 1 else today.year
        return runCatching { LocalDate.of(year, month, day).toEpochDay() }.getOrNull()
    }
}
