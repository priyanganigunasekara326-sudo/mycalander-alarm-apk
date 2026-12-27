package com.example.data

import com.example.R

enum class RepeatType(val label: String, val shortLabel: String) {
    NONE("Does not repeat", "Once"),
    DAILY("Every day", "Daily"),
    WEEKLY("Every week", "Weekly"),
    MONTHLY("Every month", "Monthly"),
    YEARLY("Every year", "Yearly"),
    CUSTOM("Custom days", "Custom");

    companion object {
        fun fromNameOrDefault(name: String?): RepeatType =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

enum class TaskPriority(val label: String) {
    LOW("Low"),
    NORMAL("Normal"),
    HIGH("High");

    companion object {
        fun fromNameOrDefault(name: String?): TaskPriority =
            entries.firstOrNull { it.name == name } ?: NORMAL
    }
}

enum class DarkModeOption(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromNameOrDefault(name: String?): DarkModeOption =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class ReminderSound(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val channelId: String,
    val rawResId: Int,
    val channelNameRes: Int,
    val channelDescRes: Int
) {
    CHIME(
        id = "chime",
        displayName = "Crystal Chime",
        subtitle = "Soft ascending melody",
        channelId = "daytask_reminders_chime",
        rawResId = R.raw.reminder_chime,
        channelNameRes = R.string.channel_chime_name,
        channelDescRes = R.string.channel_chime_desc
    ),
    BELL(
        id = "bell",
        displayName = "Gentle Bell",
        subtitle = "Warm resonant bell",
        channelId = "daytask_reminders_bell",
        rawResId = R.raw.reminder_bell,
        channelNameRes = R.string.channel_bell_name,
        channelDescRes = R.string.channel_bell_desc
    ),
    PING(
        id = "ping",
        displayName = "Crisp Ping",
        subtitle = "Quick double chime",
        channelId = "daytask_reminders_ping",
        rawResId = R.raw.reminder_ping,
        channelNameRes = R.string.channel_ping_name,
        channelDescRes = R.string.channel_ping_desc
    ),
    PULSE(
        id = "pulse",
        displayName = "Warm Pulse",
        subtitle = "Calm marimba cadence",
        channelId = "daytask_reminders_pulse",
        rawResId = R.raw.reminder_pulse,
        channelNameRes = R.string.channel_pulse_name,
        channelDescRes = R.string.channel_pulse_desc
    ),
    CLASSIC(
        id = "classic",
        displayName = "Classic Alert",
        subtitle = "Bright clear triple tone",
        channelId = "daytask_reminders_classic",
        rawResId = R.raw.reminder_classic,
        channelNameRes = R.string.channel_classic_name,
        channelDescRes = R.string.channel_classic_desc
    );

    companion object {
        fun fromId(id: String?): ReminderSound =
            entries.firstOrNull { it.id == id } ?: CHIME
    }
}

/**
 * Bitmask helpers for custom repeat weekdays (Monday = bit 0 .. Sunday = bit 6).
 */
object CustomDays {
    const val MON = 1 shl 0
    const val TUE = 1 shl 1
    const val WED = 1 shl 2
    const val THU = 1 shl 3
    const val FRI = 1 shl 4
    const val SAT = 1 shl 5
    const val SUN = 1 shl 6

    val orderedDays = listOf(
        MON to "Mon",
        TUE to "Tue",
        WED to "Wed",
        THU to "Thu",
        FRI to "Fri",
        SAT to "Sat",
        SUN to "Sun"
    )

    val orderedShortLetters = listOf(
        MON to "M",
        TUE to "T",
        WED to "W",
        THU to "T",
        FRI to "F",
        SAT to "S",
        SUN to "S"
    )

    fun bitForDayOfWeek(dayOfWeekValue: Int): Int {
        // java.time.DayOfWeek: MONDAY = 1 .. SUNDAY = 7
        return 1 shl ((dayOfWeekValue - 1).coerceIn(0, 6))
    }

    fun isDaySelected(mask: Int, bit: Int): Boolean = (mask and bit) != 0

    fun toggleDay(mask: Int, bit: Int): Int = mask xor bit

    fun formatSummary(mask: Int): String {
        if (mask == 0) return "No days selected"
        if (mask == (MON or TUE or WED or THU or FRI)) return "Weekdays"
        if (mask == (SAT or SUN)) return "Weekends"
        if (mask == (MON or TUE or WED or THU or FRI or SAT or SUN)) return "Every day"
        return orderedDays.filter { (bit, _) -> isDaySelected(mask, bit) }.joinToString(", ") { it.second }
    }
}
