package com.example.lab3_ui.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_table")
data class Workout(
    @PrimaryKey(autoGenerate = true)
    val workoutId: Int = 0,
    val workoutName: String,
    val workoutType: String,
    val distance: Double,
    val distanceUnit: String = "MILES",
    val duration: String,
    val caloriesBurned: Int,
    val averageHeartRate: Int? = null,
    val workoutDate: String,
    val workoutTime: String,
    val notes: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
