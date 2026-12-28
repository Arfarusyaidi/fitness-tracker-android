package com.example.lab3_ui

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import com.example.lab3_ui.data.db.Workout
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

data class SportStyle(
    @param:DrawableRes val iconRes: Int,
    @param:ColorRes val colorRes: Int,
    val label: String
)

data class HeartRateZone(
    val zoneNumber: Int,
    val label: String,
    @param:ColorRes val colorRes: Int
)

data class TrainingSummary(
    val workoutCount: Int,
    val totalCalories: Int,
    val totalDistanceMiles: Double,
    val favoriteCount: Int,
    val activeDaysOfWeek: Set<Int> // 0 = Sun .. 6 = Sat for current week
)

object WorkoutMetricsFormatter {

    const val DAILY_STEP_GOAL = 11_000

    fun sportStyleFor(workoutType: String): SportStyle {
        return when (workoutType.trim().lowercase(Locale.US)) {
            "cycling" -> SportStyle(R.drawable.ic_sport_bike, R.color.sport_cycling, "Cycling")
            "swimming" -> SportStyle(R.drawable.ic_sport_swim, R.color.sport_swimming, "Swimming")
            "trail run" -> SportStyle(R.drawable.ic_sport_hike, R.color.sport_trail, "Trail Run")
            "walking" -> SportStyle(R.drawable.ic_sport_walk, R.color.sport_walking, "Walking")
            "hiking" -> SportStyle(R.drawable.ic_sport_hike, R.color.sport_hiking, "Hiking")
            else -> SportStyle(R.drawable.ic_nav_activities, R.color.sport_running, "Running")
        }
    }

    /**
     * Parses duration strings such as "48:15", "1:02:10", "45 mins", or "1h 15m" into seconds.
     */
    fun parseDurationSeconds(duration: String): Int? {
        val cleaned = duration.trim().lowercase(Locale.US)
        if (cleaned.isEmpty()) return null

        // Format HH:MM:SS or MM:SS
        if (cleaned.contains(":")) {
            val parts = cleaned.split(":").mapNotNull { it.trim().toIntOrNull() }
            return when (parts.size) {
                2 -> parts[0] * 60 + parts[1]
                3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
                else -> null
            }?.takeIf { it > 0 }
        }

        // Format like "45 mins", "45 min", "45m", "1h 20m"
        val hourMatch = Regex("(\\d+)\\s*h").find(cleaned)
        val minMatch = Regex("(\\d+)\\s*m").find(cleaned)
        val secMatch = Regex("(\\d+)\\s*s").find(cleaned)
        if (hourMatch != null || minMatch != null || secMatch != null) {
            val h = hourMatch?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val m = minMatch?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val s = secMatch?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val total = h * 3600 + m * 60 + s
            return total.takeIf { it > 0 }
        }

        // Bare number treated as minutes
        val bareMinutes = cleaned.toDoubleOrNull()
        if (bareMinutes != null && bareMinutes > 0) {
            return (bareMinutes * 60).roundToInt()
        }

        return null
    }

