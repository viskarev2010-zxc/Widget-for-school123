package com.example.widget.worker

import com.example.widget.data.Lesson
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextLessonNotificationTest {

    private fun lesson(start: String, subject: String) = Lesson(
        id = 0,
        dayOfWeek = 1,
        lessonNumber = 1,
        subject = subject,
        startTime = start,
        endTime = "09:15"
    )

    private val lessons = listOf(
        lesson("08:30", "Математика"),
        lesson("10:00", "Физика"),
        lesson("11:00", "Химия")
    )

    @Test
    fun `before school returns first lesson`() {
        val next = NextLessonNotification.findNextLesson(lessons, false, LocalTime.of(8, 0))
        assertEquals("Математика", next?.subject)
    }

    @Test
    fun `during lesson returns following lesson`() {
        val next = NextLessonNotification.findNextLesson(lessons, false, LocalTime.of(8, 45))
        assertEquals("Физика", next?.subject)
        assertEquals("10:00", next?.startTime)
    }

    @Test
    fun `during break returns next upcoming lesson`() {
        val next = NextLessonNotification.findNextLesson(lessons, false, LocalTime.of(9, 20))
        assertEquals("Физика", next?.subject)
    }

    @Test
    fun `after last lesson returns null`() {
        assertNull(NextLessonNotification.findNextLesson(lessons, false, LocalTime.of(12, 0)))
    }

    @Test
    fun `day off returns null`() {
        assertNull(NextLessonNotification.findNextLesson(lessons, true, LocalTime.of(8, 0)))
    }
}
