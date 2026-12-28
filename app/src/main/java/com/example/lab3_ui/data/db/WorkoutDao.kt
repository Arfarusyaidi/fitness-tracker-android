package com.example.lab3_ui.data.db

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(workout: Workout): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(workouts: List<Workout>)

    @Update
    suspend fun update(workout: Workout)

    @Delete
    suspend fun delete(workout: Workout)

    @Query("DELETE FROM workout_table WHERE workoutId = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT * FROM workout_table ORDER BY createdAt DESC")
    fun getAllWorkoutsFlow(): Flow<List<Workout>>

    @Query("SELECT * FROM workout_table ORDER BY createdAt DESC")
    fun getAllWorkoutsLiveData(): LiveData<List<Workout>>

    @Query("SELECT * FROM workout_table WHERE workoutId = :id LIMIT 1")
    suspend fun getWorkoutById(id: Int): Workout?

    @Query("SELECT COUNT(*) FROM workout_table")
    fun getWorkoutCountFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM workout_table")
    suspend fun getWorkoutCountSync(): Int

    @Query("DELETE FROM workout_table")
    suspend fun deleteAll()
}
