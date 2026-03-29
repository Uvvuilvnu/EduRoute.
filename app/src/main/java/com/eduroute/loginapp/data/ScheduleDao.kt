package com.eduroute.loginapp.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(schedule: Schedule)

    @Update
    suspend fun update(schedule: Schedule)

    @Delete
    suspend fun delete(schedule: Schedule)

    @Query("SELECT * from schedules WHERE id = :id")
    fun getSchedule(id: Int): Flow<Schedule>

    @Query("SELECT * FROM schedules ORDER BY CASE WHEN daysOfWeek LIKE '%Sunday%' THEN 0 WHEN daysOfWeek LIKE '%Monday%' THEN 1 WHEN daysOfWeek LIKE '%Tuesday%' THEN 2 WHEN daysOfWeek LIKE '%Wednesday%' THEN 3 WHEN daysOfWeek LIKE '%Thursday%' THEN 4 WHEN daysOfWeek LIKE '%Friday%' THEN 5 WHEN daysOfWeek LIKE '%Saturday%' THEN 6 ELSE 7 END, hour ASC, minute ASC")
    fun getAllSchedules(): Flow<List<Schedule>>
}
