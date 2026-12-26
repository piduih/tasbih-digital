package com.example

import android.app.Application
import com.example.data.local.TasbihDatabase
import com.example.data.repository.TasbihRepository
import com.example.reminder.ReminderHelper

class TasbihApp : Application() {
    val database: TasbihDatabase by lazy { TasbihDatabase.getInstance(this) }
    val repository: TasbihRepository by lazy { TasbihRepository(database.tasbihDao()) }

    override fun onCreate() {
        super.onCreate()
        ReminderHelper.createNotificationChannel(this)
    }
}
