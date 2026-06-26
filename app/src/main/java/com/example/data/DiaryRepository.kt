package com.example.data

import kotlinx.coroutines.flow.Flow

class DiaryRepository(private val db: DiaryDatabase) {
    private val userDao = db.userDao()
    private val diaryEntryDao = db.diaryEntryDao()
    private val taskDao = db.taskDao()
    private val goalDao = db.goalDao()
    private val reminderDao = db.reminderDao()

    // --- User Actions ---
    suspend fun registerUser(user: User): Long = userDao.insertUser(user)
    suspend fun getUserByUsername(username: String): User? = userDao.getUserByUsername(username)
    suspend fun getUserByUsernameOrEmail(usernameOrEmail: String): User? = userDao.getUserByUsernameOrEmail(usernameOrEmail)
    fun getUserById(id: Int): Flow<User?> = userDao.getUserById(id)
    suspend fun updateUser(user: User) = userDao.updateUser(user)

    // --- Diary Entry Actions ---
    suspend fun insertEntry(entry: DiaryEntry): Long = diaryEntryDao.insertEntry(entry)
    suspend fun updateEntry(entry: DiaryEntry) = diaryEntryDao.updateEntry(entry)
    suspend fun deleteEntry(entry: DiaryEntry) = diaryEntryDao.deleteEntry(entry)
    fun getEntriesForUser(userId: Int): Flow<List<DiaryEntry>> = diaryEntryDao.getEntriesForUser(userId)
    fun getEntriesForUserAndDate(userId: Int, date: String): Flow<List<DiaryEntry>> = 
        diaryEntryDao.getEntriesForUserAndDate(userId, date)
    fun getEntryById(id: Int): Flow<DiaryEntry?> = diaryEntryDao.getEntryById(id)

    // --- Task Actions ---
    suspend fun insertTask(task: Task): Long = taskDao.insertTask(task)
    suspend fun updateTask(task: Task) = taskDao.updateTask(task)
    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)
    fun getTasksForUser(userId: Int): Flow<List<Task>> = taskDao.getTasksForUser(userId)

    // --- Goal Actions ---
    suspend fun insertGoal(goal: Goal): Long = goalDao.insertGoal(goal)
    suspend fun updateGoal(goal: Goal) = goalDao.updateGoal(goal)
    suspend fun deleteGoal(goal: Goal) = goalDao.deleteGoal(goal)
    fun getGoalsForUser(userId: Int): Flow<List<Goal>> = goalDao.getGoalsForUser(userId)

    // --- Reminder Actions ---
    suspend fun insertReminder(reminder: Reminder): Long = reminderDao.insertReminder(reminder)
    suspend fun updateReminder(reminder: Reminder) = reminderDao.updateReminder(reminder)
    suspend fun deleteReminder(reminder: Reminder) = reminderDao.deleteReminder(reminder)
    fun getRemindersForUser(userId: Int): Flow<List<Reminder>> = reminderDao.getRemindersForUser(userId)
}
