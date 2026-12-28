package com.example.lab3_ui.data.remote

import java.util.Locale

data class ExerciseCategory(
    val id: Int,
    val name: String
)

data class ExerciseGuide(
    val id: Int,
    val name: String,
    val categoryId: Int,
    val categoryName: String,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val equipment: List<String>,
    val coachingSteps: List<String>,
    val imageUrl: String?,
    val recommendedSets: String = "3 sets × 10-12 reps",
    val estimatedCalories: Int = 120
)

enum class TutorDataSource(val badgeLabel: String) {
    LIVE_API("Live • wger API"),
    CACHED("Cached Offline"),
    OFFLINE_FALLBACK("Offline Starter Guide")
}

data class ExercisePageResult(
    val exercises: List<ExerciseGuide>,
    val hasNextPage: Boolean,
    val nextOffset: Int,
    val source: TutorDataSource,
    val warningMessage: String? = null
)

object FitnessTutorParser {

    const val ENGLISH_LANGUAGE_ID = 2

    fun toDomain(dto: WgerExerciseInfoDto): ExerciseGuide? {
        val translation = dto.translations.firstOrNull {
            it.language == ENGLISH_LANGUAGE_ID && !it.name.isNullOrBlank()
        } ?: dto.translations.firstOrNull { !it.name.isNullOrBlank() } ?: return null

        val name = translation.name?.trim().orEmpty()
        if (name.isEmpty()) return null

        val rawText = translation.descriptionSource?.takeIf { it.isNotBlank() }
            ?: translation.description.orEmpty()
        val steps = parseCoachingSteps(rawText)

        val categoryId = dto.category?.id ?: 0
        val categoryName = dto.category?.name?.trim()?.takeIf { it.isNotEmpty() } ?: "General"

        val primaryMuscles = dto.muscles.mapNotNull { it.displayName().takeIf(String::isNotBlank) }.distinct()
        val secondaryMuscles = dto.musclesSecondary.mapNotNull { it.displayName().takeIf(String::isNotBlank) }.distinct()
        val equipment = dto.equipment.mapNotNull { it.name.trim().takeIf(String::isNotBlank) }.distinct()

        val mainImage = dto.images.firstOrNull { it.isMain && !it.image.isNullOrBlank() }?.image
            ?: dto.images.firstOrNull { !it.image.isNullOrBlank() }?.image

        val setsRecommendation = recommendedSetsFor(categoryName)
        val calories = estimatedCaloriesFor(categoryName)

        return ExerciseGuide(
            id = dto.id,
            name = name,
            categoryId = categoryId,
            categoryName = categoryName,
            primaryMuscles = primaryMuscles,
            secondaryMuscles = secondaryMuscles,
            equipment = equipment.ifEmpty { listOf("Bodyweight") },
            coachingSteps = steps,
            imageUrl = mainImage?.trim()?.takeIf { it.startsWith("http") },
            recommendedSets = setsRecommendation,
            estimatedCalories = calories
        )
    }

    /**
     * Strips HTML tags/entities and splits raw description into clean coaching steps.
     */
    fun parseCoachingSteps(rawDescription: String): List<String> {
        if (rawDescription.isBlank()) {
            return listOf("Focus on controlled form, steady breathing, and full range of motion.")
        }

        val withNewlines = rawDescription
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(p|li|div|h[1-6])>"), "\n")
            .replace(Regex("(?i)<li[^>]*>"), "\n")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")

        val lines = withNewlines
            .split("\n")
            .map { line ->
                line.replace(Regex("^\\s*(?:[-*•]|\\d+[.)])\\s*"), "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
            }
            .filter { it.length >= 4 }

        if (lines.size >= 2) {
            return lines.take(8)
        }

        val singleBlock = lines.firstOrNull().orEmpty()
        if (singleBlock.isBlank()) {
            return listOf("Focus on controlled form, steady breathing, and full range of motion.")
        }

        // Split long paragraph into concise coaching cues by sentence boundaries
        val sentences = singleBlock
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.length >= 6 }

        return if (sentences.isNotEmpty()) sentences.take(8) else listOf(singleBlock)
    }

    fun recommendedSetsFor(categoryName: String): String {
        return when (categoryName.lowercase(Locale.US)) {
            "cardio" -> "20-30 min • Zone 2-3"
            "abs" -> "3 sets × 15-20 reps"
            "calves" -> "3 sets × 15 reps"
            else -> "3 sets × 10-12 reps"
        }
    }

    fun estimatedCaloriesFor(categoryName: String): Int {
        return when (categoryName.lowercase(Locale.US)) {
            "cardio" -> 260
            "legs" -> 210
            "back" -> 185
            "chest" -> 170
            "shoulders" -> 145
            "arms" -> 130
            "abs" -> 125
            else -> 150
        }
    }

