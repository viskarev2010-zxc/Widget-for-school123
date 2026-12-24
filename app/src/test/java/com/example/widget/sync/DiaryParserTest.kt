package com.example.widget.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DiaryParserTest {

    private val sampleHtml = """
        <html><body>
        <ul class="ej-accordions">
          <li class="ej-accordion">
            <div class="ej-accordion__title">Математика</div>
            <div class="ej-accordion__content">
              <span class="nobr"><span><b>5</b></span>(01.12)</span>
              <span class="nobr"><span><b>3</b></span>(23.12 - испр. с 2,)</span>
              <span class="nobr"><span><b>Н</b></span>(24.12)</span>
            </div>
          </li>
          <li class="ej-accordion">
            <div class="ej-accordion__title">Физика</div>
            <div class="ej-accordion__content">
              <span class="nobr"><span><b>4</b></span>(01.12)</span>
            </div>
          </li>
        </ul>
        </body></html>
    """.trimIndent()

    @Test
    fun `parses marks, skips N and keeps only corrected mark with comment`() {
        val today = LocalDate.of(2026, 12, 24)
        val marks = DiaryParser.parseMarks(sampleHtml, today)

        assertEquals(3, marks.size)
        assertTrue(marks.none { it.value == "Н" })

        val correction = marks.first { it.value == "3" }
        assertEquals("Математика", correction.subject)
        assertEquals("испр. с 2", correction.comment)
        assertEquals(LocalDate.of(2026, 12, 23).toEpochDay(), correction.date)

        val five = marks.first { it.value == "5" }
        assertNull(five.comment)
        assertEquals(LocalDate.of(2026, 12, 1).toEpochDay(), five.date)

        val physics = marks.first { it.subject == "Физика" }
        assertEquals("4", physics.value)
    }

    @Test
    fun `december mark in january belongs to previous year`() {
        val marks = DiaryParser.parseMarks(sampleHtml, LocalDate.of(2026, 1, 10))
        val five = marks.first { it.value == "5" }
        assertEquals(LocalDate.of(2025, 12, 1).toEpochDay(), five.date)
    }

    @Test
    fun `detects valid page and expired session`() {
        val valid = "<div class=\"navigation-top-item__label\">Иван</div><ul class=\"ej-accordions\"></ul>"
        assertFalse(DiaryParser.isSessionExpired(valid))

        assertTrue(DiaryParser.isSessionExpired("<html><body><form><input type=\"password\"></form></body></html>"))
        assertTrue(DiaryParser.isSessionExpired("<a href=\"https://esia.gosuslugi.ru/login\">Войти</a>"))
        assertTrue(DiaryParser.isSessionExpired("<html><body>empty page</body></html>"))
    }

    @Test
    fun `detects captcha and service unavailable`() {
        assertTrue(DiaryParser.isServerUnavailable("<input name=\"captcha\">"))
        assertTrue(DiaryParser.isServerUnavailable("<h1>Сервис недоступен</h1>"))
        assertFalse(DiaryParser.isServerUnavailable(sampleHtml))
    }
}
