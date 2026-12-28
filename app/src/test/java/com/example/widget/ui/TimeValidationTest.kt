package com.example.widget.ui

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeValidationTest {

    @Test
    fun `valid and invalid time formats`() {
        assertTrue(isValidTime("08:30"))
        assertTrue(isValidTime(" 23:59 "))
        assertTrue(isValidTime("00:00"))
        assertFalse(isValidTime("8:30"))
        assertFalse(isValidTime("24:00"))
        assertFalse(isValidTime("12:60"))
        assertFalse(isValidTime("12-30"))
        assertFalse(isValidTime(""))
        assertFalse(isValidTime("abc"))
    }

    @Test
    fun `parseTimeOrNull trims and validates`() {
        assertEquals(LocalTime.of(8, 30), parseTimeOrNull(" 08:30 "))
        assertNull(parseTimeOrNull("8:30"))
        assertNull(parseTimeOrNull("24:00"))
        assertNull(parseTimeOrNull(""))
    }

    @Test
    fun `time range requires valid times and end after start`() {
        assertTrue(isValidTimeRange("08:30", "09:15"))
        assertFalse(isValidTimeRange("09:15", "09:15"))
        assertFalse(isValidTimeRange("10:00", "09:00"))
        assertFalse(isValidTimeRange("8:30", "09:15"))
        assertFalse(isValidTimeRange("08:30", "9:15"))
        assertFalse(isValidTimeRange("", "09:15"))
    }
}
