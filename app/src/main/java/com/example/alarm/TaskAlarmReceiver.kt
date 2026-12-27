package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.DayTaskDatabase
import com.example.data.PreferencesRepository
import com.example.data.RepeatType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

class TaskAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (action == AlarmScheduler.ACTION_TEST_REMINDER) {
                    val soundId = intent.getStringExtra(AlarmScheduler.EXTRA_TEST_SOUND_ID) ?: "chime"
                    NotificationHelper.showTestNotification(appContext, soundId)
                    return@launch
                }

                val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, -1L)
                if (taskId <= 0L) return@launch

                val db = DayTaskDatabase.getInstance(appContext)
                val dao = db.taskDao()
                val task = dao.getTaskById(taskId) ?: return@launch

                // Strictly guard against completed or reminder-disabled tasks
                if (task.isCompleted || !task.reminderEnabled) return@launch

                val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)
                val prefs = PreferencesRepository(appContext).userPreferences.first()

                if (isSnooze && task.snoozeUntilMillis != null) {
                    dao.updateTask(
                        task.copy(
                            snoozeUntilMillis = null,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                }

                NotificationHelper.showTaskReminderNotification(
                    context = appContext,
                    task = task,
                    is24HourClock = prefs.is24HourClock
                )

                // For repeating tasks, immediately schedule the next occurrence so it never gets lost
                if (task.repeatType != RepeatType.NONE) {
                    val zoneId = ZoneId.systemDefault()
                    val nowDt = Instant.ofEpochMilli(System.currentTimeMillis() + 5_000L)
                        .atZone(zoneId)
                        .toLocalDateTime()
                    val nextDt = task.nextOccurrenceAfter(nowDt)
                    if (nextDt != null) {
                        val nextMillis = nextDt.atZone(zoneId).toInstant().toEpochMilli()
                        AlarmScheduler(appContext).scheduleAt(task.id, nextMillis, isSnooze = false)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
