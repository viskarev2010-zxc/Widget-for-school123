package com.example.widget.sync

import android.content.Context
import android.content.SharedPreferences
import com.example.widget.data.PrefsKeys

/**
 * Состояние последней синхронизации оценок (SharedPreferences).
 */
internal object DiarySyncState {

    fun lastSyncTime(context: Context): Long =
        prefs(context).getLong(PrefsKeys.KEY_LAST_SYNC, 0L)

    fun lastError(context: Context): String? =
        prefs(context).getString(PrefsKeys.KEY_LAST_ERROR, null)

    fun markSuccess(context: Context) {
        prefs(context).edit()
            .putLong(PrefsKeys.KEY_LAST_SYNC, System.currentTimeMillis())
            .remove(PrefsKeys.KEY_LAST_ERROR)
            .apply()
    }

    fun markError(context: Context, message: String?) {
        prefs(context).edit().putString(PrefsKeys.KEY_LAST_ERROR, message).apply()
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PrefsKeys.DIARY_PREFS, Context.MODE_PRIVATE)
}
