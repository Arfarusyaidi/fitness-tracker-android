package com.example.lab3_ui

import com.example.lab3_ui.data.remote.FitnessTutorParser
import com.example.lab3_ui.data.remote.FitnessTutorRepository
import com.example.lab3_ui.data.remote.TutorDataSource
import com.example.lab3_ui.data.remote.WgerApiService
import com.example.lab3_ui.data.remote.WgerCategoryDto
import com.example.lab3_ui.data.remote.WgerEquipmentDto
import com.example.lab3_ui.data.remote.WgerExerciseInfoDto
import com.example.lab3_ui.data.remote.WgerImageDto
import com.example.lab3_ui.data.remote.WgerMuscleDto
import com.example.lab3_ui.data.remote.WgerPaginatedResponse
import com.example.lab3_ui.data.remote.WgerTranslationDto
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class FitnessTutorTest {

    @Test
    fun parser_selectsEnglishTranslationAndCleansHtmlSteps() {
        val dto = WgerExerciseInfoDto(
            id = 42,
            category = WgerCategoryDto(id = 11, name = "Chest"),
            muscles = listOf(WgerMuscleDto(id = 4, name = "Pectoralis major", nameEn = "Chest")),
            musclesSecondary = listOf(WgerMuscleDto(id = 5, name = "Triceps brachii", nameEn = "Triceps")),
            equipment = listOf(WgerEquipmentDto(id = 1, name = "Barbell")),
            images = listOf(WgerImageDto(id = 1, image = "https://wger.de/media/exercise-images/42/bench.png", isMain = true)),
            translations = listOf(
                WgerTranslationDto(id = 1, language = 7, name = "Bankdruecken", description = "<p>Deutsch</p>"),
                WgerTranslationDto(
                    id = 2,
                    language = 2,
                    name = "Barbell Bench Press",
                    description = "<p>1. Lie flat on the bench &amp; plant your feet.</p><p>2. Lower bar smoothly to mid-chest.</p><p>3. Press up cleanly to lockout.</p>"
                )
            )
        )

        val guide = FitnessTutorParser.toDomain(dto)
        assertNotNull(guide)
        assertEquals("Barbell Bench Press", guide!!.name)
        assertEquals("Chest", guide.categoryName)
        assertEquals(listOf("Chest"), guide.primaryMuscles)
        assertEquals(listOf("Triceps"), guide.secondaryMuscles)
        assertEquals(listOf("Barbell"), guide.equipment)
        assertEquals("https://wger.de/media/exercise-images/42/bench.png", guide.imageUrl)
        assertEquals(3, guide.coachingSteps.size)
        assertEquals("Lie flat on the bench & plant your feet.", guide.coachingSteps[0])
    }

    @Test
    fun repository_fetchesLiveCategoriesAndPaginatedExercises() = runBlocking {
        var capturedCategory: Int? = null
        var capturedOffset = -1

        val fakeApi = object : WgerApiService {
            override suspend fun getCategories(format: String): WgerPaginatedResponse<WgerCategoryDto> {
                return WgerPaginatedResponse(
                    count = 2,
                    results = listOf(
                        WgerCategoryDto(11, "Chest"),
                        WgerCategoryDto(9, "Legs")
                    )
                )
            }

            override suspend fun getExercises(
                format: String,
                language: Int,
                limit: Int,
                offset: Int,
                categoryId: Int?
            ): WgerPaginatedResponse<WgerExerciseInfoDto> {
                capturedCategory = categoryId
                capturedOffset = offset
                return WgerPaginatedResponse(
                    count = 50,
                    next = "https://wger.de/api/v2/exerciseinfo/?offset=25",
                    results = listOf(
                        WgerExerciseInfoDto(
                            id = 101,
                            category = WgerCategoryDto(9, "Legs"),
                            translations = listOf(
                                WgerTranslationDto(
                                    id = 1,
                                    language = 2,
                                    name = "Goblet Squat",
                                    descriptionSource = "Hold dumbbell at chest. Squat below parallel. Stand tall."
                                )
                            )
                        )
                    )
                )
            }
        }

        val repo = FitnessTutorRepository(fakeApi)
        val (categories, catSource) = repo.fetchCategories()
        assertEquals(TutorDataSource.LIVE_API, catSource)
        assertEquals(listOf("Chest", "Legs"), categories.map { it.name })

        val page = repo.fetchExercises(categoryId = 9, offset = 0)
        assertEquals(9, capturedCategory)
        assertEquals(0, capturedOffset)
        assertEquals(TutorDataSource.LIVE_API, page.source)
        assertTrue(page.hasNextPage)
        assertEquals(1, page.nextOffset)
        assertEquals("Goblet Squat", page.exercises.first().name)
        assertEquals(3, page.exercises.first().coachingSteps.size)
    }

    @Test
    fun repository_fallsBackGracefullyWhenNetworkFails() = runBlocking {
        val failingApi = object : WgerApiService {
            override suspend fun getCategories(format: String): WgerPaginatedResponse<WgerCategoryDto> {
                throw IOException("No internet connection")
            }

            override suspend fun getExercises(
                format: String,
                language: Int,
                limit: Int,
                offset: Int,
                categoryId: Int?
            ): WgerPaginatedResponse<WgerExerciseInfoDto> {
                throw IOException("No internet connection")
            }
        }

        val repo = FitnessTutorRepository(failingApi)
        val (categories, catSource) = repo.fetchCategories()
        assertEquals(TutorDataSource.OFFLINE_FALLBACK, catSource)
        assertTrue(categories.isNotEmpty())

        val page = repo.fetchExercises(categoryId = null, offset = 0)
        assertEquals(TutorDataSource.OFFLINE_FALLBACK, page.source)
        assertFalse(page.hasNextPage)
        assertTrue(page.exercises.isNotEmpty())
        assertNotNull(page.warningMessage)
    }
}
