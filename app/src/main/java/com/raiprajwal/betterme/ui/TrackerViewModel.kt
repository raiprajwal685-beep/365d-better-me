package com.raiprajwal.betterme.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.raiprajwal.betterme.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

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

    fun createBackup(): String {
        val current = state.value
        fun array(items: List<JSONObject>) = JSONArray().apply { items.forEach { put(it) } }
        val root = JSONObject()
            .put("app", "365d-better-me")
            .put("formatVersion", 1)
            .put("createdAt", java.time.Instant.now().toString())
            .put("startDate", current.startDate)
            .put("habits", array(current.habits.map { JSONObject().put("id", it.id).put("label", it.label).put("detail", it.detail).put("isDefault", it.isDefault) }))
            .put("days", array(current.days.map { JSONObject().put("date", it.date).put("restDay", it.restDay).put("note", it.note) }))
            .put("checkIns", array(current.checks.map { JSONObject().put("date", it.date).put("habitId", it.habitId).put("completed", it.completed) }))
            .put("activities", array(current.activities.map { JSONObject().put("id", it.id).put("date", it.date).put("name", it.name).put("minutes", it.minutes) }))
        return root.toString(2)
    }

    fun restoreBackup(json: String, onResult: (Boolean, String) -> Unit) = viewModelScope.launch {
        try {
            val root = JSONObject(json)
            val habits: List<HabitEntity>
            val days = mutableListOf<DayEntity>()
            val checks = mutableListOf<CheckInEntity>()
            val activities = mutableListOf<ActivityEntity>()
            val restoredStart: String

            if (root.optString("app") == "365d-better-me" && root.optInt("formatVersion", -1) == 1) {
                val habitsJson = root.getJSONArray("habits")
                require(habitsJson.length() in 1..8) { "Backup must contain 1–8 habits." }
                habits = (0 until habitsJson.length()).map { i ->
                    val o = habitsJson.getJSONObject(i)
                    HabitEntity(o.getString("id"), o.getString("label").take(60), o.optString("detail"), o.optBoolean("isDefault"))
                }
                val daysJson = root.getJSONArray("days")
                for (i in 0 until daysJson.length()) {
                    val o = daysJson.getJSONObject(i); val date = o.getString("date"); LocalDate.parse(date)
                    days += DayEntity(date, o.optBoolean("restDay"), o.optString("note").take(5000))
                }
                val checksJson = root.getJSONArray("checkIns")
                for (i in 0 until checksJson.length()) {
                    val o = checksJson.getJSONObject(i); val date = o.getString("date"); LocalDate.parse(date)
                    checks += CheckInEntity(date, o.getString("habitId"), o.optBoolean("completed"))
                }
                val activitiesJson = root.getJSONArray("activities")
                for (i in 0 until activitiesJson.length()) {
                    val o = activitiesJson.getJSONObject(i); val date = o.getString("date"); LocalDate.parse(date)
                    val minutes = o.getInt("minutes"); require(minutes in 1..600)
                    activities += ActivityEntity(o.getString("id"), date, o.getString("name").take(100), minutes)
                }
                restoredStart = root.getString("startDate")
            } else {
                // Import the original React/Vite browser backup format (version 1).
                require(root.optInt("version", -1) == 1 && root.opt("days") is JSONObject) {
                    "This is not a supported 365D backup."
                }
                val habitsJson = root.getJSONArray("habits")
                require(habitsJson.length() in 1..8) { "Backup must contain 1–8 habits." }
                val defaultIds = setOf("walk", "mobility", "outside", "sleep")
                habits = (0 until habitsJson.length()).map { i ->
                    val o = habitsJson.getJSONObject(i)
                    val id = o.getString("id")
                    HabitEntity(id, o.getString("label").take(60), o.optString("detail"), id in defaultIds)
                }
                val dayObject = root.getJSONObject("days")
                val keys = dayObject.keys()
                while (keys.hasNext()) {
                    val date = keys.next(); LocalDate.parse(date)
                    val day = dayObject.getJSONObject(date)
                    val note = day.optString("note").take(5000)
                    val rest = day.optBoolean("restDay")
                    if (note.isNotBlank() || rest) days += DayEntity(date, rest, note)
                    val checked = day.optJSONObject("checked")
                    if (checked != null) {
                        val checkKeys = checked.keys()
                        while (checkKeys.hasNext()) {
                            val habitId = checkKeys.next()
                            if (checked.optBoolean(habitId) && habits.any { it.id == habitId }) {
                                checks += CheckInEntity(date, habitId, true)
                            }
                        }
                    }
                    val dayActivities = day.optJSONArray("activities") ?: JSONArray()
                    for (i in 0 until dayActivities.length()) {
                        val item = dayActivities.getJSONObject(i)
                        val minutes = item.getInt("minutes"); require(minutes in 1..600)
                        activities += ActivityEntity(item.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }, date, item.getString("name").take(100), minutes)
                    }
                }
                restoredStart = root.optString("startDate", LocalDate.now().toString())
            }
            require(habits.map { it.id }.distinct().size == habits.size) { "Backup contains duplicate habit IDs." }
            LocalDate.parse(restoredStart)
            repo.replaceAll(habits, days, checks, activities)
            prefs.edit().putString("startDate", restoredStart).apply()
            startDate.value = restoredStart
            onResult(true, "Backup restored. Previous app data was replaced.")
        } catch (e: Exception) {
            onResult(false, "Restore failed: ${e.message ?: "Invalid backup file"}")
        }
    }

}
