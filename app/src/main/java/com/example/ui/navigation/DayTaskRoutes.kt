package com.example.ui.navigation

object DayTaskRoutes {
    const val SPLASH = "splash"
    const val DASHBOARD = "dashboard"
    const val CALENDAR = "calendar"
    const val UPCOMING = "upcoming"
    const val COMPLETED = "completed"
    const val SETTINGS = "settings"
    const val PERMISSIONS = "permissions"
    const val ADD_TASK = "add_task?epochDay={epochDay}"
    const val EDIT_TASK = "edit_task/{taskId}"
    const val TASK_DETAILS = "task_details/{taskId}"

    fun addTask(epochDay: Long? = null): String =
        if (epochDay != null) "add_task?epochDay=$epochDay" else "add_task?epochDay=-1"

    fun editTask(taskId: Long): String = "edit_task/$taskId"

    fun taskDetails(taskId: Long): String = "task_details/$taskId"
}
