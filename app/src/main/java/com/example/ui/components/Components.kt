package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.RepeatType
import com.example.data.TaskEntity
import com.example.data.TaskPriority
import com.example.ui.theme.DayTaskBlueBright
import com.example.ui.theme.DayTaskBluePrimary
import com.example.ui.theme.DayTaskCerulean
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusSnooze
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Crisp custom geometric DayTask brand emblem drawn via Canvas so it scales losslessly at any size.
 */
@Composable
fun DayTaskLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    inverted: Boolean = false
) {
    val description = stringResource(R.string.cd_daytask_logo)
    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            // Rounded badge background
            if (inverted) {
                drawRoundRect(
                    color = Color.White,
                    cornerRadius = CornerRadius(w * 0.28f, h * 0.28f)
                )
            } else {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(DayTaskBlueBright, DayTaskBluePrimary)
                    ),
                    cornerRadius = CornerRadius(w * 0.28f, h * 0.28f)
                )
            }

            val fg = if (inverted) DayTaskBluePrimary else Color.White
            val accent = if (inverted) DayTaskBlueBright else DayTaskCerulean

            // Calendar outer card
            val calLeft = w * 0.21f
            val calTop = h * 0.25f
            val calW = w * 0.56f
            val calH = h * 0.52f
            drawRoundRect(
                color = fg,
                topLeft = Offset(calLeft, calTop),
                size = Size(calW, calH),
                cornerRadius = CornerRadius(w * 0.09f, h * 0.09f)
            )

            // Calendar top binder pins
            val pinW = w * 0.075f
            val pinH = h * 0.13f
            drawRoundRect(
                color = fg,
                topLeft = Offset(calLeft + calW * 0.22f, calTop - pinH * 0.45f),
                size = Size(pinW, pinH),
                cornerRadius = CornerRadius(pinW * 0.5f, pinW * 0.5f)
            )
            drawRoundRect(
                color = fg,
                topLeft = Offset(calLeft + calW * 0.65f, calTop - pinH * 0.45f),
                size = Size(pinW, pinH),
                cornerRadius = CornerRadius(pinW * 0.5f, pinW * 0.5f)
            )

            // Checkmark cut inside calendar
            val checkPath = Path().apply {
                moveTo(calLeft + calW * 0.22f, calTop + calH * 0.54f)
                lineTo(calLeft + calW * 0.43f, calTop + calH * 0.74f)
                lineTo(calLeft + calW * 0.79f, calTop + calH * 0.34f)
            }
            drawPath(
                path = checkPath,
                color = if (inverted) Color.White else DayTaskBluePrimary,
                style = Stroke(
                    width = w * 0.095f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Small cerulean notification dot badge at bottom right
            val badgeRadius = w * 0.16f
            val badgeCenter = Offset(w * 0.76f, h * 0.75f)
            drawCircle(
                color = if (inverted) Color.White else DayTaskBluePrimary,
                radius = badgeRadius * 1.18f,
                center = badgeCenter
            )
            drawCircle(
                color = accent,
                radius = badgeRadius,
                center = badgeCenter
            )
            // Mini clock hand/dot inside badge
            drawCircle(
                color = Color.White,
                radius = badgeRadius * 0.36f,
                center = badgeCenter
            )
        }
    }
}

@Composable
fun TaskCard(
    task: TaskEntity,
    is24HourClock: Boolean,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDateBadge: Boolean = true
) {
    val nowMillis = System.currentTimeMillis()
    val isOverdue = task.isOverdue(nowMillis)
    val isSnoozed = task.isSnoozed(nowMillis)
    val today = LocalDate.now()

    val accentColor = when {
        task.isCompleted -> StatusSuccess
        isOverdue -> StatusOverdue
        isSnoozed -> StatusSnooze
        task.priority == TaskPriority.HIGH -> StatusWarning
        else -> MaterialTheme.colorScheme.primary
    }

    val checkBg by animateColorAsState(
        targetValue = if (task.isCompleted) StatusSuccess else Color.Transparent,
        label = "check_bg"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("task_item_card_${task.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOverdue && !task.isCompleted) {
                StatusOverdue.copy(alpha = 0.38f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            }
        ),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left vertical semantic strip
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor.copy(alpha = if (task.isCompleted) 0.5f else 0.9f))
            )

            // 48dp accessible completion checkbox target
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleComplete)
                    .semantics {
                        contentDescription = if (task.isCompleted) {
                            "Reopen ${task.title}"
                        } else {
                            "Mark ${task.title} completed"
                        }
                    }
                    .testTag("task_check_${task.id}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = CircleShape,
                    color = checkBg,
                    border = BorderStroke(
                        width = 2.dp,
                        color = if (task.isCompleted) StatusSuccess else accentColor.copy(alpha = 0.75f)
                    )
                ) {
                    if (task.isCompleted) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (task.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (task.priority == TaskPriority.HIGH && !task.isCompleted) {
                        StatusPill(
                            text = "High",
                            containerColor = StatusWarning.copy(alpha = 0.14f),
                            contentColor = StatusWarning
                        )
                    }
                }

                if (task.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Time chip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = if (isOverdue && !task.isCompleted) StatusOverdue else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        val timeText = if (showDateBadge) {
                            "${task.formattedDate(today)} • ${task.formattedTime(is24HourClock)}"
                        } else {
                            task.formattedTime(is24HourClock)
                        }
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Medium
                            ),
                            color = if (isOverdue && !task.isCompleted) StatusOverdue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (task.repeatType != RepeatType.NONE) {
                        Icon(
                            imageVector = Icons.Outlined.Repeat,
                            contentDescription = "Repeats ${task.formattedRepeatSummary()}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    if (isSnoozed) {
                        val snoozeTime = Instant.ofEpochMilli(task.snoozeUntilMillis ?: nowMillis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalTime()
                            .format(
                                DateTimeFormatter.ofPattern(
                                    if (is24HourClock) "HH:mm" else "h:mm a",
                                    Locale.getDefault()
                                )
                            )
                        StatusPill(
                            text = "Snoozed $snoozeTime",
                            containerColor = StatusSnooze.copy(alpha = 0.14f),
                            contentColor = StatusSnooze,
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Snooze,
                                    contentDescription = null,
                                    tint = StatusSnooze,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        )
                    } else if (isOverdue && !task.isCompleted) {
                        StatusPill(
                            text = "Overdue",
                            containerColor = StatusOverdue.copy(alpha = 0.14f),
                            contentColor = StatusOverdue
                        )
                    }
                }
            }

            // Right reminder indicator
            Icon(
                imageVector = if (task.reminderEnabled && !task.isCompleted) {
                    Icons.Outlined.NotificationsActive
                } else {
                    Icons.Outlined.NotificationsOff
                },
                contentDescription = if (task.reminderEnabled && !task.isCompleted) {
                    "Reminder enabled"
                } else {
                    "Reminder off"
                },
                tint = if (task.reminderEnabled && !task.isCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) icon()
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EmptyTasksView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    showIllustration: Boolean = true
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_tasks)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showIllustration) {
            AsyncImage(
                model = R.drawable.img_empty_tasks,
                contentDescription = stringResource(R.string.cd_empty_tasks),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(210.dp)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(20.dp))
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("empty_state_action_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = actionLabel)
            }
        }
    }
}

fun formatClockTime(time: LocalTime, is24Hour: Boolean, includeSeconds: Boolean = true): String {
    val pattern = when {
        is24Hour && includeSeconds -> "HH:mm:ss"
        is24Hour -> "HH:mm"
        includeSeconds -> "hh:mm:ss a"
        else -> "h:mm a"
    }
    return time.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}
