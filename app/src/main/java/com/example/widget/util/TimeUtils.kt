package com.example.widget.util

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

/**
 * Единый парсер/форматтер времени уроков "HH:mm".
 */
object TimeUtils {
    val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun parseTimeOrNull(value: String): LocalTime? =
        try {
            LocalTime.parse(value.trim(), TIME_FORMATTER)
        } catch (_: DateTimeParseException) {
            null
        }

    fun formatTime(time: LocalTime): String = time.format(TIME_FORMATTER)

    fun formatTimeOrOriginal(value: String): String =
        parseTimeOrNull(value)?.format(TIME_FORMATTER) ?: value.trim()
}
