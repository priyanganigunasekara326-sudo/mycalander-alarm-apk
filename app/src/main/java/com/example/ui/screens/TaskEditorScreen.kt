package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.SoundPreviewPlayer
import com.example.data.CustomDays
import com.example.data.ReminderSound
import com.example.data.RepeatType
import com.example.data.TaskEntity
import com.example.data.TaskPriority
import com.example.data.UserPreferences
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusWarning
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorScreen(
    existingTask: TaskEntity?,
    initialEpochDay: Long?,
    preferences: UserPreferences,
    soundPreviewPlayer: SoundPreviewPlayer,
    onSave: (TaskEntity) -> Unit,
    onDelete: ((TaskEntity) -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEdit = existingTask != null
    val defaultTime = remember {
        val nextHour = LocalTime.now().plusHours(1)
        LocalTime.of(nextHour.hour, 0)
    }

    var title by remember(existingTask?.id) { mutableStateOf(existingTask?.title.orEmpty()) }
    var description by remember(existingTask?.id) { mutableStateOf(existingTask?.description.orEmpty()) }
    var selectedDate by remember(existingTask?.id, initialEpochDay) {
        mutableStateOf(
            when {
                existingTask != null -> existingTask.localDate
                initialEpochDay != null && initialEpochDay > 0L -> LocalDate.ofEpochDay(initialEpochDay)
                else -> LocalDate.now()
            }
        )
    }
    var selectedHour by remember(existingTask?.id) {
        mutableIntStateOf(existingTask?.hour ?: defaultTime.hour)
    }
    var selectedMinute by remember(existingTask?.id) {
        mutableIntStateOf(existingTask?.minute ?: defaultTime.minute)
    }
    var reminderEnabled by remember(existingTask?.id) {
        mutableStateOf(existingTask?.reminderEnabled ?: preferences.defaultReminderEnabled)
    }
    var selectedSound by remember(existingTask?.id) {
        mutableStateOf(
            ReminderSound.fromId(existingTask?.soundId ?: preferences.defaultSoundId)
        )
    }
    var repeatType by remember(existingTask?.id) {
        mutableStateOf(existingTask?.repeatType ?: RepeatType.NONE)
    }
    var customDaysMask by remember(existingTask?.id) {
        mutableIntStateOf(
            if (existingTask != null && existingTask.customDaysMask != 0) {
                existingTask.customDaysMask
            } else {
                CustomDays.bitForDayOfWeek(selectedDate.dayOfWeek.value)
            }
        )
    }
    var priority by remember(existingTask?.id) {
        mutableStateOf(existingTask?.priority ?: TaskPriority.NORMAL)
    }

    var showTitleError by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var playingSoundId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { soundPreviewPlayer.stop() }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEdit) "Edit Task" else "New Task",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                actions = {
                    if (isEdit && onDelete != null && existingTask != null) {
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("editor_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Delete task",
                                tint = StatusOverdue
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Title & Description Card
                item(key = "details_card") {
                    EditorCard(title = "Task Details") {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                if (showTitleError && it.isNotBlank()) showTitleError = false
                            },
                            label = { Text("Task title *") },
                            placeholder = { Text("e.g., Doctor Appointment") },
                            isError = showTitleError,
                            supportingText = if (showTitleError) {
                                { Text("Please enter a task title") }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_title_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description (optional)") },
                            placeholder = { Text("Notes, address, or checklist details...") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_description_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Priority",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TaskPriority.entries.forEach { level ->
                                FilterChip(
                                    selected = priority == level,
                                    onClick = { priority = level },
                                    label = {
                                        Text(
                                            level.label,
                                            color = if (priority == level && level == TaskPriority.HIGH) {
                                                StatusWarning
                                            } else Color.Unspecified
                                        )
                                    },
                                    modifier = Modifier.testTag("priority_${level.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Date & Time Card
                item(key = "schedule_card") {
                    EditorCard(title = "Date & Time") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PickerTile(
                                icon = Icons.Outlined.CalendarMonth,
                                label = "Date",
                                value = selectedDate.format(
                                    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
                                ),
                                onClick = { showDatePicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("date_picker_button")
                            )
                            val formattedTime = LocalTime.of(selectedHour, selectedMinute).format(
                                DateTimeFormatter.ofPattern(
                                    if (preferences.is24HourClock) "HH:mm" else "h:mm a",
                                    Locale.getDefault()
                                )
                            )
                            PickerTile(
                                icon = Icons.Outlined.Schedule,
                                label = "Time",
                                value = formattedTime,
                                isMono = true,
                                onClick = { showTimePicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("time_picker_button")
                            )
                        }
                    }
                }

                // Reminder Settings & Sound Selection
                item(key = "reminder_card") {
                    EditorCard(title = "Reminder Alarm") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Enable Notification",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Plays audible alert even when app is closed",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { reminderEnabled = it },
                                modifier = Modifier.testTag("reminder_enabled_switch")
                            )
                        }

                        if (reminderEnabled) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Reminder Sound",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReminderSound.entries.forEach { sound ->
                                    val isSelected = selectedSound == sound
                                    val isPlaying = playingSoundId == sound.id
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedSound = sound }
                                            .testTag("sound_option_${sound.id}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sound.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = sound.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (isPlaying) {
                                                        soundPreviewPlayer.stop()
                                                        playingSoundId = null
                                                    } else {
                                                        playingSoundId = sound.id
                                                        soundPreviewPlayer.playPreview(sound) {
                                                            if (playingSoundId == sound.id) {
                                                                playingSoundId = null
                                                            }
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.testTag("preview_sound_${sound.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                    contentDescription = if (isPlaying) "Stop preview" else "Preview ${sound.displayName}",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Repeat Schedule Card
                item(key = "repeat_card") {
                    EditorCard(title = "Repeat") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (repeatType) {
                                    RepeatType.CUSTOM -> CustomDays.formatSummary(customDaysMask)
                                    else -> repeatType.label
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            RepeatType.entries.forEach { option ->
                                FilterChip(
                                    selected = repeatType == option,
                                    onClick = { repeatType = option },
                                    label = { Text(option.shortLabel) },
                                    modifier = Modifier.testTag("repeat_${option.name.lowercase()}")
                                )
                            }
                        }

                        if (repeatType == RepeatType.CUSTOM) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Select days",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CustomDays.orderedDays.forEach { (bit, label) ->
                                    val selected = CustomDays.isDaySelected(customDaysMask, bit)
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                            .clickable {
                                                customDaysMask = CustomDays.toggleDay(customDaysMask, bit)
                                            }
                                            .testTag("custom_day_${label.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label.take(2),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Save Button
                item(key = "save_cta") {
                    Button(
                        onClick = {
                            val trimmedTitle = title.trim()
                            if (trimmedTitle.isEmpty()) {
                                showTitleError = true
                                return@Button
                            }
                            soundPreviewPlayer.stop()
                            val finalMask = if (repeatType == RepeatType.CUSTOM && customDaysMask == 0) {
                                CustomDays.bitForDayOfWeek(selectedDate.dayOfWeek.value)
                            } else {
                                customDaysMask
                            }
                            val resultTask = (existingTask ?: TaskEntity(
                                title = trimmedTitle,
                                dueDateEpochDay = selectedDate.toEpochDay(),
                                hour = selectedHour,
                                minute = selectedMinute
                            )).copy(
                                title = trimmedTitle,
                                description = description.trim(),
                                dueDateEpochDay = selectedDate.toEpochDay(),
                                hour = selectedHour,
                                minute = selectedMinute,
                                reminderEnabled = reminderEnabled,
                                soundId = selectedSound.id,
                                repeatType = repeatType,
                                customDaysMask = finalMask,
                                priority = priority,
                                snoozeUntilMillis = null,
                                isCompleted = if (isEdit) existingTask?.isCompleted ?: false else false
                            )
                            onSave(resultTask)
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_task_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isEdit) "Save Changes" else "Save Task",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = preferences.is24HourClock
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Reminder Time") },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedHour = timePickerState.hour
                        selectedMinute = timePickerState.minute
                        showTimePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDialog && existingTask != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete task?") },
            text = { Text("This will permanently remove \"${existingTask.title}\" and cancel any scheduled reminder alarms.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete(existingTask)
                    }
                ) { Text("Delete", color = StatusOverdue) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EditorCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun PickerTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isMono: Boolean = false
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = if (isMono) JetBrainsMono else MaterialTheme.typography.titleMedium.fontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
