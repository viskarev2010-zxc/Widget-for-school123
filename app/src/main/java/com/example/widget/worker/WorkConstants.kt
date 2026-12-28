package com.example.widget.worker

/**
 * Общие параметры фоновых задач WorkManager.
 */
internal object WorkConstants {
    const val UPDATE_PERIOD_MINUTES = 15L
    const val BACKOFF_SECONDS = 30L

    const val WIDGET_PERIODIC_NAME = "schedule_widget_periodic_update"
    const val WIDGET_ONE_TIME_NAME = "schedule_widget_one_time_update"
    const val MARKS_PERIODIC_NAME = "marks_sync_periodic"
    const val MARKS_ONE_TIME_NAME = "marks_sync_now"
}
