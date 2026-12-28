package com.example.lab3_ui.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit service interface for the public wger Workout Manager REST API v2.
 * Base URL: https://wger.de/api/v2/
 */
interface WgerApiService {

    @GET("exercisecategory/")
    suspend fun getCategories(
        @Query("format") format: String = "json"
    ): WgerPaginatedResponse<WgerCategoryDto>

    @GET("exerciseinfo/")
    suspend fun getExercises(
        @Query("format") format: String = "json",
        @Query("language") language: Int = 2,
        @Query("limit") limit: Int = 25,
        @Query("offset") offset: Int = 0,
        @Query("category") categoryId: Int? = null
    ): WgerPaginatedResponse<WgerExerciseInfoDto>
}
