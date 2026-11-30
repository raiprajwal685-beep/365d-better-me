package com.raiprajwal.betterme.data

import androidx.room.Entity
import androidx.room.Index

@Entity(tableName = "days")
data class DayEntity(
    @androidx.room.PrimaryKey val date: String,
    val restDay: Boolean = false,
    val note: String = ""
)

@Entity(tableName = "habits")
data class HabitEntity(
    @androidx.room.PrimaryKey val id: String,
    val label: String,
    val detail: String,
    val isDefault: Boolean = false
)

@Entity(tableName = "check_ins", primaryKeys = ["date", "habitId"])
data class CheckInEntity(val date: String, val habitId: String, val completed: Boolean)

@Entity(tableName = "activities", indices = [Index("date")])
data class ActivityEntity(
    @androidx.room.PrimaryKey val id: String,
    val date: String,
    val name: String,
    val minutes: Int
)
