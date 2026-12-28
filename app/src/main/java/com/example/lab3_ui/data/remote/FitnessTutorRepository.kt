package com.example.lab3_ui.data.remote

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FitnessTutorRepository(
    private val apiService: WgerApiService,
    private val cachePrefs: SharedPreferences? = null,
    private val gson: Gson = Gson()
) {

    suspend fun fetchCategories(): Pair<List<ExerciseCategory>, TutorDataSource> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getCategories()
            val categories = response.results
                .filter { it.name.isNotBlank() }
                .map { ExerciseCategory(id = it.id, name = it.name.trim()) }
                .sortedBy { it.name }

            if (categories.isNotEmpty()) {
                saveCategoriesCache(categories)
                return@withContext categories to TutorDataSource.LIVE_API
            }
        } catch (_: Exception) {
            // Fall through to cache or starter categories
        }

        val cached = loadCategoriesCache()
        if (cached.isNotEmpty()) {
            cached to TutorDataSource.CACHED
        } else {
            FitnessTutorParser.defaultOfflineCategories() to TutorDataSource.OFFLINE_FALLBACK
        }
    }

    suspend fun fetchExercises(
        categoryId: Int? = null,
        offset: Int = 0,
        limit: Int = PAGE_SIZE
    ): ExercisePageResult = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getExercises(
                language = FitnessTutorParser.ENGLISH_LANGUAGE_ID,
                limit = limit,
                offset = offset,
                categoryId = categoryId
            )

            val mapped = response.results
                .mapNotNull { FitnessTutorParser.toDomain(it) }
                .sortedByDescending { it.imageUrl != null }

            val hasNext = !response.next.isNullOrBlank() && response.results.isNotEmpty()
            val nextOffset = offset + response.results.size

            if (offset == 0 && mapped.isNotEmpty()) {
                saveExercisesCache(categoryId, mapped)
            }

            return@withContext ExercisePageResult(
                exercises = mapped,
                hasNextPage = hasNext,
                nextOffset = nextOffset,
                source = TutorDataSource.LIVE_API
            )
        } catch (e: Exception) {
            val reason = e.localizedMessage?.take(90) ?: "Unable to reach wger.de"
            if (offset == 0) {
                val cached = loadExercisesCache(categoryId)
                if (cached.isNotEmpty()) {
                    return@withContext ExercisePageResult(
                        exercises = cached,
                        hasNextPage = false,
                        nextOffset = cached.size,
                        source = TutorDataSource.CACHED,
                        warningMessage = "Offline mode — showing cached exercises ($reason)"
                    )
                }

                val fallback = FitnessTutorParser.defaultOfflineGuides().let { all ->
                    if (categoryId == null) all else all.filter { it.categoryId == categoryId }.ifEmpty { all }
                }
                return@withContext ExercisePageResult(
                    exercises = fallback,
                    hasNextPage = false,
                    nextOffset = fallback.size,
                    source = TutorDataSource.OFFLINE_FALLBACK,
                    warningMessage = "Network unavailable — showing starter guide ($reason)"
                )
            }

            return@withContext ExercisePageResult(
                exercises = emptyList(),
                hasNextPage = false,
                nextOffset = offset,
                source = TutorDataSource.CACHED,
                warningMessage = "Could not load more exercises: $reason"
            )
        }
    }

    private fun saveCategoriesCache(categories: List<ExerciseCategory>) {
        cachePrefs?.edit()?.putString(KEY_CATEGORIES_JSON, gson.toJson(categories))?.apply()
    }

    private fun loadCategoriesCache(): List<ExerciseCategory> {
        val json = cachePrefs?.getString(KEY_CATEGORIES_JSON, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ExerciseCategory>>() {}.type
            gson.fromJson<List<ExerciseCategory>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveExercisesCache(categoryId: Int?, guides: List<ExerciseGuide>) {
        val key = exercisesCacheKey(categoryId)
        cachePrefs?.edit()?.putString(key, gson.toJson(guides))?.apply()
    }

    private fun loadExercisesCache(categoryId: Int?): List<ExerciseGuide> {
        val key = exercisesCacheKey(categoryId)
        val json = cachePrefs?.getString(key, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ExerciseGuide>>() {}.type
            gson.fromJson<List<ExerciseGuide>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun exercisesCacheKey(categoryId: Int?): String =
        if (categoryId == null) "KEY_EXERCISES_ALL" else "KEY_EXERCISES_CAT_$categoryId"

    companion object {
        const val PAGE_SIZE = 25
        private const val CACHE_PREFS_NAME = "GarminTutorCachePrefs"
        private const val KEY_CATEGORIES_JSON = "KEY_CATEGORIES_JSON"

        @Volatile
        private var INSTANCE: FitnessTutorRepository? = null

        fun getInstance(context: Context): FitnessTutorRepository {
            return INSTANCE ?: synchronized(this) {
                val prefs = context.applicationContext.getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)
                INSTANCE ?: FitnessTutorRepository(RetrofitClient.wgerApiService, prefs).also {
                    INSTANCE = it
                }
            }
        }
    }
}
