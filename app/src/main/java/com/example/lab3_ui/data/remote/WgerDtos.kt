package com.example.lab3_ui.data.remote

import com.google.gson.annotations.SerializedName

data class WgerPaginatedResponse<T>(
    @SerializedName("count") val count: Int = 0,
    @SerializedName("next") val next: String? = null,
    @SerializedName("previous") val previous: String? = null,
    @SerializedName("results") val results: List<T> = emptyList()
)

data class WgerCategoryDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String = ""
)

data class WgerMuscleDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String = "",
    @SerializedName("name_en") val nameEn: String? = null
) {
    fun displayName(): String {
        val english = nameEn?.trim().orEmpty()
        return english.ifEmpty { name.trim() }
    }
}

data class WgerEquipmentDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String = ""
)

data class WgerImageDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("image") val image: String? = null,
    @SerializedName("is_main") val isMain: Boolean = false
)

data class WgerTranslationDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("description_source") val descriptionSource: String? = null,
    @SerializedName("language") val language: Int = 0
)

data class WgerExerciseInfoDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("category") val category: WgerCategoryDto? = null,
    @SerializedName("muscles") val muscles: List<WgerMuscleDto> = emptyList(),
    @SerializedName("muscles_secondary") val musclesSecondary: List<WgerMuscleDto> = emptyList(),
    @SerializedName("equipment") val equipment: List<WgerEquipmentDto> = emptyList(),
    @SerializedName("images") val images: List<WgerImageDto> = emptyList(),
    @SerializedName("translations") val translations: List<WgerTranslationDto> = emptyList()
)
