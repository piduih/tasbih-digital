package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val language = intent.getStringExtra(EXTRA_LANGUAGE) ?: "ms"
        ReminderHelper.showReminderNotification(context, language)
    }

    companion object {
        const val EXTRA_LANGUAGE = "extra_language"
    }
}
