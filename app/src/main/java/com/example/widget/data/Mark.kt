package com.example.widget.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Оценка из дневника edu.gounn.ru.
 * date — epochDay (год вычисляется при парсинге относительно текущего месяца).
 * comment — текст исправления, например "испр. с 2".
 */
@Entity(
    tableName = "marks",
    indices = [
        Index(value = ["subject", "value", "date", "comment"], unique = true),
        Index(value = ["date"])
    ]
)
data class Mark(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val value: String,
    val date: Long,
    val comment: String? = null
)
