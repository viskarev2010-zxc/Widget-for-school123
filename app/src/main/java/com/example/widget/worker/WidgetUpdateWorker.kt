package com.example.widget.worker

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.widget.glance.ScheduleWidget

/**
 * Обновляет виджет расписания. Не имеет сетевых ограничений:
 * расписание хранится локально в Room и должно обновляться офлайн.
 */
class WidgetUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        var success = false
        try {
            ScheduleWidget().updateAll(applicationContext)
            success = true
        } catch (_: Throwable) {
            success = false
        } finally {
            // Уведомление на экране блокировки и следующий минутный будильник
            // ставим в любом случае, чтобы цепочка обновлений не обрывалась
            // при ошибке/офлайне.
            runCatching { NextLessonNotification.update(applicationContext) }
            WidgetUpdateScheduler.scheduleNext(applicationContext)
        }
        return if (success) Result.success() else Result.retry()
    }
}
