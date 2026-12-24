package com.example.widget.ui

import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val TIME_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")

fun isValidTime(value: String): Boolean = TIME_REGEX.matches(value.trim())

fun parseTimeOrNull(value: String): LocalTime? =
    if (isValidTime(value)) {
        runCatching { LocalTime.parse(value.trim(), TIME_FORMATTER) }.getOrNull()
    } else {
        null
    }

fun isValidTimeRange(startTime: String, endTime: String): Boolean {
    val start = parseTimeOrNull(startTime) ?: return false
    val end = parseTimeOrNull(endTime) ?: return false
    return end.isAfter(start)
}
