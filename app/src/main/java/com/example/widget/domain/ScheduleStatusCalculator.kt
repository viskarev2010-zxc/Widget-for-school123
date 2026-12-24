package com.example.widget.domain

import com.example.widget.data.Lesson
import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Рассчитывает состояние виджета по урокам на текущий день.
 * Время уроков хранится в формате "HH:mm" (например, "08:30").
 */
object ScheduleStatusCalculator {

    private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    sealed interface ScheduleStatus {
        data class LessonInProgress(
            val subject: String,
            val progress: Float,
            val minutesLeft: Int,
            val nextSubject: String?,
            val nextStartTime: String?,
            val timeUntilDayEnd: String
        ) : ScheduleStatus

        data class Break(
            val nextSubject: String,
            val minutesUntilStart: Int,
            val timeUntilDayEnd: String
        ) : ScheduleStatus

        data object NoLessonsToday : ScheduleStatus
        data object LessonsFinished : ScheduleStatus
    }

    fun calculate(
        lessons: List<Lesson>,
        isDayOff: Boolean,
        now: LocalTime
    ): ScheduleStatus {
        if (isDayOff) return ScheduleStatus.NoLessonsToday

        val parsed = lessons.mapNotNull { lesson ->
            val start = parseTime(lesson.startTime)
            val end = parseTime(lesson.endTime)
            if (start != null && end != null && end.isAfter(start)) {
                TimedLesson(lesson, start, end)
            } else {
                null
            }
        }.sortedBy { it.start }

        if (parsed.isEmpty()) return ScheduleStatus.NoLessonsToday

        val lastEnd = parsed.last().end
        if (!now.isBefore(lastEnd)) return ScheduleStatus.LessonsFinished

        val current = parsed.firstOrNull { !now.isBefore(it.start) && now.isBefore(it.end) }
        if (current != null) {
            val totalMillis = Duration.between(current.start, current.end).toMillis().coerceAtLeast(1L)
            val elapsedMillis = Duration.between(current.start, now).toMillis().coerceIn(0L, totalMillis)
            val progress = (elapsedMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
            val minutesLeft = ceilMinutes(Duration.between(now, current.end))
            val next = parsed.getOrNull(parsed.indexOf(current) + 1)

            return ScheduleStatus.LessonInProgress(
                subject = current.lesson.subject,
                progress = progress,
                minutesLeft = minutesLeft,
                nextSubject = next?.lesson?.subject,
                nextStartTime = next?.lesson?.startTime,
                timeUntilDayEnd = formatDuration(Duration.between(now, lastEnd))
            )
        }

        val next = parsed.firstOrNull { it.start.isAfter(now) }
            ?: return ScheduleStatus.LessonsFinished

        return ScheduleStatus.Break(
            nextSubject = next.lesson.subject,
            minutesUntilStart = ceilMinutes(Duration.between(now, next.start)),
            timeUntilDayEnd = formatDuration(Duration.between(now, lastEnd))
        )
    }

    private data class TimedLesson(
        val lesson: Lesson,
        val start: LocalTime,
        val end: LocalTime
    )

    private fun parseTime(value: String): LocalTime? =
        try {
            LocalTime.parse(value.trim(), TIME_FORMATTER)
        } catch (_: Exception) {
            null
        }

    private fun ceilMinutes(duration: Duration): Int {
        val seconds = duration.seconds
        return if (seconds <= 0L) 0 else ((seconds + 59L) / 60L).toInt()
    }

    private fun formatDuration(duration: Duration): String {
        val totalMinutes = ceilMinutes(duration)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "$hours ч $minutes мин"
            hours > 0 -> "$hours ч"
            else -> "$minutes мин"
        }
    }
}
