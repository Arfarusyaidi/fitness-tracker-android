package com.example.lab3_ui

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import com.example.lab3_ui.data.db.AppDatabase
import com.example.lab3_ui.data.db.Workout
import com.example.lab3_ui.data.db.WorkoutDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SyncData(
    val stepCount: Int = 14242,
    val heartRate: Int = 88,
    val lastSyncedTime: String = "Just now",
    val isSyncing: Boolean = false
)

class WorkoutRepository private constructor(context: Context) {

    private val workoutDao: WorkoutDao = AppDatabase.getDatabase(context).workoutDao()
    private val sharedPreferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val syncMutex = Mutex()

    val roomWorkoutsFlow: Flow<List<Workout>> = workoutDao.getAllWorkoutsFlow()
    val workoutsFlow: Flow<List<ActivityItem>> = roomWorkoutsFlow.map { list ->
        list.map { it.toActivityItem() }
    }
    val workoutCountFlow: Flow<Int> = workoutDao.getWorkoutCountFlow()

    private val _syncDataFlow = MutableStateFlow(SyncData())
    val syncDataFlow: StateFlow<SyncData> = _syncDataFlow.asStateFlow()

    init {
        loadSyncDataFromPrefs()
        seedInitialWorkoutsIfEmpty()
    }

    private fun loadSyncDataFromPrefs() {
        val steps = sharedPreferences.getInt(KEY_STEPS, 14242)
        val heartRate = sharedPreferences.getInt(KEY_HEART_RATE, 88)
        val lastSynced = sharedPreferences.getString(KEY_LAST_SYNCED, "Last synced: Just now") ?: "Last synced: Just now"
        _syncDataFlow.value = SyncData(steps, heartRate, lastSynced, false)
    }

    private fun seedInitialWorkoutsIfEmpty() {
        CoroutineScope(Dispatchers.IO).launch {
            if (workoutDao.getWorkoutCountSync() == 0) {
                val now = System.currentTimeMillis()
                val defaultWorkouts = listOf(
                    Workout(
                        workoutName = "Morning Running",
                        workoutType = "Running",
                        distance = 6.2,
                        distanceUnit = "MILES",
                        duration = "48:15",
                        caloriesBurned = 520,
                        averageHeartRate = 145,
                        workoutDate = "Today",
                        workoutTime = "7:30 AM",
                        notes = "Easy morning run around the park",
                        isFavorite = true,
                        createdAt = now - 3600000
                    ),
                    Workout(
                        workoutName = "Evening Cycling",
                        workoutType = "Cycling",
                        distance = 18.5,
                        distanceUnit = "MILES",
                        duration = "1:02:10",
                        caloriesBurned = 680,
                        averageHeartRate = 138,
                        workoutDate = "Yesterday",
                        workoutTime = "5:45 PM",
                        notes = "Tempo ride on paved trail",
                        isFavorite = false,
                        createdAt = now - 86400000
                    ),
                    Workout(
                        workoutName = "Mountain Trail Run",
                        workoutType = "Trail Run",
                        distance = 4.1,
                        distanceUnit = "MILES",
                        duration = "36:40",
                        caloriesBurned = 410,
                        averageHeartRate = 152,
                        workoutDate = "2 days ago",
                        workoutTime = "8:15 AM",
                        notes = "Uphill climb with high HR",
                        isFavorite = false,
                        createdAt = now - 172800000
                    ),
                    Workout(
                        workoutName = "Pool Swimming",
                        workoutType = "Swimming",
                        distance = 1.8,
                        distanceUnit = "KM",
                        duration = "42:00",
                        caloriesBurned = 390,
                        averageHeartRate = 128,
                        workoutDate = "3 days ago",
                        workoutTime = "6:30 PM",
                        notes = "Freestyle laps",
                        isFavorite = false,
                        createdAt = now - 259200000
                    )
                )
                workoutDao.insertAll(defaultWorkouts)
            }
        }
    }

    suspend fun addWorkout(workout: Workout): Long = withContext(Dispatchers.IO) {
        workoutDao.insert(workout)
    }

    suspend fun updateWorkout(workout: Workout) = withContext(Dispatchers.IO) {
        workoutDao.update(workout)
    }

    suspend fun deleteWorkout(workout: Workout) = withContext(Dispatchers.IO) {
        workoutDao.delete(workout)
    }

