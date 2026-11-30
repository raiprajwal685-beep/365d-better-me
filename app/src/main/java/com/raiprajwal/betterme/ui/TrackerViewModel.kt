package com.raiprajwal.betterme.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.raiprajwal.betterme.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TrackerState(
    val selectedDate: String = LocalDate.now().toString(),
    val startDate: String = LocalDate.now().toString(),
    val habits: List<HabitEntity> = emptyList(),
    val days: List<DayEntity> = emptyList(),
    val checks: List<CheckInEntity> = emptyList(),
    val activities: List<ActivityEntity> = emptyList()
) {
    val selectedDay: DayEntity? get() = days.find { it.date == selectedDate }
    val restDay: Boolean get() = selectedDay?.restDay == true
    val note: String get() = selectedDay?.note.orEmpty()
    val completedIds: Set<String> get() = checks.filter { it.date == selectedDate && it.completed }.map { it.habitId }.toSet()
    val selectedActivities: List<ActivityEntity> get() = activities.filter { it.date == selectedDate }
    val checkedDays: Int get() = (checks.filter { it.completed }.map { it.date } + activities.map { it.date } + days.filter { it.restDay || it.note.isNotBlank() }.map { it.date }).distinct().size
    val activityCount: Int get() = activities.size
    val totalMinutes: Int get() = activities.sumOf { it.minutes }
    val dayNumber: Int get() = runCatching { (LocalDate.parse(selectedDate).toEpochDay() - LocalDate.parse(startDate).toEpochDay() + 1).toInt().coerceIn(1, 365) }.getOrDefault(1)
    val yearProgress: Int get() = runCatching { (((LocalDate.now().toEpochDay() - LocalDate.parse(startDate).toEpochDay() + 1).coerceIn(0, 365) / 365.0) * 100).toInt() }.getOrDefault(0)
}

class TrackerViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = TrackerRepository(application)
    private val prefs = application.getSharedPreferences("365d-settings", 0)
    private val selectedDate = MutableStateFlow(LocalDate.now().toString())
    private val startDate = MutableStateFlow(prefs.getString("startDate", LocalDate.now().toString()) ?: LocalDate.now().toString())

    private data class DatabaseState(
        val habits: List<HabitEntity>,
        val days: List<DayEntity>,
        val checks: List<CheckInEntity>,
        val activities: List<ActivityEntity>
    )

    private val databaseState = combine(repo.habits(), repo.days(), repo.checkIns(), repo.activities()) { habits, days, checks, activities ->
        DatabaseState(habits, days, checks, activities)
    }

    val state: StateFlow<TrackerState> = combine(databaseState, selectedDate, startDate) { db, selected, start ->
        TrackerState(selected, start, db.habits, db.days, db.checks, db.activities)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrackerState())

    init { viewModelScope.launch { repo.seedDefaults() } }

    fun selectDate(date: String) { selectedDate.value = date }
    fun moveDate(delta: Long) { selectedDate.value = runCatching { LocalDate.parse(selectedDate.value).plusDays(delta).toString() }.getOrDefault(selectedDate.value) }
    fun setStartDate(date: String) {
        prefs.edit().putString("startDate", date).apply()
        startDate.value = date
    }
    fun toggleHabit(id: String) = viewModelScope.launch {
        val checked = id !in state.value.completedIds
        repo.setCheckIn(state.value.selectedDate, id, checked)
        if (state.value.restDay) repo.setRestDay(state.value.selectedDate, false)
    }
    fun addHabit(label: String) = viewModelScope.launch { if (label.isNotBlank() && state.value.habits.size < 8) repo.addHabit(label.trim()) }
    fun removeHabit(id: String) = viewModelScope.launch { repo.removeHabit(id) }
    fun toggleRestDay() = viewModelScope.launch { repo.setRestDay(state.value.selectedDate, !state.value.restDay) }
    fun saveNote(note: String) = viewModelScope.launch { repo.saveNote(state.value.selectedDate, note) }
    fun addActivity(name: String, minutes: Int) = viewModelScope.launch {
        if (name.isNotBlank() && minutes in 1..600) repo.addActivity(state.value.selectedDate, name.trim(), minutes)
    }
    fun removeActivity(id: String) = viewModelScope.launch { repo.removeActivity(id) }
}
