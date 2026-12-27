package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.TaskEntity
import com.example.ui.DayTaskUiState
import com.example.ui.components.EmptyTasksView
import com.example.ui.components.TaskCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusSuccess
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalendarScreen(
    uiState: DayTaskUiState,
    onAddTaskForDate: (Long) -> Unit,
    onOpenTaskDetails: (Long) -> Unit,
    onToggleTaskCompleted: (TaskEntity) -> Unit,
    onOpenUpcoming: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }

    val tasksByDate = remember(uiState.allTasks) {
        uiState.allTasks.groupBy { it.localDate }
    }

    val selectedTasks = remember(tasksByDate, selectedDate) {
        tasksByDate[selectedDate].orEmpty()
            .sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.hour }.thenBy { it.minute })
    }

    val monthCells = remember(visibleMonth) { buildMonthGrid(visibleMonth) }
    val weekdayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val nowMillis = System.currentTimeMillis()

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "cal_title") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Calendar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = {
                            visibleMonth = YearMonth.from(today)
                            selectedDate = today
                        },
                        modifier = Modifier.testTag("calendar_today_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Today")
                    }
                }
            }

            // Monthly Grid Card
            item(key = "cal_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Month Navigation Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { visibleMonth = visibleMonth.minusMonths(1) },
                                modifier = Modifier.testTag("calendar_prev_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous month"
                                )
                            }
                            Text(
                                text = visibleMonth.format(
                                    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { visibleMonth = visibleMonth.plusMonths(1) },
                                modifier = Modifier.testTag("calendar_next_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next month"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Weekday Header
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekdayLabels.forEach { day ->
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Weeks
                        monthCells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                week.forEach { date ->
                                    if (date == null) {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val isToday = date == today
                                        val isSelected = date == selectedDate
                                        val dayTasks = tasksByDate[date].orEmpty()
                                        val hasOverdue = dayTasks.any { !it.isCompleted && it.isOverdue(nowMillis) }
                                        val hasPending = dayTasks.any { !it.isCompleted && !it.isOverdue(nowMillis) }
                                        val hasDone = dayTasks.any { it.isCompleted }

                                        CalendarDayCell(
                                            dayNumber = date.dayOfMonth,
                                            isToday = isToday,
                                            isSelected = isSelected,
                                            hasOverdue = hasOverdue,
                                            hasPending = hasPending,
                                            hasDone = hasDone,
                                            onClick = { selectedDate = date },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Legend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(color = MaterialTheme.colorScheme.primary, label = "Scheduled")
                            Spacer(modifier = Modifier.width(14.dp))
                            LegendDot(color = StatusOverdue, label = "Overdue")
                            Spacer(modifier = Modifier.width(14.dp))
                            LegendDot(color = StatusSuccess, label = "Completed")
                        }
                    }
                }
            }

            // Selected Date Header + Add Button
            item(key = "selected_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedDate == today) {
                                "Today • ${selectedDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))}"
                            } else {
                                selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.getDefault()))
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = when (selectedTasks.size) {
                                0 -> "No tasks scheduled"
                                1 -> "1 task scheduled"
                                else -> "${selectedTasks.size} tasks scheduled"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAddTaskForDate(selectedDate.toEpochDay()) }
                            .testTag("calendar_add_for_date_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add task for selected date",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (selectedTasks.isEmpty()) {
                item(key = "selected_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                    ) {
                        EmptyTasksView(
                            title = "Nothing on this date",
                            subtitle = "Schedule an appointment or reminder directly on ${
                                selectedDate.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))
                            }.",
                            actionLabel = "Add Task Here",
                            onAction = { onAddTaskForDate(selectedDate.toEpochDay()) },
                            showIllustration = false
                        )
                    }
                }
            } else {
                items(items = selectedTasks, key = { "cal_task_${it.id}" }) { task ->
                    TaskCard(
                        task = task,
                        is24HourClock = uiState.preferences.is24HourClock,
                        showDateBadge = false,
                        onToggleComplete = { onToggleTaskCompleted(task) },
                        onClick = { onOpenTaskDetails(task.id) }
                    )
                }
            }

            // Upcoming Appointments Shortcut
            item(key = "upcoming_shortcut") {
                SectionHeaderRow(
                    title = "All Upcoming Appointments",
                    actionLabel = "Open List",
                    onAction = onOpenUpcoming
                )
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isToday: Boolean,
    isSelected: Boolean,
    hasOverdue: Boolean,
    hasPending: Boolean,
    hasDone: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = if (isToday && !isSelected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else null

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(12.dp),
            color = bgColor,
            border = border
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = dayNumber.toString(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = textColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.height(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasOverdue) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(if (isSelected) Color.White else StatusOverdue, CircleShape)
                        )
                    }
                    if (hasPending) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(if (isSelected) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    }
                    if (hasDone) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(if (isSelected) Color.White.copy(alpha = 0.7f) else StatusSuccess, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(7.dp).background(color, CircleShape))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun buildMonthGrid(month: YearMonth): List<LocalDate?> {
    val firstDay = month.atDay(1)
    // Sunday-first offset: Sun=0, Mon=1 .. Sat=6
    val leadingBlanks = if (firstDay.dayOfWeek == DayOfWeek.SUNDAY) 0 else firstDay.dayOfWeek.value
    val cells = MutableList<LocalDate?>(leadingBlanks) { null }
    for (day in 1..month.lengthOfMonth()) {
        cells.add(month.atDay(day))
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells
}