    /**
     * Computes average pace (e.g. "7:47 /mi" or "2:20 /100m") or speed ("17.9 mph" for cycling).
     */
    fun formatPaceOrSpeed(workout: Workout): String {
        val seconds = parseDurationSeconds(workout.duration) ?: return "--"
        if (workout.distance <= 0.0) return "--"

        val unit = workout.distanceUnit.trim().uppercase(Locale.US)
        val type = workout.workoutType.trim().lowercase(Locale.US)

        if (type == "cycling") {
            val hours = seconds / 3600.0
            if (hours <= 0.0) return "--"
            val speed = when (unit) {
                "KM" -> workout.distance / hours
                "METERS" -> (workout.distance / 1000.0) / hours
                else -> workout.distance / hours
            }
            val suffix = if (unit == "KM" || unit == "METERS") "km/h" else "mph"
            return String.format(Locale.US, "%.1f %s", speed, suffix)
        }

        if (type == "swimming") {
            val totalMeters = when (unit) {
                "KM" -> workout.distance * 1000.0
                "MILES" -> workout.distance * 1609.34
                else -> workout.distance
            }
            if (totalMeters <= 0.0) return "--"
            val secPer100m = (seconds / (totalMeters / 100.0)).roundToInt()
            return String.format(Locale.US, "%d:%02d /100m", secPer100m / 60, secPer100m % 60)
        }

        val distanceInUnit = when (unit) {
            "METERS" -> workout.distance / 1000.0
            else -> workout.distance
        }
        if (distanceInUnit <= 0.0) return "--"
        val secPerUnit = (seconds / distanceInUnit).roundToInt()
        val unitSuffix = when (unit) {
            "KM", "METERS" -> "/km"
            else -> "/mi"
        }
        return String.format(Locale.US, "%d:%02d %s", secPerUnit / 60, secPerUnit % 60, unitSuffix)
    }

    fun classifyHeartRateZone(bpm: Int?): HeartRateZone? {
        if (bpm == null || bpm <= 0) return null
        return when {
            bpm < 115 -> HeartRateZone(1, "Zone 1 • Warm Up", R.color.text_subtle)
            bpm < 133 -> HeartRateZone(2, "Zone 2 • Easy", R.color.garmin_blue)
            bpm < 152 -> HeartRateZone(3, "Zone 3 • Aerobic", R.color.accent_green)
            bpm < 170 -> HeartRateZone(4, "Zone 4 • Threshold", R.color.accent_orange)
            else -> HeartRateZone(5, "Zone 5 • Maximum", R.color.accent_red)
        }
    }

    fun toMiles(distance: Double, unit: String): Double {
        return when (unit.trim().uppercase(Locale.US)) {
            "KM" -> distance * 0.621371
            "METERS" -> (distance / 1000.0) * 0.621371
            else -> distance
        }
    }

    fun formatCompactDistance(distance: Double, unit: String): String {
        return when (unit.trim().uppercase(Locale.US)) {
            "METERS" -> "${distance.roundToInt()} m"
            "KM" -> String.format(Locale.US, "%.1f km", distance)
            else -> String.format(Locale.US, "%.1f mi", distance)
        }
    }

    fun localDateFromEpoch(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
    }

    fun groupWorkoutsByDate(
        workouts: List<Workout>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Map<LocalDate, List<Workout>> {
        return workouts.groupBy { localDateFromEpoch(it.createdAt, zoneId) }
    }

    fun computeTrainingSummary(
        workouts: List<Workout>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TrainingSummary {
        // Sunday-based start of current week
        val daysSinceSunday = today.dayOfWeek.value % 7
        val weekStart = today.minusDays(daysSinceSunday.toLong())
        val weekEnd = weekStart.plusDays(6)

        val activeDays = mutableSetOf<Int>()
        var totalMiles = 0.0
        var totalCalories = 0
        var favorites = 0

        for (workout in workouts) {
            totalMiles += toMiles(workout.distance, workout.distanceUnit)
            totalCalories += workout.caloriesBurned
            if (workout.isFavorite) favorites++

            val date = localDateFromEpoch(workout.createdAt, zoneId)
            if (!date.isBefore(weekStart) && !date.isAfter(weekEnd)) {
                val dayIndex = date.dayOfWeek.value % 7 // Sun=0, Mon=1, ..., Sat=6
                activeDays.add(dayIndex)
            }
        }

        return TrainingSummary(
            workoutCount = workouts.size,
            totalCalories = totalCalories,
            totalDistanceMiles = totalMiles,
            favoriteCount = favorites,
            activeDaysOfWeek = activeDays
        )
    }

    fun initialsFor(username: String): String {
        val parts = username.trim().split(Regex("[\\s._-]+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "GA"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
            else -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.US)
        }
    }
}
