package com.example.lab3_ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.lab3_ui.data.db.Workout
import com.example.lab3_ui.databinding.DialogActivityDetailBinding
import com.example.lab3_ui.databinding.DialogAddWorkoutBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WorkoutSheetsHelper {

    fun showActivityDetailSheet(
        context: Context,
        layoutInflater: LayoutInflater,
        scope: CoroutineScope,
        repository: WorkoutRepository,
        item: ActivityItem,
        onSavedNewWorkout: (() -> Unit)? = null
    ) {
        val workout = item.rawWorkout ?: return
        val dialog = BottomSheetDialog(context, R.style.GarminBottomSheetDialogTheme)
        val binding = DialogActivityDetailBinding.inflate(layoutInflater)
        dialog.setContentView(binding.root)

        val sportStyle = WorkoutMetricsFormatter.sportStyleFor(workout.workoutType)
        val sportColor = ContextCompat.getColor(context, sportStyle.colorRes)
        binding.flDetailSportBadge.backgroundTintList = ColorStateList.valueOf(sportColor)
        binding.ivDetailSportIcon.setImageResource(sportStyle.iconRes)

        binding.tvDetailTitle.text = workout.workoutName
        binding.tvDetailSubtitle.text = "${workout.workoutType} • ${item.date}"

        var isFav = workout.isFavorite
        fun renderFavoriteIcon() {
            val tint = if (isFav) {
                ContextCompat.getColor(context, R.color.accent_gold)
            } else {
                ContextCompat.getColor(context, R.color.text_subtle)
            }
            binding.btnDetailFavorite.imageTintList = ColorStateList.valueOf(tint)
        }
        renderFavoriteIcon()

        binding.btnDetailFavorite.setOnClickListener {
            isFav = !isFav
            renderFavoriteIcon()
            scope.launch {
                repository.toggleFavorite(workout.workoutId)
            }
            val msg = if (isFav) "Pinned to Favorites" else "Removed from Favorites"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }

        val hrZone = WorkoutMetricsFormatter.classifyHeartRateZone(workout.averageHeartRate)
        if (hrZone != null) {
            binding.tvDetailHrZoneBadge.visibility = View.VISIBLE
            binding.tvDetailHrZoneBadge.text = hrZone.label
            binding.tvDetailHrZoneBadge.setTextColor(ContextCompat.getColor(context, hrZone.colorRes))
        } else {
            binding.tvDetailHrZoneBadge.visibility = View.GONE
        }

        binding.tvDetailDistance.text = WorkoutMetricsFormatter.formatCompactDistance(workout.distance, workout.distanceUnit)
        binding.tvDetailDuration.text = workout.duration
        binding.tvDetailPaceLabel.text = if (workout.workoutType.equals("Cycling", ignoreCase = true)) "AVG SPEED" else "AVG PACE"
        binding.tvDetailPace.text = WorkoutMetricsFormatter.formatPaceOrSpeed(workout)
        binding.tvDetailCalories.text = "${String.format(Locale.getDefault(), "%,d", workout.caloriesBurned)} kcal"
        binding.tvDetailHeartRate.text = if (workout.averageHeartRate != null && workout.averageHeartRate > 0) {
            "${workout.averageHeartRate} bpm"
        } else {
            "--"
        }

        if (!workout.notes.isNullOrBlank()) {
            binding.layoutDetailNotes.visibility = View.VISIBLE
            binding.tvDetailNotes.text = workout.notes
        } else {
            binding.layoutDetailNotes.visibility = View.GONE
        }

        binding.btnDetailEdit.setOnClickListener {
            dialog.dismiss()
            showWorkoutFormSheet(
                context = context,
                layoutInflater = layoutInflater,
                scope = scope,
                repository = repository,
                workoutToEdit = workout.copy(isFavorite = isFav),
                onSaved = onSavedNewWorkout
            )
        }

        binding.btnDetailDelete.setOnClickListener {
            MaterialAlertDialogBuilder(context)
                .setTitle("Delete Activity")
                .setMessage("Remove '${workout.workoutName}' from your activity history?")
                .setPositiveButton("Delete") { _, _ ->
                    scope.launch {
                        repository.deleteWorkout(workout)
                    }
                    Toast.makeText(context, "Activity deleted", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        dialog.show()
    }

    fun showWorkoutFormSheet(
        context: Context,
        layoutInflater: LayoutInflater,
        scope: CoroutineScope,
        repository: WorkoutRepository,
        workoutToEdit: Workout?,
        customDateLabel: String? = null,
        customCreatedAt: Long? = null,
        onSaved: (() -> Unit)? = null
    ) {
        val dialog = BottomSheetDialog(context, R.style.GarminBottomSheetDialogTheme)
        val dialogBinding = DialogAddWorkoutBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)

        val isEditMode = workoutToEdit != null
        if (isEditMode) {
            dialogBinding.tvDialogTitle.text = "Edit Activity"
            dialogBinding.tvDialogSubtitle.text = "Update metrics for this workout"
            dialogBinding.btnSaveWorkout.text = "Update Activity"
        } else {
            dialogBinding.tvDialogTitle.text = "Record Activity"
            dialogBinding.tvDialogSubtitle.text = "Add a manual workout to your Garmin Connect history"
            dialogBinding.btnSaveWorkout.text = "Save Activity"
        }

        val activityTypes = arrayOf("Running", "Cycling", "Swimming", "Trail Run", "Walking", "Hiking")
        val typeAdapter = ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, activityTypes)
        dialogBinding.spinnerActivityType.setAdapter(typeAdapter)

        val distanceUnits = arrayOf("MILES", "KM", "METERS")
        val unitAdapter = ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, distanceUnits)
        dialogBinding.spinnerDistanceUnit.setAdapter(unitAdapter)

        if (workoutToEdit != null) {
            dialogBinding.etWorkoutName.setText(workoutToEdit.workoutName)
            dialogBinding.spinnerActivityType.setText(workoutToEdit.workoutType, false)
            dialogBinding.etDistance.setText(workoutToEdit.distance.toString())
            dialogBinding.spinnerDistanceUnit.setText(workoutToEdit.distanceUnit, false)
            dialogBinding.etDuration.setText(workoutToEdit.duration)
            dialogBinding.etCalories.setText(workoutToEdit.caloriesBurned.toString())
            if (workoutToEdit.averageHeartRate != null && workoutToEdit.averageHeartRate > 0) {
                dialogBinding.etHeartRate.setText(workoutToEdit.averageHeartRate.toString())
            }
            if (!workoutToEdit.notes.isNullOrEmpty()) {
                dialogBinding.etNotes.setText(workoutToEdit.notes)
            }
        } else {
            dialogBinding.etWorkoutName.setText("Morning Running")
        }

        dialogBinding.btnSaveWorkout.setOnClickListener {
            val name = dialogBinding.etWorkoutName.text.toString().trim()
            val type = dialogBinding.spinnerActivityType.text.toString().ifEmpty { "Running" }
            val rawDistance = dialogBinding.etDistance.text.toString().trim()
            val unit = dialogBinding.spinnerDistanceUnit.text.toString().ifEmpty { "MILES" }
            val duration = dialogBinding.etDuration.text.toString().trim()
            val rawCalories = dialogBinding.etCalories.text.toString().trim()
            val rawHeartRate = dialogBinding.etHeartRate.text.toString().trim()
            val notes = dialogBinding.etNotes.text.toString().trim()

            var isValid = true

            if (name.isEmpty()) {
                dialogBinding.inputNameLayout.error = "Activity name cannot be empty"
                isValid = false
            } else {
                dialogBinding.inputNameLayout.error = null
            }

            val distance = rawDistance.toDoubleOrNull()
            if (distance == null || distance < 0) {
                dialogBinding.inputDistanceLayout.error = "Enter a valid positive distance"
                isValid = false
            } else {
                dialogBinding.inputDistanceLayout.error = null
            }

            if (duration.isEmpty()) {
                dialogBinding.inputDurationLayout.error = "Duration cannot be empty"
                isValid = false
            } else {
                dialogBinding.inputDurationLayout.error = null
            }

            val calories = rawCalories.toIntOrNull()
            if (calories == null || calories < 0) {
                dialogBinding.inputCaloriesLayout.error = "Enter valid calories burned"
                isValid = false
            } else {
                dialogBinding.inputCaloriesLayout.error = null
            }

            val heartRate = rawHeartRate.toIntOrNull()

            if (!isValid) {
                Toast.makeText(context, "Please fix highlighted fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val now = customCreatedAt ?: System.currentTimeMillis()
            val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(now))

            if (workoutToEdit != null) {
                val updatedWorkout = workoutToEdit.copy(
                    workoutName = name,
                    workoutType = type,
                    distance = distance!!,
                    distanceUnit = unit,
                    duration = duration,
                    caloriesBurned = calories!!,
                    averageHeartRate = heartRate,
                    notes = notes.ifEmpty { null }
                )
                scope.launch {
                    repository.updateWorkout(updatedWorkout)
                    onSaved?.invoke()
                }
                Toast.makeText(context, "Updated '$name'", Toast.LENGTH_SHORT).show()
            } else {
                val newWorkout = Workout(
                    workoutName = name,
                    workoutType = type,
                    distance = distance!!,
                    distanceUnit = unit,
                    duration = duration,
                    caloriesBurned = calories!!,
                    averageHeartRate = heartRate,
                    workoutDate = customDateLabel ?: "Today",
                    workoutTime = timeStr,
                    notes = notes.ifEmpty { null },
                    isFavorite = false,
                    createdAt = now
                )
                scope.launch {
                    repository.addWorkout(newWorkout)
                    onSaved?.invoke()
                }
                Toast.makeText(context, "Saved '$name'", Toast.LENGTH_SHORT).show()
            }

            dialog.dismiss()
        }

        dialog.show()
    }
}
