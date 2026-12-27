package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.DayTaskDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(AlarmScheduler.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val action = intent.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = DayTaskDatabase.getInstance(appContext).taskDao()
                val task = dao.getTaskById(taskId)
                val scheduler = AlarmScheduler(appContext)

                NotificationHelper.cancelNotification(appContext, taskId)

                if (task == null) {
                    scheduler.cancelTaskReminder(taskId)
                    return@launch
                }

                when (action) {
                    ACTION_MARK_COMPLETED -> {
                        dao.updateTask(
                            task.copy(
                                isCompleted = true,
                                completedAtMillis = System.currentTimeMillis(),
                                snoozeUntilMillis = null,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                        scheduler.cancelTaskReminder(taskId)
                    }
                    ACTION_SNOOZE_5 -> snoozeTask(dao, scheduler, task, 5)
                    ACTION_SNOOZE_10 -> snoozeTask(dao, scheduler, task, 10)
                    ACTION_SNOOZE_15 -> snoozeTask(dao, scheduler, task, 15)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun snoozeTask(
        dao: com.example.data.TaskDao,
        scheduler: AlarmScheduler,
        task: com.example.data.TaskEntity,
        minutes: Int
    ) {
        if (task.isCompleted) return
        val snoozeUntil = scheduler.scheduleSnooze(task.id, minutes)
        dao.updateTask(
            task.copy(
                reminderEnabled = true,
                snoozeUntilMillis = snoozeUntil,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    companion object {
        const val ACTION_MARK_COMPLETED = "com.example.daytask.ACTION_MARK_COMPLETED"
        const val ACTION_SNOOZE_5 = "com.example.daytask.ACTION_SNOOZE_5"
        const val ACTION_SNOOZE_10 = "com.example.daytask.ACTION_SNOOZE_10"
        const val ACTION_SNOOZE_15 = "com.example.daytask.ACTION_SNOOZE_15"
    }
}
