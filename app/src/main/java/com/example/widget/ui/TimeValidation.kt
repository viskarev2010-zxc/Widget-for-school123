package com.example.widget.ui

import com.example.widget.util.TimeUtils
import java.time.LocalTime

private val TIME_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

fun isValidTime(value: String): Boolean = TIME_REGEX.matches(value.trim())

fun parseTimeOrNull(value: String): LocalTime? =
    if (isValidTime(value)) {
        TimeUtils.parseTimeOrNull(value)
    } else {
        null
    }

fun isValidTimeRange(startTime: String, endTime: String): Boolean {
    val start = parseTimeOrNull(startTime) ?: return false
    val end = parseTimeOrNull(endTime) ?: return false
    return end.isAfter(start)
}
