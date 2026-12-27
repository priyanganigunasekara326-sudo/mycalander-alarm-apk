package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.TaskDao
import com.example.data.TaskEntity

enum class ScheduleResult {
    EXACT_SCHEDULED,
    INEXACT_FALLBACK,
    CANCELLED,
    SKIPPED_PAST_OR_DISABLED
}

class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    fun scheduleTaskReminder(task: TaskEntity): ScheduleResult {
        if (task.id <= 0L || task.isCompleted || !task.reminderEnabled) {
            cancelTaskReminder(task.id)
            return ScheduleResult.SKIPPED_PAST_OR_DISABLED
        }
        val triggerMillis = task.effectiveNextTriggerMillis()
        if (triggerMillis == null || triggerMillis <= System.currentTimeMillis() - 1_000L) {
            cancelTaskReminder(task.id)
            return ScheduleResult.SKIPPED_PAST_OR_DISABLED
        }
        return scheduleAt(task.id, triggerMillis, isSnooze = task.isSnoozed())
    }

    fun scheduleSnooze(taskId: Long, snoozeMinutes: Int): Long {
        val triggerAtMillis = System.currentTimeMillis() + (snoozeMinutes * 60_000L)
        scheduleAt(taskId, triggerAtMillis, isSnooze = true)
        return triggerAtMillis
    }

    fun scheduleTestNotification(delaySeconds: Int = 3, soundId: String): ScheduleResult {
        val triggerAt = System.currentTimeMillis() + (delaySeconds * 1_000L)
        val intent = Intent(context, TaskAlarmReceiver::class.java).apply {
            action = ACTION_TEST_REMINDER
            putExtra(EXTRA_TEST_SOUND_ID, soundId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TEST_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return setAlarmInternal(triggerAt, pendingIntent)
    }

    fun scheduleAt(taskId: Long, triggerAtMillis: Long, isSnooze: Boolean): ScheduleResult {
        val pendingIntent = buildTaskPendingIntent(taskId, isSnooze)
        return setAlarmInternal(triggerAtMillis, pendingIntent)
    }

    private fun setAlarmInternal(triggerAtMillis: Long, pendingIntent: PendingIntent): ScheduleResult {
        val manager = alarmManager ?: return ScheduleResult.SKIPPED_PAST_OR_DISABLED
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 500L)
        return if (canScheduleExactAlarms()) {
            try {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTrigger,
                    pendingIntent
                )
                ScheduleResult.EXACT_SCHEDULED
            } catch (e: SecurityException) {
                Log.w(TAG, "Exact alarm denied at runtime, falling back to inexact alarm", e)
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    safeTrigger,
                    pendingIntent
                )
                ScheduleResult.INEXACT_FALLBACK
            }
        } else {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                safeTrigger,
                pendingIntent
            )
            ScheduleResult.INEXACT_FALLBACK
        }
    }

    fun cancelTaskReminder(taskId: Long) {
        if (taskId <= 0L) return
        val manager = alarmManager ?: return
        val regularPi = buildTaskPendingIntent(taskId, isSnooze = false)
        manager.cancel(regularPi)
        regularPi.cancel()
        // Dismiss any active notification for this task too
        NotificationHelper.cancelNotification(context, taskId)
    }

    suspend fun rescheduleAllPending(taskDao: TaskDao): Int {
        val activeTasks = taskDao.getTasksWithActiveReminders()
        var count = 0
        for (task in activeTasks) {
            val result = scheduleTaskReminder(task)
            if (result == ScheduleResult.EXACT_SCHEDULED || result == ScheduleResult.INEXACT_FALLBACK) {
                count++
            }
        }
        return count
    }

    private fun buildTaskPendingIntent(taskId: Long, isSnooze: Boolean): PendingIntent {
        val intent = Intent(context, TaskAlarmReceiver::class.java).apply {
            action = ACTION_TASK_ALARM
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
        }
        val requestCode = requestCodeForTask(taskId)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TAG = "DayTaskAlarmScheduler"
        const val ACTION_TASK_ALARM = "com.example.daytask.ACTION_TASK_ALARM"
        const val ACTION_TEST_REMINDER = "com.example.daytask.ACTION_TEST_REMINDER"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_TEST_SOUND_ID = "extra_test_sound_id"
        private const val TEST_REQUEST_CODE = 0x54455354

        fun requestCodeForTask(taskId: Long): Int =
            ((taskId xor (taskId ushr 32)).toInt() and 0x0FFFFFFF).coerceAtLeast(1)
    }
}
