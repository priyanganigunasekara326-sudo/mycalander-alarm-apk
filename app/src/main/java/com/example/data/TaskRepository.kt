package com.example.data

import com.example.alarm.AlarmScheduler
import com.example.alarm.ScheduleResult
import kotlinx.coroutines.flow.Flow

class TaskRepository(
    private val taskDao: TaskDao,
    private val alarmScheduler: AlarmScheduler
) {
    val allTasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()
    val activeTasks: Flow<List<TaskEntity>> = taskDao.observeActiveTasks()
    val completedTasks: Flow<List<TaskEntity>> = taskDao.observeCompletedTasks()

    fun observeTaskById(taskId: Long): Flow<TaskEntity?> = taskDao.observeTaskById(taskId)

    fun observeTasksForDate(epochDay: Long): Flow<List<TaskEntity>> =
        taskDao.observeTasksForDate(epochDay)

    suspend fun getTaskById(taskId: Long): TaskEntity? = taskDao.getTaskById(taskId)

    suspend fun addTask(task: TaskEntity): Pair<Long, ScheduleResult> {
        val now = System.currentTimeMillis()
        val id = taskDao.insertTask(
            task.copy(
                id = 0L,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        val saved = task.copy(id = id, createdAtMillis = now, updatedAtMillis = now)
        val result = alarmScheduler.scheduleTaskReminder(saved)
        return id to result
    }

    suspend fun updateTask(task: TaskEntity): ScheduleResult {
        val updated = task.copy(updatedAtMillis = System.currentTimeMillis())
        taskDao.updateTask(updated)
        return alarmScheduler.scheduleTaskReminder(updated)
    }

    suspend fun markCompleted(task: TaskEntity, completed: Boolean): ScheduleResult {
        val now = System.currentTimeMillis()
        val updated = task.copy(
            isCompleted = completed,
            completedAtMillis = if (completed) now else null,
            snoozeUntilMillis = null,
            updatedAtMillis = now
        )
        taskDao.updateTask(updated)
        return if (completed) {
            alarmScheduler.cancelTaskReminder(task.id)
            ScheduleResult.CANCELLED
        } else {
            alarmScheduler.scheduleTaskReminder(updated)
        }
    }

    suspend fun snoozeTask(task: TaskEntity, minutes: Int): Long {
        if (task.isCompleted) return 0L
        val snoozeUntil = alarmScheduler.scheduleSnooze(task.id, minutes)
        taskDao.updateTask(
            task.copy(
                reminderEnabled = true,
                snoozeUntilMillis = snoozeUntil,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        return snoozeUntil
    }

    suspend fun deleteTask(task: TaskEntity) {
        alarmScheduler.cancelTaskReminder(task.id)
        taskDao.deleteTask(task)
    }

    suspend fun deleteTaskById(taskId: Long) {
        alarmScheduler.cancelTaskReminder(taskId)
        taskDao.deleteTaskById(taskId)
    }

    suspend fun deleteAllCompleted() {
        val completed = taskDao.getCompletedTasksOnce()
        completed.forEach { alarmScheduler.cancelTaskReminder(it.id) }
        taskDao.deleteAllCompleted()
    }

    suspend fun rescheduleAllPending(): Int = alarmScheduler.rescheduleAllPending(taskDao)
}
