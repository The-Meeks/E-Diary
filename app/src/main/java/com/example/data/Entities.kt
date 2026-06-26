package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fullName: String,
    val email: String,
    val username: String,
    val password: String,
    val profilePicture: String, // String representation of selected avatar (e.g., "avatar_1", "avatar_2")
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "diary_entries")
data class DiaryEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val title: String,
    val content: String,
    val category: String,
    val entryDate: String, // Format: YYYY-MM-DD
    val favorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val task: String,
    val priority: String, // "Low", "Medium", "High"
    val dueDate: String, // Format: YYYY-MM-DD
    val completed: Boolean = false
)

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val goal: String,
    val targetDate: String, // Format: YYYY-MM-DD
    val progress: Int = 0, // 0 to 100
    val completed: Boolean = false
)

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val title: String,
    val reminderType: String, // "Daily", "Event", "Birthday", "Goal"
    val reminderDate: String, // Format: YYYY-MM-DD
    val reminderTime: String, // Format: HH:MM
    val completed: Boolean = false
)
