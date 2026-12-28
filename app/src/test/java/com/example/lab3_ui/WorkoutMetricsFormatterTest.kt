package com.example.lab3_ui

import com.example.lab3_ui.data.db.Workout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class WorkoutMetricsFormatterTest {

    @Test
    fun parseDurationSeconds_handlesStandardFormats() {
        assertEquals(2895, WorkoutMetricsFormatter.parseDurationSeconds("48:15"))
        assertEquals(3730, WorkoutMetricsFormatter.parseDurationSeconds("1:02:10"))
        assertEquals(2700, WorkoutMetricsFormatter.parseDurationSeconds("45 mins"))
        assertEquals(4500, WorkoutMetricsFormatter.parseDurationSeconds("1h 15m"))
        assertNull(WorkoutMetricsFormatter.parseDurationSeconds(""))
    }

    @Test
    fun formatPaceOrSpeed_calculatesRunningPaceAndCyclingSpeed() {
        val run = Workout(
            workoutName = "Morning Run",
            workoutType = "Running",
            distance = 6.2,
            distanceUnit = "MILES",
            duration = "48:15",
            caloriesBurned = 520,
            averageHeartRate = 145,
            workoutDate = "Today",
            workoutTime = "7:30 AM"
        )
        assertEquals("7:47 /mi", WorkoutMetricsFormatter.formatPaceOrSpeed(run))

        val ride = Workout(
            workoutName = "Evening Ride",
            workoutType = "Cycling",
            distance = 18.5,
            distanceUnit = "MILES",
            duration = "1:00:00",
            caloriesBurned = 680,
            averageHeartRate = 138,
            workoutDate = "Yesterday",
            workoutTime = "5:45 PM"
        )
        assertEquals("18.5 mph", WorkoutMetricsFormatter.formatPaceOrSpeed(ride))

        val swim = Workout(
            workoutName = "Pool Swim",
            workoutType = "Swimming",
            distance = 1.0,
            distanceUnit = "KM",
            duration = "20:00",
            caloriesBurned = 300,
            averageHeartRate = 128,
            workoutDate = "Today",
            workoutTime = "6:00 PM"
        )
        assertEquals("2:00 /100m", WorkoutMetricsFormatter.formatPaceOrSpeed(swim))
    }

    @Test
    fun classifyHeartRateZone_returnsExpectedZones() {
        assertEquals(1, WorkoutMetricsFormatter.classifyHeartRateZone(100)?.zoneNumber)
        assertEquals(2, WorkoutMetricsFormatter.classifyHeartRateZone(125)?.zoneNumber)
        assertEquals(3, WorkoutMetricsFormatter.classifyHeartRateZone(145)?.zoneNumber)
        assertEquals(4, WorkoutMetricsFormatter.classifyHeartRateZone(162)?.zoneNumber)
        assertEquals(5, WorkoutMetricsFormatter.classifyHeartRateZone(180)?.zoneNumber)
        assertNull(WorkoutMetricsFormatter.classifyHeartRateZone(null))
    }

    @Test
    fun computeTrainingSummary_aggregatesTotalsAndActiveDays() {
        val zone = ZoneOffset.UTC
        val wednesday = LocalDate.of(2026, 12, 16) // Wednesday (index 3)
        val tuesday = wednesday.minusDays(1)       // Tuesday (index 2)

        val w1 = Workout(
            workoutName = "Run",
            workoutType = "Running",
            distance = 5.0,
            distanceUnit = "MILES",
            duration = "40:00",
            caloriesBurned = 450,
            workoutDate = "Today",
            workoutTime = "7:00 AM",
            isFavorite = true,
            createdAt = wednesday.atStartOfDay(zone).toInstant().toEpochMilli()
        )
        val w2 = Workout(
            workoutName = "Swim",
            workoutType = "Swimming",
            distance = 1.0,
            distanceUnit = "KM",
            duration = "25:00",
            caloriesBurned = 300,
            workoutDate = "Yesterday",
            workoutTime = "6:00 PM",
            isFavorite = false,
            createdAt = tuesday.atStartOfDay(zone).toInstant().toEpochMilli()
        )

        val summary = WorkoutMetricsFormatter.computeTrainingSummary(listOf(w1, w2), today = wednesday, zoneId = zone)
        assertEquals(2, summary.workoutCount)
        assertEquals(750, summary.totalCalories)
        assertEquals(1, summary.favoriteCount)
        assertEquals(5.621371, summary.totalDistanceMiles, 0.01)
        assertTrue(summary.activeDaysOfWeek.contains(2))
        assertTrue(summary.activeDaysOfWeek.contains(3))
    }

    @Test
    fun initialsFor_extractsCleanAvatarLetters() {
        assertEquals("GA", WorkoutMetricsFormatter.initialsFor("Garmin Athlete"))
        assertEquals("AL", WorkoutMetricsFormatter.initialsFor("alex"))
        assertEquals("JD", WorkoutMetricsFormatter.initialsFor("john.doe"))
    }
}
