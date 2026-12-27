package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val dueDateEpochDay: Long,
    val hour: Int,
    val minute: Int,
    val reminderEnabled: Boolean = true,
    val soundId: String = ReminderSound.CHIME.id,
    val repeatType: RepeatType = RepeatType.NONE,
    val customDaysMask: Int = 0,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val snoozeUntilMillis: Long? = null,
    val priority: TaskPriority = TaskPriority.NORMAL,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val localDate: LocalDate
        get() = LocalDate.ofEpochDay(dueDateEpochDay)

    val localTime: LocalTime
        get() = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    val scheduledDateTime: LocalDateTime
        get() = LocalDateTime.of(localDate, localTime)

    val sound: ReminderSound
        get() = ReminderSound.fromId(soundId)

    fun scheduledTriggerMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long =
        scheduledDateTime.atZone(zoneId).toInstant().toEpochMilli()

    fun effectiveNextTriggerMillis(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (isCompleted || !reminderEnabled) return null
        val activeSnooze = snoozeUntilMillis
        if (activeSnooze != null && activeSnooze > nowMillis) {
            return activeSnooze
        }
        val base = scheduledTriggerMillis(zoneId)
        if (base > nowMillis) {
            return base
        }
        if (repeatType == RepeatType.NONE) {
            return null
        }
        val nowDateTime = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDateTime()
        return nextOccurrenceAfter(nowDateTime)?.atZone(zoneId)?.toInstant()?.toEpochMilli()
    }

    fun isOverdue(nowMillis: Long = System.currentTimeMillis(), zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (isCompleted) return false
        val activeSnooze = snoozeUntilMillis
        if (activeSnooze != null && activeSnooze > nowMillis) {
            return false
        }
        return scheduledTriggerMillis(zoneId) < nowMillis
    }

    fun isSnoozed(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val snooze = snoozeUntilMillis ?: return false
        return !isCompleted && snooze > nowMillis
    }

    fun nextOccurrenceAfter(reference: LocalDateTime): LocalDateTime? {
        var candidate = scheduledDateTime
        val time = localTime
        return when (repeatType) {
            RepeatType.NONE -> null
            RepeatType.DAILY -> {
                if (!candidate.isAfter(reference)) {
                    val daysDiff = java.time.temporal.ChronoUnit.DAYS.between(candidate.toLocalDate(), reference.toLocalDate())
                    candidate = candidate.plusDays(daysDiff.coerceAtLeast(0L))
                    if (!candidate.isAfter(reference)) {
                        candidate = candidate.plusDays(1)
                    }
                }
                candidate
            }
            RepeatType.WEEKLY -> {
                while (!candidate.isAfter(reference)) {
                    candidate = candidate.plusWeeks(1)
                }
                candidate
            }
            RepeatType.MONTHLY -> {
                val anchorDay = localDate.dayOfMonth
                var ym = java.time.YearMonth.from(localDate)
                while (!candidate.isAfter(reference)) {
                    ym = ym.plusMonths(1)
                    val clampedDay = anchorDay.coerceAtMost(ym.lengthOfMonth())
                    candidate = LocalDateTime.of(ym.atDay(clampedDay), time)
                }
                candidate
            }
            RepeatType.YEARLY -> {
                val anchorMonth = localDate.month
                val anchorDay = localDate.dayOfMonth
                var year = localDate.year
                while (!candidate.isAfter(reference)) {
                    year += 1
                    val ym = java.time.YearMonth.of(year, anchorMonth)
                    val clampedDay = anchorDay.coerceAtMost(ym.lengthOfMonth())
                    candidate = LocalDateTime.of(ym.atDay(clampedDay), time)
                }
                candidate
            }
            RepeatType.CUSTOM -> {
                if (customDaysMask == 0) return null
                var searchDate = maxOf(localDate, reference.toLocalDate())
                for (i in 0..14) {
                    val date = searchDate.plusDays(i.toLong())
                    val bit = CustomDays.bitForDayOfWeek(date.dayOfWeek.value)
                    if (CustomDays.isDaySelected(customDaysMask, bit)) {
                        val dt = LocalDateTime.of(date, time)
                        if (dt.isAfter(reference)) {
                            return dt
                        }
                    }
                }
                null
            }
        }
    }

    fun formattedRepeatSummary(): String = when (repeatType) {
        RepeatType.CUSTOM -> CustomDays.formatSummary(customDaysMask)
        else -> repeatType.label
    }

    fun formattedTime(is24Hour: Boolean): String {
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        return localTime.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
    }

    fun formattedDate(today: LocalDate = LocalDate.now()): String = when (localDate) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> localDate.format(
            DateTimeFormatter.ofPattern(
                if (localDate.year == today.year) "EEE, d MMM" else "d MMM yyyy",
                Locale.getDefault()
            )
        )
    }

    fun formattedFullDate(): String =
        localDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()))
}
