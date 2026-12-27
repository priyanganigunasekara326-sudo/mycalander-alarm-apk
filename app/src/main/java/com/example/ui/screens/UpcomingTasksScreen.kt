package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.TaskEntity
import com.example.ui.DayTaskUiState
import com.example.ui.components.EmptyTasksView
import com.example.ui.components.TaskCard
import com.example.ui.theme.StatusOverdue
import java.time.LocalDate

enum class UpcomingFilter(val label: String) {
    ALL("All Active"),
    OVERDUE("Overdue"),
    TODAY("Today"),
    FUTURE("Future")
}

@Composable
fun UpcomingTasksScreen(
    uiState: DayTaskUiState,
    onAddTask: () -> Unit,
    onOpenTaskDetails: (Long) -> Unit,
    onToggleTaskCompleted: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(UpcomingFilter.ALL) }
    val today = remember { LocalDate.now() }
    val nowMillis = System.currentTimeMillis()

    val filtered = remember(uiState.activeTasks, searchQuery, activeFilter, today) {
        val q = searchQuery.trim().lowercase()
        uiState.activeTasks.filter { task ->
            val matchesQuery = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.description.lowercase().contains(q)
            val matchesFilter = when (activeFilter) {
                UpcomingFilter.ALL -> true
                UpcomingFilter.OVERDUE -> task.isOverdue(nowMillis)
                UpcomingFilter.TODAY -> task.localDate == today
                UpcomingFilter.FUTURE -> task.localDate.isAfter(today)
            }
            matchesQuery && matchesFilter
        }.sortedWith(
            compareBy<TaskEntity> { !it.isOverdue(nowMillis) }
                .thenBy { it.dueDateEpochDay }
                .thenBy { it.hour }
                .thenBy { it.minute }
        )
    }

    val overdueGroup = remember(filtered, nowMillis) { filtered.filter { it.isOverdue(nowMillis) } }
    val todayGroup = remember(filtered, today, nowMillis) {
        filtered.filter { !it.isOverdue(nowMillis) && it.localDate == today }
    }
    val tomorrowGroup = remember(filtered, today, nowMillis) {
        filtered.filter { !it.isOverdue(nowMillis) && it.localDate == today.plusDays(1) }
    }
    val laterGroup = remember(filtered, today, nowMillis) {
        filtered.filter { !it.isOverdue(nowMillis) && it.localDate.isAfter(today.plusDays(1)) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "title") {
                Column {
                    Text(
                        text = "Upcoming",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${uiState.activeTasks.size} active reminders scheduled",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Search Bar
            item(key = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search tasks or notes...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upcoming_search_input")
                )
            }

            // Filter Chips
            item(key = "filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UpcomingFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            UpcomingFilter.ALL -> uiState.activeTasks.size
                            UpcomingFilter.OVERDUE -> uiState.overdueTasks.size
                            UpcomingFilter.TODAY -> uiState.todayTasks.count { !it.isCompleted }
                            UpcomingFilter.FUTURE -> uiState.activeTasks.count { it.localDate.isAfter(today) }
                        }
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            modifier = Modifier.testTag("upcoming_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                    ) {
                        EmptyTasksView(
                            title = if (searchQuery.isNotBlank()) "No matching tasks" else "All caught up",
                            subtitle = if (searchQuery.isNotBlank()) {
                                "Try a different keyword or switch filters above."
                            } else {
                                "Create a new scheduled task to keep your day organized."
                            },
                            actionLabel = if (searchQuery.isBlank()) "Add Task" else null,
                            onAction = if (searchQuery.isBlank()) onAddTask else null
                        )
                    }
                }
            } else {
                if (overdueGroup.isNotEmpty()) {
                    item(key = "grp_overdue") {
                        GroupHeader("Overdue (${overdueGroup.size})", StatusOverdue)
                    }
                    items(items = overdueGroup, key = { "up_ov_${it.id}" }) { task ->
                        TaskCard(
                            task = task,
                            is24HourClock = uiState.preferences.is24HourClock,
                            onToggleComplete = { onToggleTaskCompleted(task) },
                            onClick = { onOpenTaskDetails(task.id) }
                        )
                    }
                }

                if (todayGroup.isNotEmpty()) {
                    item(key = "grp_today") { GroupHeader("Today") }
                    items(items = todayGroup, key = { "up_td_${it.id}" }) { task ->
                        TaskCard(
                            task = task,
                            is24HourClock = uiState.preferences.is24HourClock,
                            showDateBadge = false,
                            onToggleComplete = { onToggleTaskCompleted(task) },
                            onClick = { onOpenTaskDetails(task.id) }
                        )
                    }
                }

                if (tomorrowGroup.isNotEmpty()) {
                    item(key = "grp_tomorrow") { GroupHeader("Tomorrow") }
                    items(items = tomorrowGroup, key = { "up_tm_${it.id}" }) { task ->
                        TaskCard(
                            task = task,
                            is24HourClock = uiState.preferences.is24HourClock,
                            showDateBadge = false,
                            onToggleComplete = { onToggleTaskCompleted(task) },
                            onClick = { onOpenTaskDetails(task.id) }
                        )
                    }
                }

                if (laterGroup.isNotEmpty()) {
                    item(key = "grp_later") { GroupHeader("Later") }
                    items(items = laterGroup, key = { "up_lt_${it.id}" }) { task ->
                        TaskCard(
                            task = task,
                            is24HourClock = uiState.preferences.is24HourClock,
                            onToggleComplete = { onToggleTaskCompleted(task) },
                            onClick = { onOpenTaskDetails(task.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(
    title: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary
) {
    Spacer(modifier = Modifier.height(2.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = color
    )
}
