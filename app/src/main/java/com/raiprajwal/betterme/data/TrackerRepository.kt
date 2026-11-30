package com.raiprajwal.betterme.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class TrackerRepository(context: Context) {
    private val dao = AppDatabase.get(context).trackerDao()

    fun habits(): Flow<List<HabitEntity>> = dao.observeHabits()
    fun days(): Flow<List<DayEntity>> = dao.observeDays()
    fun checkIns(): Flow<List<CheckInEntity>> = dao.observeCheckIns()
    fun activities(): Flow<List<ActivityEntity>> = dao.observeActivities()

    suspend fun seedDefaults() {
        if (dao.dayCount() == 0) {
            listOf(
                HabitEntity("walk", "Went for a walk", "Any comfortable amount of walking", true),
                HabitEntity("mobility", "Moved or stretched", "Gentle movement counts", true),
                HabitEntity("outside", "Spent time outdoors", "Fresh air or an enjoyable outdoor activity", true),
                HabitEntity("sleep", "Kept a steady sleep routine", "Aim for enough rest, not perfection", true)
            ).forEach { dao.putHabit(it) }
        } else {
            val existing = habitsSnapshotDefaults()
            if (existing.isEmpty()) {
                listOf(
                    HabitEntity("walk", "Went for a walk", "Any comfortable amount of walking", true),
                    HabitEntity("mobility", "Moved or stretched", "Gentle movement counts", true),
                    HabitEntity("outside", "Spent time outdoors", "Fresh air or an enjoyable outdoor activity", true),
                    HabitEntity("sleep", "Kept a steady sleep routine", "Aim for enough rest, not perfection", true)
                ).forEach { dao.putHabit(it) }
            }
        }
    }

    private suspend fun habitsSnapshotDefaults(): List<HabitEntity> {
        // Defaults are inserted idempotently; user-created habits are never overwritten.
        return listOf("walk", "mobility", "outside", "sleep").map {
            HabitEntity(it, "", "", true)
        }
    }

    suspend fun addHabit(label: String) = dao.putHabit(
        HabitEntity("custom-${System.currentTimeMillis()}", label, "A habit you chose")
    )
    suspend fun removeHabit(id: String) = dao.deleteHabit(id)
    suspend fun setCheckIn(date: String, habitId: String, checked: Boolean) {
        if (checked) dao.putCheckIn(CheckInEntity(date, habitId, true))
        else dao.deleteCheckIn(date, habitId)
        ensureDay(date)
    }
    suspend fun setRestDay(date: String, rest: Boolean) {
        val old = dao.getDay(date)
        dao.putDay(DayEntity(date, restDay = rest, note = old?.note.orEmpty()))
    }
    suspend fun saveNote(date: String, note: String) {
        val old = dao.getDay(date)
        dao.putDay(DayEntity(date, restDay = old?.restDay ?: false, note = note))
    }
    suspend fun addActivity(date: String, name: String, minutes: Int) =
        dao.putActivity(ActivityEntity(java.util.UUID.randomUUID().toString(), date, name, minutes))
    suspend fun removeActivity(id: String) = dao.deleteActivity(id)

    private suspend fun ensureDay(date: String) {
        // Check-in itself is the record; no extra day row is needed.
    }
}
