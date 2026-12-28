package com.example.widget.worker

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.widget.glance.ScheduleWidget
import com.example.widget.sync.MarksRepository
import com.example.widget.sync.SessionExpiredException
import kotlinx.coroutines.CancellationException

class MarksSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val result = MarksRepository.syncMarks(applicationContext)
        if (result.isSuccess) {
            try {
                ScheduleWidget().updateAll(applicationContext)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Ошибка обновления виджета не должна ломать синхронизацию оценок.
            }
            try {
                NextLessonNotification.update(applicationContext)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Ошибка уведомления не должна ломать синхронизацию оценок.
            }
        }
        val error = result.exceptionOrNull()
        return when {
            error == null -> Result.success()
            error is SessionExpiredException -> Result.success()
            else -> Result.retry()
        }
    }
}
