package com.example.widget.domain

import com.example.widget.data.Lesson
import com.example.widget.domain.ScheduleStatusCalculator.ScheduleStatus
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleStatusCalculatorTest {

    private fun lesson(
        number: Int,
        subject: String,
        start: String,
        end: String
    ) = Lesson(
        id = number.toLong(),
        dayOfWeek = 1,
        lessonNumber = number,
        subject = subject,
        startTime = start,
        endTime = end
    )

    private val lessons = listOf(
        lesson(1, "Математика", "08:30", "09:15"),
        lesson(2, "Физика", "09:25", "10:10"),
        lesson(3, "Химия", "10:20", "11:05")
    )

    @Test
    fun `day off returns NoLessonsToday`() {
        val status = ScheduleStatusCalculator.calculate(lessons, true, LocalTime.of(9, 0))
        assertEquals(ScheduleStatus.NoLessonsToday, status)
    }

    @Test
    fun `empty and invalid schedule returns NoLessonsToday`() {
        assertEquals(
            ScheduleStatus.NoLessonsToday,
            ScheduleStatusCalculator.calculate(emptyList(), false, LocalTime.of(9, 0))
        )

        val invalid = listOf(
            lesson(1, "Плохое время", "8:30", "09:15"),
            lesson(2, "Конец раньше начала", "10:00", "09:00")
        )
        assertEquals(
            ScheduleStatus.NoLessonsToday,
            ScheduleStatusCalculator.calculate(invalid, false, LocalTime.of(9, 0))
        )
    }

    @Test
    fun `before first lesson returns Break`() {
        val status = ScheduleStatusCalculator.calculate(lessons, false, LocalTime.of(8, 0))
        assertTrue(status is ScheduleStatus.Break)
        status as ScheduleStatus.Break
        assertEquals("Математика", status.nextSubject)
        assertEquals(30, status.minutesUntilStart)
        assertEquals("3 ч 5 мин", status.timeUntilDayEnd)
    }

    @Test
    fun `exact first lesson start returns LessonInProgress with zero progress`() {
        val status = ScheduleStatusCalculator.calculate(lessons, false, LocalTime.of(8, 30))
        assertTrue(status is ScheduleStatus.LessonInProgress)
        status as ScheduleStatus.LessonInProgress
        assertEquals("Математика", status.subject)
        assertEquals(0f, status.progress, 0.0001f)
        assertEquals(45, status.minutesLeft)
        assertEquals("Физика", status.nextSubject)
        assertEquals("09:25", status.nextStartTime)
        assertEquals("2 ч 35 мин", status.timeUntilDayEnd)
    }

    @Test
    fun `during lesson returns LessonInProgress with calculated progress`() {
        val status = ScheduleStatusCalculator.calculate(lessons, false, LocalTime.of(8, 45))
        assertTrue(status is ScheduleStatus.LessonInProgress)
        status as ScheduleStatus.LessonInProgress
        assertEquals("Математика", status.subject)
        assertEquals(15f / 45f, status.progress, 0.0001f)
        assertEquals(30, status.minutesLeft)
        assertEquals("Физика", status.nextSubject)
        assertEquals("09:25", status.nextStartTime)
    }

    @Test
    fun `exact lesson end returns Break to next lesson`() {
        val status = ScheduleStatusCalculator.calculate(lessons, false, LocalTime.of(9, 15))
        assertTrue(status is ScheduleStatus.Break)
        status as ScheduleStatus.Break
        assertEquals("Физика", status.nextSubject)
        assertEquals(10, status.minutesUntilStart)
    }

    @Test
    fun `during break returns Break`() {
        val status = ScheduleStatusCalculator.calculate(lessons, false, LocalTime.of(9, 20))
        assertTrue(status is ScheduleStatus.Break)
        status as ScheduleStatus.Break
        assertEquals("Физика", status.nextSubject)
        assertEquals(5, status.minutesUntilStart)
    }

    @Test
    fun `exact second lesson start returns LessonInProgress`() {
        val status = ScheduleStatusCalculator.calculate(lessons, false, LocalTime.of(9, 25))
        assertTrue(status is ScheduleStatus.LessonInProgress)
        status as ScheduleStatus.LessonInProgress
        assertEquals("Физика", status.subject)
        assertEquals(0f, status.progress, 0.0001f)
        assertEquals("Химия", status.nextSubject)
        assertEquals("10:20", status.nextStartTime)
    }

    @Test
    fun `exact last lesson end returns LessonsFinished`() {
        assertEquals(
            ScheduleStatus.LessonsFinished,
            ScheduleStatusCalculator.calculate(lessons, false, LocalTime.of(11, 5))
        )
    }

    @Test
    fun `after last lesson returns LessonsFinished`() {
        assertEquals(
            ScheduleStatus.LessonsFinished,
            ScheduleStatusCalculator.calculate(lessons, false, LocalTime.of(12, 0))
        )
    }

    @Test
    fun `minutes until start rounds up partial minute`() {
        val status = ScheduleStatusCalculator.calculate(
            lessons,
            false,
            LocalTime.of(8, 29, 30)
        )
        assertTrue(status is ScheduleStatus.Break)
        status as ScheduleStatus.Break
        assertEquals(1, status.minutesUntilStart)
    }

    @Test
    fun `invalid lesson is ignored if valid lessons exist`() {
        val mixed = listOf(
            lesson(1, "Плохое время", "8:30", "09:15"),
            lesson(2, "Физика", "09:25", "10:10")
        )
        val status = ScheduleStatusCalculator.calculate(mixed, false, LocalTime.of(8, 0))
        assertTrue(status is ScheduleStatus.Break)
        status as ScheduleStatus.Break
        assertEquals("Физика", status.nextSubject)
        assertEquals(85, status.minutesUntilStart)
    }
}