    suspend fun deleteWorkoutById(id: Int) = withContext(Dispatchers.IO) {
        workoutDao.deleteById(id)
    }

    suspend fun deleteAllWorkouts() = withContext(Dispatchers.IO) {
        workoutDao.deleteAll()
    }

    suspend fun getWorkoutById(id: Int): Workout? = withContext(Dispatchers.IO) {
        workoutDao.getWorkoutById(id)
    }

    suspend fun toggleFavorite(workoutId: Int) = withContext(Dispatchers.IO) {
        val existing = workoutDao.getWorkoutById(workoutId)
        if (existing != null) {
            val updated = existing.copy(isFavorite = !existing.isFavorite)
            workoutDao.update(updated)
        }
    }

    suspend fun insertTestWorkout(type: String, duration: String, calories: Int): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(now))
        val workout = Workout(
            workoutName = "$type Test Workout",
            workoutType = type,
            distance = 3.5,
            distanceUnit = "MILES",
            duration = duration,
            caloriesBurned = calories,
            averageHeartRate = (120..160).random(),
            workoutDate = "Today",
            workoutTime = timeStr,
            notes = "Test entry saved to Room Database",
            isFavorite = false,
            createdAt = now
        )
        workoutDao.insert(workout)
    }

    suspend fun performSync(): SyncResult = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            _syncDataFlow.value = _syncDataFlow.value.copy(isSyncing = true)

            try {
                delay(1200)

                val newSteps = _syncDataFlow.value.stepCount + 150
                val newHeartRate = (65..145).random()
                val timeStamp = SimpleDateFormat("h:mm:ss a", Locale.getDefault()).format(Date())
                val formattedSync = "Last synced: $timeStamp"

                val newSyncData = SyncData(
                    stepCount = newSteps,
                    heartRate = newHeartRate,
                    lastSyncedTime = formattedSync,
                    isSyncing = false
                )
                _syncDataFlow.value = newSyncData

                sharedPreferences.edit()
                    .putInt(KEY_STEPS, newSteps)
                    .putInt(KEY_HEART_RATE, newHeartRate)
                    .putString(KEY_LAST_SYNCED, formattedSync)
                    .apply()

                SyncResult(newSteps, newHeartRate, timeStamp)
            } catch (e: Exception) {
                _syncDataFlow.value = _syncDataFlow.value.copy(isSyncing = false)
                throw e
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "GarminDataPrefs"
        private const val KEY_STEPS = "KEY_STEP_COUNT"
        private const val KEY_HEART_RATE = "KEY_HEART_RATE"
        private const val KEY_LAST_SYNCED = "KEY_LAST_SYNCED"

        @Volatile
        private var INSTANCE: WorkoutRepository? = null

        fun getInstance(context: Context): WorkoutRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: WorkoutRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}

fun Workout.toActivityItem(): ActivityItem {
    val accentColor = when (workoutType.lowercase()) {
        "cycling" -> Color.parseColor("#1E88E5")
        "swimming" -> Color.parseColor("#009688")
        "trail run" -> Color.parseColor("#FF9800")
        "walking" -> Color.parseColor("#4CAF50")
        else -> Color.parseColor("#EB5204")
    }
    val mainStatText = if (distanceUnit.equals("METERS", ignoreCase = true)) {
        "${distance.toInt()} $distanceUnit"
    } else {
        "$distance $distanceUnit"
    }
    val hrString = if (averageHeartRate != null && averageHeartRate > 0) " | $averageHeartRate bpm" else ""
    val metricsText = "$duration | $caloriesBurned kcal$hrString"

    val dateText = if (workoutDate.isNotBlank() && workoutTime.isNotBlank()) {
        "$workoutDate, $workoutTime"
    } else if (workoutDate.isNotBlank()) {
        workoutDate
    } else {
        "Recorded"
    }
    return ActivityItem(
        id = workoutId.toString(),
        title = workoutName,
        activityType = workoutType,
        mainStat = mainStatText,
        metrics = metricsText,
        date = dateText,
        accentColor = accentColor,
        isFavorite = isFavorite,
        timestamp = createdAt,
        rawWorkout = this
    )
}

data class SyncResult(
    val steps: Int,
    val heartRate: Int,
    val timestamp: String
)
