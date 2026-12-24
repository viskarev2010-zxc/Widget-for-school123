package com.example.widget.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Шаблон звонка (номера уроков и их время).
 * Используется как основа для Lesson: время копируется из шаблона при добавлении урока
 * и далее может меняться индивидуально для конкретного дня.
 */
@Entity(
    tableName = "bell_slots",
    indices = [Index(value = ["lessonNumber"], unique = true)]
)
data class BellSlot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lessonNumber: Int,
    val startTime: String,
    val endTime: String
)
