package com.example.widget.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Планирует обновления виджета:
 * - точный AlarmManager-таймер на начало следующей минуты;
 * - страховочный периодический WorkManager-запрос раз в 15 минут;
 * - разовую задачу WorkManager по сигналу будильника/загрузки.
 */
object WidgetUpdateScheduler {

    const val ACTION_UPDATE_WIDGET = "com.example.widget.action.UPDATE_WIDGET"

    private const val TAG = "WidgetUpdateScheduler"
    private const val ALARM_REQUEST_CODE = 1001
    private const val PERIODIC_WORK_NAME = WorkConstants.WIDGET_PERIODIC_NAME
    private const val ONE_TIME_WORK_NAME = WorkConstants.WIDGET_ONE_TIME_NAME

    fun scheduleNext(context: Context) {
        val appContext = context.applicationContext
        scheduleAlarm(appContext)
        schedulePeriodicWork(appContext)
    }

    fun enqueueUpdate(context: Context) {
        val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            ONE_TIME_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java)
        alarmManager?.cancel(buildPendingIntent(appContext))

        WorkManager.getInstance(appContext).apply {
            cancelUniqueWork(ONE_TIME_WORK_NAME)
            cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }

    private fun scheduleAlarm(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(context)

        val triggerAtMillis = LocalDateTime.now()
            .withSecond(0)
            .withNano(0)
            .plusMinutes(1)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        try {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    alarmManager.canScheduleExactAlarms() ->
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )

                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ->
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )

                else ->
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Точный будильник недоступен, используется неточный", e)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    private fun schedulePeriodicWork(context: Context) {
        val request = PeriodicWorkRequestBuilder<WidgetUpdateWorker>(
            WorkConstants.UPDATE_PERIOD_MINUTES,
            TimeUnit.MINUTES
        )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WidgetUpdateReceiver::class.java)
            .setAction(ACTION_UPDATE_WIDGET)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
