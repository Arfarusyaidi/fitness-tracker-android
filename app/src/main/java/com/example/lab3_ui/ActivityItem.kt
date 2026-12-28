package com.example.lab3_ui

import androidx.annotation.ColorInt
import com.example.lab3_ui.data.db.Workout

data class ActivityItem(
    val id: String,
    val title: String,
    val activityType: String = "Running",
    val mainStat: String,
    val metrics: String,
    val date: String,
    @param:ColorInt val accentColor: Int,
    val isFavorite: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val rawWorkout: Workout? = null
)
