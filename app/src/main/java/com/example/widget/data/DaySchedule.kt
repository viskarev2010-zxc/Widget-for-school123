package com.example.widget.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Описание дня расписания.
 * dayOfWeek — 1 (понедельник) .. 7 (воскресенье), как в java.time.DayOfWeek.
 * isDayOff = true — режим «Уроков нет».
 */
@Entity(
    tableName = "day_schedules",
    indices = [Index(value = ["dayOfWeek"], unique = true)]
)
data class DaySchedule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int,
    val isDayOff: Boolean = false
)
