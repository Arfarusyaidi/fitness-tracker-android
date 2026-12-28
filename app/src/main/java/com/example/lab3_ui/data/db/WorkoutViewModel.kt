package com.example.lab3_ui.data.db

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.lab3_ui.ActivityItem
import com.example.lab3_ui.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class WorkoutViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WorkoutRepository.getInstance(application)

    val allWorkoutsFlow: Flow<List<Workout>> = repository.roomWorkoutsFlow
    val allWorkouts: LiveData<List<Workout>> = repository.roomWorkoutsFlow.asLiveData()
    val activityItemsFlow: Flow<List<ActivityItem>> = repository.workoutsFlow
    val workoutCount: LiveData<Int> = repository.workoutCountFlow.asLiveData()

    fun insert(workout: Workout) = viewModelScope.launch {
        repository.addWorkout(workout)
    }

    fun update(workout: Workout) = viewModelScope.launch {
        repository.updateWorkout(workout)
    }

    fun delete(workout: Workout) = viewModelScope.launch {
        repository.deleteWorkout(workout)
    }

    fun deleteById(id: Int) = viewModelScope.launch {
        repository.deleteWorkoutById(id)
    }

    fun deleteAll() = viewModelScope.launch {
        repository.deleteAllWorkouts()
    }

    fun toggleFavorite(workoutId: Int) = viewModelScope.launch {
        repository.toggleFavorite(workoutId)
    }

    fun insertTestWorkout(type: String, duration: String, calories: Int) = viewModelScope.launch {
        repository.insertTestWorkout(type, duration, calories)
    }
}
