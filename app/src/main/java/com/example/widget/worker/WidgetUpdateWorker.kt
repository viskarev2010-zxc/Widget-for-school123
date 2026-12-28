package com.example.widget.worker

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.widget.glance.ScheduleWidget
import kotlinx.coroutines.CancellationException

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
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "Не удалось обновить виджет", e)
            success = false
        } finally {
            // Уведомление на экране блокировки и следующий минутный будильник
            // ставим в любом случае, чтобы цепочка обновлений не обрывалась
            // при ошибке/офлайне.
            var cancellation: CancellationException? = null
            try {
                ScheduleRefresh.refreshNotification(applicationContext)
            } catch (e: CancellationException) {
                cancellation = e
            }
            WidgetUpdateScheduler.scheduleNext(applicationContext)
            cancellation?.let { throw it }
        }
        return if (success) Result.success() else Result.retry()
    }

    private companion object {
        const val TAG = "WidgetUpdateWorker"
    }
}
