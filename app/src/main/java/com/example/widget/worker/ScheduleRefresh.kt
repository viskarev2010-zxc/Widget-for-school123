package com.example.widget.worker

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.example.widget.glance.ScheduleWidget
import kotlinx.coroutines.CancellationException

/**
 * Общее обновление виджета и уведомления о следующем уроке.
 * Ошибки обновления логируются и не прерывают вызывающий код;
 * отмена корутины пробрасывается дальше.
 */
object ScheduleRefresh {
    private const val TAG = "ScheduleRefresh"

    suspend fun refreshWidgetAndNotification(context: Context) {
        val appContext = context.applicationContext
        refreshWidget(appContext)
        refreshNotification(appContext)
    }

    suspend fun refreshWidget(context: Context) {
        try {
            ScheduleWidget().updateAll(context.applicationContext)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "Не удалось обновить виджет", e)
        }
    }

    suspend fun refreshNotification(context: Context) {
        try {
            NextLessonNotification.update(context.applicationContext)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.w(TAG, "Не удалось обновить уведомление", e)
        }
    }
}
