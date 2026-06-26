package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: DiaryRepository

    // --- Authentication States ---
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // PIN Protection state
    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _userPin = MutableStateFlow<String?>(null) // Local simple PIN lock
    val userPin: StateFlow<String?> = _userPin.asStateFlow()

    // --- Dashboard & Quotes ---
    private val _dailyQuote = MutableStateFlow<Quote?>(null)
    val dailyQuote: StateFlow<Quote?> = _dailyQuote.asStateFlow()

    private val _quoteLoading = MutableStateFlow(false)
    val quoteLoading: StateFlow<Boolean> = _quoteLoading.asStateFlow()

    // --- Data Flows (Reactive to currentUser) ---
    val allEntries: StateFlow<List<DiaryEntry>> = _currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getEntriesForUser(user.id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTasks: StateFlow<List<Task>> = _currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getTasksForUser(user.id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGoals: StateFlow<List<Goal>> = _currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getGoalsForUser(user.id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReminders: StateFlow<List<Reminder>> = _currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getRemindersForUser(user.id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Calendar Date State ---
    private val _selectedDate = MutableStateFlow(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    val selectedDateEntries: StateFlow<List<DiaryEntry>> = combine(_currentUser, _selectedDate) { user, date ->
        user to date
    }.flatMapLatest { (user, date) ->
        if (user != null) repository.getEntriesForUserAndDate(user.id, date)
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Draft Auto-save State ---
    private val _draftSaving = MutableStateFlow(false)
    val draftSaving: StateFlow<Boolean> = _draftSaving.asStateFlow()

    private val _draftSavedTime = MutableStateFlow<String?>(null)
    val draftSavedTime: StateFlow<String?> = _draftSavedTime.asStateFlow()

    init {
        val database = DiaryDatabase.getDatabase(application)
        repository = DiaryRepository(database)
    }

    // --- Authentication Actions ---
    fun register(fullName: String, email: String, username: String, password: String, avatar: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authError.value = null
            try {
                val existing = repository.getUserByUsername(username)
                if (existing != null) {
                    _authError.value = "Username already exists"
                    return@launch
                }
                val newUser = User(
                    fullName = fullName,
                    email = email,
                    username = username,
                    password = password,
                    profilePicture = avatar
                )
                val userId = repository.registerUser(newUser)
                _currentUser.value = newUser.copy(id = userId.toInt())
                fetchQuote()
                onSuccess()
            } catch (e: Exception) {
                _authError.value = "Registration failed: ${e.localizedMessage}"
            }
        }
    }

    fun login(usernameOrEmail: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authError.value = null
            try {
                val user = repository.getUserByUsernameOrEmail(usernameOrEmail)
                if (user == null || user.password != password) {
                    _authError.value = "Invalid username/email or password"
                    return@launch
                }
                _currentUser.value = user
                // Check if PIN lock is enabled
                if (!_userPin.value.isNullOrEmpty()) {
                    _isLocked.value = true
                }
                fetchQuote()
                onSuccess()
            } catch (e: Exception) {
                _authError.value = "Login failed: ${e.localizedMessage}"
            }
        }
    }

    fun verifyUserForReset(usernameOrEmail: String, fullName: String, onSuccess: (User) -> Unit) {
        viewModelScope.launch {
            _authError.value = null
            try {
                val user = repository.getUserByUsernameOrEmail(usernameOrEmail)
                if (user == null) {
                    _authError.value = "Account not found with that username or email"
                    return@launch
                }
                if (!user.fullName.equals(fullName, ignoreCase = true)) {
                    _authError.value = "Security validation failed. Full Name does not match."
                    return@launch
                }
                onSuccess(user)
            } catch (e: Exception) {
                _authError.value = "Validation failed: ${e.localizedMessage}"
            }
        }
    }

    fun resetPassword(usernameOrEmail: String, newPassword: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authError.value = null
            try {
                val user = repository.getUserByUsernameOrEmail(usernameOrEmail)
                if (user == null) {
                    _authError.value = "Account not found with that username or email"
                    return@launch
                }
                val updatedUser = user.copy(password = newPassword)
                repository.updateUser(updatedUser)
                onSuccess()
            } catch (e: Exception) {
                _authError.value = "Password reset failed: ${e.localizedMessage}"
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun logout() {
        _currentUser.value = null
        _dailyQuote.value = null
        _isLocked.value = false
    }

    fun updateProfile(fullName: String, email: String, avatar: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = user.copy(fullName = fullName, email = email, profilePicture = avatar)
            repository.updateUser(updated)
            _currentUser.value = updated
        }
    }

    // --- PIN Actions ---
    fun setPin(pin: String?) {
        _userPin.value = pin
        if (pin.isNullOrEmpty()) {
            _isLocked.value = false
        }
    }

    fun unlock(pin: String): Boolean {
        return if (_userPin.value == pin) {
            _isLocked.value = false
            true
        } else {
            false
        }
    }

    fun lockApp() {
        if (!_userPin.value.isNullOrEmpty()) {
            _isLocked.value = true
        }
    }

    // --- Quote Actions ---
    fun fetchQuote() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _quoteLoading.value = true
            try {
                val apiKey = BuildConfig.GEMINI_API_KEY
                val quote = GeminiQuoteService.getDailyQuote(apiKey, user.fullName)
                _dailyQuote.value = quote
            } catch (e: Exception) {
                _dailyQuote.value = GeminiQuoteService.getRandomOfflineQuote()
            } finally {
                _quoteLoading.value = false
            }
        }
    }

    // --- Diary Entry Actions ---
    fun saveEntry(
        id: Int,
        title: String,
        content: String,
        category: String,
        date: String,
        favorite: Boolean,
        onComplete: (Int) -> Unit
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            _draftSaving.value = true
            try {
                val entry = DiaryEntry(
                    id = if (id > 0) id else 0,
                    userId = user.id,
                    title = title,
                    content = content,
                    category = category,
                    entryDate = date,
                    favorite = favorite
                )
                val newId = if (id > 0) {
                    repository.updateEntry(entry)
                    id
                } else {
                    repository.insertEntry(entry).toInt()
                }
                _draftSavedTime.value = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                onComplete(newId)
            } catch (e: Exception) {
                Log.e("DiaryViewModel", "Failed to save entry: ${e.message}")
            } finally {
                _draftSaving.value = false
            }
        }
    }

    fun deleteEntry(entry: DiaryEntry) {
        viewModelScope.launch {
            repository.deleteEntry(entry)
        }
    }

    // --- Task Actions ---
    fun addTask(taskText: String, priority: String, dueDate: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val task = Task(
                userId = user.id,
                task = taskText,
                priority = priority,
                dueDate = dueDate,
                completed = false
            )
            repository.insertTask(task)
        }
    }

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task.copy(completed = !task.completed))
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    // --- Goal Actions ---
    fun addGoal(goalText: String, targetDate: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val goal = Goal(
                userId = user.id,
                goal = goalText,
                targetDate = targetDate,
                progress = 0,
                completed = false
            )
            repository.insertGoal(goal)
        }
    }

    fun updateGoalProgress(goal: Goal, progress: Int) {
        viewModelScope.launch {
            val completed = progress >= 100
            repository.updateGoal(goal.copy(progress = progress, completed = completed))
        }
    }

    fun deleteGoal(goal: Goal) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
        }
    }

    // --- Reminder Actions ---
    fun addReminder(title: String, type: String, date: String, time: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val reminder = Reminder(
                userId = user.id,
                title = title,
                reminderType = type,
                reminderDate = date,
                reminderTime = time,
                completed = false
            )
            repository.insertReminder(reminder)
        }
    }

    fun toggleReminder(reminder: Reminder) {
        viewModelScope.launch {
            repository.updateReminder(reminder.copy(completed = !reminder.completed))
        }
    }

    fun deleteReminder(reminder: Reminder) {
        viewModelScope.launch {
            repository.deleteReminder(reminder)
        }
    }

    // --- Calendar Selection ---
    fun selectDate(date: String) {
        _selectedDate.value = date
    }
}
