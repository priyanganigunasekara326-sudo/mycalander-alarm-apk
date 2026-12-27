package com.example.data

import androidx.room.TypeConverter

class TaskConverters {
    @TypeConverter
    fun fromRepeatType(value: RepeatType): String = value.name

    @TypeConverter
    fun toRepeatType(value: String?): RepeatType = RepeatType.fromNameOrDefault(value)

    @TypeConverter
    fun fromTaskPriority(value: TaskPriority): String = value.name

    @TypeConverter
    fun toTaskPriority(value: String?): TaskPriority = TaskPriority.fromNameOrDefault(value)
}
