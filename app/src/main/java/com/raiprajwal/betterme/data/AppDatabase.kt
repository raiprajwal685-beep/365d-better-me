package com.raiprajwal.betterme.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {
    @Query("SELECT * FROM habits ORDER BY isDefault DESC, label")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM days ORDER BY date DESC")
    fun observeDays(): Flow<List<DayEntity>>

    @Query("SELECT * FROM check_ins")
    fun observeCheckIns(): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM activities ORDER BY date DESC")
    fun observeActivities(): Flow<List<ActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: String)

    @Query("DELETE FROM check_ins WHERE habitId = :id")
    suspend fun deleteChecksForHabit(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDay(day: DayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCheckIn(checkIn: CheckInEntity)

    @Query("DELETE FROM check_ins WHERE date = :date AND habitId = :habitId")
    suspend fun deleteCheckIn(date: String, habitId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putActivity(activity: ActivityEntity)

    @Query("DELETE FROM activities WHERE id = :id")
    suspend fun deleteActivity(id: String)

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun habitCount(): Int

    @Query("SELECT * FROM days WHERE date = :date LIMIT 1")
    suspend fun getDay(date: String): DayEntity?

    @Query("DELETE FROM days") suspend fun clearDays()
    @Query("DELETE FROM habits") suspend fun clearHabits()
    @Query("DELETE FROM check_ins") suspend fun clearCheckIns()
    @Query("DELETE FROM activities") suspend fun clearActivities()

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putHabits(items: List<HabitEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putDays(items: List<DayEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putCheckIns(items: List<CheckInEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putActivities(items: List<ActivityEntity>)

    @Transaction
    suspend fun replaceAll(habits: List<HabitEntity>, days: List<DayEntity>, checks: List<CheckInEntity>, activities: List<ActivityEntity>) {
        clearDays(); clearHabits(); clearCheckIns(); clearActivities()
        putHabits(habits); putDays(days); putCheckIns(checks); putActivities(activities)
    }
}

@Database(
    entities = [DayEntity::class, HabitEntity::class, CheckInEntity::class, ActivityEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackerDao(): TrackerDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "365d-local.db"
                ).build().also { INSTANCE = it }
            }
    }
}
