package com.example.widget.data

/**
 * Стандартный школьный шаблон звонков на 7 уроков.
 */
val DEFAULT_BELL_SLOTS: List<BellSlot> = listOf(
    BellSlot(lessonNumber = 1, startTime = "08:30", endTime = "09:15"),
    BellSlot(lessonNumber = 2, startTime = "09:25", endTime = "10:10"),
    BellSlot(lessonNumber = 3, startTime = "10:20", endTime = "11:05"),
    BellSlot(lessonNumber = 4, startTime = "11:15", endTime = "12:00"),
    BellSlot(lessonNumber = 5, startTime = "12:20", endTime = "13:05"),
    BellSlot(lessonNumber = 6, startTime = "13:15", endTime = "14:00"),
    BellSlot(lessonNumber = 7, startTime = "14:10", endTime = "14:55")
)