    /**
     * Maps a wger exercise category to a Workout activity type compatible with Room & WorkoutMetricsFormatter.
     */
    fun toWorkoutType(categoryName: String): String {
        return when (categoryName.lowercase(Locale.US)) {
            "cardio" -> "Running"
            "legs", "calves" -> "Trail Run"
            else -> "Walking"
        }
    }

    fun defaultOfflineCategories(): List<ExerciseCategory> = listOf(
        ExerciseCategory(10, "Abs"),
        ExerciseCategory(8, "Arms"),
        ExerciseCategory(12, "Back"),
        ExerciseCategory(15, "Cardio"),
        ExerciseCategory(11, "Chest"),
        ExerciseCategory(9, "Legs"),
        ExerciseCategory(13, "Shoulders")
    )

    fun defaultOfflineGuides(): List<ExerciseGuide> = listOf(
        ExerciseGuide(
            id = 9001,
            name = "Push-Ups",
            categoryId = 11,
            categoryName = "Chest",
            primaryMuscles = listOf("Pectoralis major"),
            secondaryMuscles = listOf("Triceps", "Anterior deltoid"),
            equipment = listOf("Bodyweight"),
            coachingSteps = listOf(
                "Start in a high plank with hands slightly wider than shoulder-width and core braced.",
                "Lower your chest smoothly toward the floor while keeping elbows at a 45-degree angle.",
                "Pause briefly just above the floor, then drive through your palms to lock out cleanly."
            ),
            imageUrl = null,
            recommendedSets = "3 sets × 12-15 reps",
            estimatedCalories = 140
        ),
        ExerciseGuide(
            id = 9002,
            name = "Bodyweight Squats",
            categoryId = 9,
            categoryName = "Legs",
            primaryMuscles = listOf("Quadriceps", "Gluteus maximus"),
            secondaryMuscles = listOf("Hamstrings", "Core"),
            equipment = listOf("Bodyweight"),
            coachingSteps = listOf(
                "Stand with feet shoulder-width apart and toes slightly turned out.",
                "Hinge at the hips and bend your knees to lower until thighs are parallel to the floor.",
                "Keep your chest proud and drive through your midfoot to return to standing."
            ),
            imageUrl = null,
            recommendedSets = "3 sets × 15 reps",
            estimatedCalories = 180
        ),
        ExerciseGuide(
            id = 9003,
            name = "Forearm Plank",
            categoryId = 10,
            categoryName = "Abs",
            primaryMuscles = listOf("Rectus abdominis"),
            secondaryMuscles = listOf("Obliques", "Shoulders"),
            equipment = listOf("Gym mat"),
            coachingSteps = listOf(
                "Place forearms directly under your shoulders and extend legs straight behind you.",
                "Engage your glutes and brace your core so your body forms a straight line head-to-heel.",
                "Hold steady with calm breathing for 45-60 seconds without letting your hips sag."
            ),
            imageUrl = null,
            recommendedSets = "3 sets × 45-60 sec",
            estimatedCalories = 110
        ),
        ExerciseGuide(
            id = 9004,
            name = "Dumbbell Bent-Over Row",
            categoryId = 12,
            categoryName = "Back",
            primaryMuscles = listOf("Latissimus dorsi", "Rhomboids"),
            secondaryMuscles = listOf("Biceps", "Rear deltoids"),
            equipment = listOf("Dumbbell"),
            coachingSteps = listOf(
                "Hinge forward roughly 45 degrees with a flat back and dumbbells hanging below shoulders.",
                "Pull weights toward your lower ribs by squeezing your shoulder blades together.",
                "Lower slowly under control without rounding your lower back."
            ),
            imageUrl = null,
            recommendedSets = "3 sets × 10-12 reps",
            estimatedCalories = 165
        ),
        ExerciseGuide(
            id = 9005,
            name = "Interval Tempo Run Drills",
            categoryId = 15,
            categoryName = "Cardio",
            primaryMuscles = listOf("Quadriceps", "Calves"),
            secondaryMuscles = listOf("Glutes", "Core"),
            equipment = listOf("None (Outdoor / Treadmill)"),
            coachingSteps = listOf(
                "Warm up with 5 minutes of easy Zone 2 jogging and dynamic leg swings.",
                "Run 4 rounds of 3 minutes at steady Zone 3-4 tempo pace with 90 seconds easy recovery.",
                "Cool down with 5 minutes of light walking to bring heart rate back to Zone 1."
            ),
            imageUrl = null,
            recommendedSets = "25 min • Zone 3-4",
            estimatedCalories = 290
        )
    )
}
