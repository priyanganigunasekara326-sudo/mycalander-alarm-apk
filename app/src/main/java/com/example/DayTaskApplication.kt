package com.example

import android.app.Application
import com.example.alarm.NotificationHelper
import com.example.di.AppContainer

class DayTaskApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createNotificationChannels(this)
    }
}
