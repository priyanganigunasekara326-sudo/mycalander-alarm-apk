package com.example.di

import android.content.Context
import com.example.alarm.AlarmScheduler
import com.example.alarm.SoundPreviewPlayer
import com.example.data.DayTaskDatabase
import com.example.data.PreferencesRepository
import com.example.data.TaskRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: DayTaskDatabase by lazy { DayTaskDatabase.getInstance(appContext) }
    val alarmScheduler: AlarmScheduler by lazy { AlarmScheduler(appContext) }
    val taskRepository: TaskRepository by lazy { TaskRepository(database.taskDao(), alarmScheduler) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(appContext) }
    val soundPreviewPlayer: SoundPreviewPlayer by lazy { SoundPreviewPlayer(appContext) }
}
