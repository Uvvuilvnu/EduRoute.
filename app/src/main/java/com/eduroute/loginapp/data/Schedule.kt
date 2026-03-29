package com.eduroute.loginapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

@Entity(tableName = "schedules")
@TypeConverters(Converters::class)
data class Schedule(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val subjectName: String,
    val hour: Int,
    val minute: Int,
    val daysOfWeek: List<String>,
    val roomNumber: String
)
