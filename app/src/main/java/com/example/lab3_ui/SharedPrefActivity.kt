package com.example.lab3_ui

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import com.example.lab3_ui.data.db.Workout
import com.example.lab3_ui.data.db.WorkoutViewModel
import com.example.lab3_ui.databinding.ActivitySharedPrefBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SharedPrefActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySharedPrefBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var workoutViewModel: WorkoutViewModel

    companion object {
        const val PREFS_NAME = "GarminUserPrefs"
        const val KEY_USERNAME = "KEY_USERNAME"
        const val KEY_IS_LOGGED_IN = "KEY_IS_LOGGED_IN"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivitySharedPrefBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            binding.topAppBar.setPadding(
                binding.topAppBar.paddingLeft,
                systemBars.top,
                binding.topAppBar.paddingRight,
                binding.topAppBar.paddingBottom
            )
            insets
        }

        binding.btnBack.setOnClickListener {
            finish()
        }

        // Section 1: SharedPreferences Session Management Setup
        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

        val savedUsername = sharedPreferences.getString(KEY_USERNAME, null)
        if (!savedUsername.isNullOrEmpty()) {
            binding.etName.setText(savedUsername)
            binding.tvResult.text = "Active Session: $savedUsername (Saved in SharedPreferences)"
        } else {
            binding.tvResult.text = getString(R.string.no_saved_user)
        }

        binding.btnSave.setOnClickListener {
            val username = binding.etName.text.toString().trim()
            if (username.isEmpty()) {
                binding.nameInputLayout.error = "Please enter a username"
                Toast.makeText(this, "Please enter a username", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            } else {
                binding.nameInputLayout.error = null
            }

            sharedPreferences.edit {
                putString(KEY_USERNAME, username)
                putBoolean(KEY_IS_LOGGED_IN, true)
            }

            binding.tvResult.text = "Active Session: $username (Saved in SharedPreferences)"
            Toast.makeText(this, "Saved session for $username!", Toast.LENGTH_SHORT).show()
        }

        binding.btnClear.setOnClickListener {
            sharedPreferences.edit {
                remove(KEY_USERNAME)
                remove(KEY_IS_LOGGED_IN)
            }

            binding.etName.setText("")
            binding.nameInputLayout.error = null
            binding.tvResult.text = "Session cleared. No user currently logged in."
            Toast.makeText(this, "Cleared saved login session!", Toast.LENGTH_SHORT).show()
        }

        // Section 2: Room Local Database (Workout Persistence & Testing)
        workoutViewModel = ViewModelProvider(this)[WorkoutViewModel::class.java]

        binding.btnSaveRoomWorkout.setOnClickListener {
            val type = binding.etRoomType.text.toString().trim()
            val duration = binding.etRoomDuration.text.toString().trim()
            val caloriesString = binding.etRoomCalories.text.toString().trim()
            val calories = caloriesString.toIntOrNull()

            var hasError = false
            if (type.isEmpty()) {
                binding.roomTypeInputLayout.error = "Please enter a workout type"
                hasError = true
            } else {
                binding.roomTypeInputLayout.error = null
            }

            if (duration.isEmpty()) {
                binding.roomDurationInputLayout.error = "Please enter duration"
                hasError = true
            } else {
                binding.roomDurationInputLayout.error = null
            }

            if (calories == null || calories < 0) {
                binding.roomCaloriesInputLayout.error = "Please enter valid calories"
                hasError = true
            } else {
                binding.roomCaloriesInputLayout.error = null
            }

            if (hasError || calories == null) {
                Toast.makeText(this, "Please fill all fields validly for Room DB", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val now = System.currentTimeMillis()
            val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(now))
            val workout = Workout(
                workoutName = "$type Test Workout",
                workoutType = type,
                distance = 3.5,
                distanceUnit = "MILES",
                duration = duration,
                caloriesBurned = calories,
                averageHeartRate = (120..155).random(),
                workoutDate = "Today",
                workoutTime = timeStr,
                notes = "Inserted via Data Storage Room Test Panel",
                isFavorite = false,
                createdAt = now
            )
            workoutViewModel.insert(workout)

            binding.etRoomType.text?.clear()
            binding.etRoomDuration.text?.clear()
            binding.etRoomCalories.text?.clear()
            Toast.makeText(this, "Test workout saved to Room Database!", Toast.LENGTH_SHORT).show()
        }

        binding.btnClearRoomDb.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Clear Room Database")
                .setMessage("Are you sure you want to delete all saved workout records from the Room SQLite database?")
                .setPositiveButton("Clear All") { _, _ ->
                    workoutViewModel.deleteAll()
                    Toast.makeText(this, "Cleared all records from Room Database", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Observe LiveData from Room ViewModel
        workoutViewModel.workoutCount.observe(this, Observer { count ->
            val total = count ?: 0
            binding.tvDbCountSummary.text = "Total Saved Workouts in Room: $total"
        })

        workoutViewModel.allWorkouts.observe(this, Observer { workouts ->
            if (workouts.isNullOrEmpty()) {
                binding.tvRoomResults.text = "No workouts currently stored in Room database."
            } else {
                val sb = StringBuilder()
                sb.append("Total Records: ${workouts.size}\n\n")
                for (workout in workouts) {
                    val hrText = if (workout.averageHeartRate != null && workout.averageHeartRate > 0) " | HR: ${workout.averageHeartRate} bpm" else ""
                    sb.append("• [ID ${workout.workoutId}] ${workout.workoutName} (${workout.workoutType})\n")
                    sb.append("  Distance: ${workout.distance} ${workout.distanceUnit} | Duration: ${workout.duration} | Calories: ${workout.caloriesBurned} kcal$hrText\n")
                    sb.append("  Date: ${workout.workoutDate}, ${workout.workoutTime}\n\n")
                }
                binding.tvRoomResults.text = sb.toString().trimEnd()
            }
        })
    }
}
