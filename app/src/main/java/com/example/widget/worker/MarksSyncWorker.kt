package com.example.widget.worker

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.widget.glance.ScheduleWidget
import com.example.widget.sync.MarksRepository
import com.example.widget.sync.SessionExpiredException

class MarksSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val result = MarksRepository.syncMarks(applicationContext)
        if (result.isSuccess) {
            runCatching { ScheduleWidget().updateAll(applicationContext) }
            runCatching { NextLessonNotification.update(applicationContext) }
        }
        val error = result.exceptionOrNull()
        return when {
            error == null -> Result.success()
            error is SessionExpiredException -> Result.success()
            else -> Result.retry()
        }
    }
}
