package com.example.widget.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class WidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Перепланируем следующий будильник сразу, не дожидаясь WorkManager:
        // цепочка минутных обновлений не прерывается, даже если воркер
        // отложен системой или упал. Сеть для расписания не требуется.
        WidgetUpdateScheduler.scheduleNext(context)
        WidgetUpdateScheduler.enqueueUpdate(context)
    }
}
