package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmScheduler
import com.example.alarm.ScheduleResult
import com.example.data.DarkModeOption
import com.example.data.PreferencesRepository
import com.example.data.ReminderSound
import com.example.data.TaskEntity
import com.example.data.TaskRepository
import com.example.data.UserPreferences
import com.example.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TaskDashboardStats(
    val todayPendingCount: Int = 0,
    val overdueCount: Int = 0,
    val upcomingCount: Int = 0,
    val completedCount: Int = 0
)

data class DayTaskUiState(
    val allTasks: List<TaskEntity> = emptyList(),
    val activeTasks: List<TaskEntity> = emptyList(),
    val completedTasks: List<TaskEntity> = emptyList(),
    val todayTasks: List<TaskEntity> = emptyList(),
    val overdueTasks: List<TaskEntity> = emptyList(),
    val upcomingTasks: List<TaskEntity> = emptyList(),
    val stats: TaskDashboardStats = TaskDashboardStats(),
    val preferences: UserPreferences = UserPreferences(),
    val isLoaded: Boolean = false
)

class DayTaskViewModel(
    private val taskRepository: TaskRepository,
    private val preferencesRepository: PreferencesRepository,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    private val _playingSoundId = MutableStateFlow<String?>(null)
    val playingSoundId: StateFlow<String?> = _playingSoundId.asStateFlow()

    val uiState: StateFlow<DayTaskUiState> = combine(
        taskRepository.allTasks,
        preferencesRepository.userPreferences
    ) { all, prefs ->
        val today = LocalDate.now()
        val nowMillis = System.currentTimeMillis()
        val active = all.filter { !it.isCompleted }
        val completed = all.filter { it.isCompleted }
            .sortedByDescending { it.completedAtMillis ?: it.updatedAtMillis }
        val overdue = active.filter { it.isOverdue(nowMillis) }
            .sortedBy { it.scheduledTriggerMillis() }
        val todayList = all.filter { it.localDate == today }
            .sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.hour }.thenBy { it.minute })
        val upcoming = active.filter { !it.isOverdue(nowMillis) }
            .sortedBy { it.effectiveNextTriggerMillis(nowMillis) ?: it.scheduledTriggerMillis() }

        DayTaskUiState(
            allTasks = all,
            activeTasks = active,
            completedTasks = completed,
            todayTasks = todayList,
            overdueTasks = overdue,
            upcomingTasks = upcoming,
            stats = TaskDashboardStats(
                todayPendingCount = todayList.count { !it.isCompleted },
                overdueCount = overdue.size,
                upcomingCount = upcoming.size,
                completedCount = completed.size
            ),
            preferences = prefs,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DayTaskUiState()
    )

    fun observeTaskById(taskId: Long) = taskRepository.observeTaskById(taskId)

    fun saveNewTask(
        task: TaskEntity,
        onSaved: (Long, ScheduleResult) -> Unit
    ) {
        viewModelScope.launch {
            val (id, result) = taskRepository.addTask(task)
            onSaved(id, result)
        }
    }

    fun updateTask(
        task: TaskEntity,
        onUpdated: (ScheduleResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = taskRepository.updateTask(task)
            onUpdated(result)
        }
    }

    fun toggleTaskCompleted(
        task: TaskEntity,
        onResult: (Boolean, ScheduleResult) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val target = !task.isCompleted
            val result = taskRepository.markCompleted(task, target)
            onResult(target, result)
        }
    }

    fun snoozeTask(
        task: TaskEntity,
        minutes: Int,
        onSnoozed: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val triggerAt = taskRepository.snoozeTask(task, minutes)
            onSnoozed(triggerAt)
        }
    }

    fun deleteTask(
        task: TaskEntity,
        onDeleted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            taskRepository.deleteTask(task)
            onDeleted()
        }
    }

    fun deleteAllCompleted(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            taskRepository.deleteAllCompleted()
            onDone()
        }
    }

    fun rescheduleAllAlarms(onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val count = taskRepository.rescheduleAllPending()
            onDone(count)
        }
    }

    fun scheduleTestReminder(delaySeconds: Int = 3, soundId: String): ScheduleResult =
        alarmScheduler.scheduleTestNotification(delaySeconds, soundId)

    fun set24HourClock(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.set24HourClock(enabled) }
    }

    fun setDefaultSound(sound: ReminderSound) {
        viewModelScope.launch { preferencesRepository.setDefaultSoundId(sound.id) }
    }

    fun setDefaultReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDefaultReminderEnabled(enabled) }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultSnoozeMinutes(minutes) }
    }

    fun setDarkMode(option: DarkModeOption) {
        viewModelScope.launch { preferencesRepository.setDarkMode(option) }
    }

    fun markPermissionsGuideSeen() {
        viewModelScope.launch { preferencesRepository.setPermissionsGuideSeen(true) }
    }

    fun setPlayingSoundId(id: String?) {
        _playingSoundId.value = id
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DayTaskViewModel(
                        taskRepository = container.taskRepository,
                        preferencesRepository = container.preferencesRepository,
                        alarmScheduler = container.alarmScheduler
                    ) as T
                }
            }
    }
}
