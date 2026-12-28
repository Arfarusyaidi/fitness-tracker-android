package com.example.lab3_ui.ui.coach

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lab3_ui.data.remote.ExerciseCategory
import com.example.lab3_ui.data.remote.ExerciseGuide
import com.example.lab3_ui.data.remote.FitnessTutorRepository
import com.example.lab3_ui.data.remote.TutorDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class CoachUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val categories: List<ExerciseCategory> = emptyList(),
    val selectedCategoryId: Int? = null,
    val searchQuery: String = "",
    val allLoadedExercises: List<ExerciseGuide> = emptyList(),
    val visibleExercises: List<ExerciseGuide> = emptyList(),
    val hasNextPage: Boolean = false,
    val nextOffset: Int = 0,
    val dataSource: TutorDataSource = TutorDataSource.LIVE_API,
    val warningMessage: String? = null
)

class CoachViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FitnessTutorRepository.getInstance(application)

    private val _uiState = MutableStateFlow(CoachUiState())
    val uiState: StateFlow<CoachUiState> = _uiState.asStateFlow()

    init {
        loadInitial()
    }

    fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, warningMessage = null) }
            val (categories, _) = repository.fetchCategories()
            _uiState.update { it.copy(categories = categories) }
            fetchFirstPage(_uiState.value.selectedCategoryId)
        }
    }

    fun selectCategory(categoryId: Int?) {
        if (_uiState.value.selectedCategoryId == categoryId && _uiState.value.allLoadedExercises.isNotEmpty()) {
            return
        }
        _uiState.update {
            it.copy(
                selectedCategoryId = categoryId,
                isLoading = true,
                warningMessage = null,
                allLoadedExercises = emptyList(),
                visibleExercises = emptyList(),
                nextOffset = 0,
                hasNextPage = false
            )
        }
        viewModelScope.launch {
            fetchFirstPage(categoryId)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, warningMessage = null) }
            val (categories, _) = repository.fetchCategories()
            _uiState.update { it.copy(categories = categories) }
            fetchFirstPage(_uiState.value.selectedCategoryId)
        }
    }

    fun loadMore() {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasNextPage) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true, warningMessage = null) }
            val page = repository.fetchExercises(
                categoryId = current.selectedCategoryId,
                offset = current.nextOffset
            )
            _uiState.update { state ->
                val merged = (state.allLoadedExercises + page.exercises).distinctBy { it.id }
                state.copy(
                    isLoadingMore = false,
                    allLoadedExercises = merged,
                    visibleExercises = filterByQuery(merged, state.searchQuery),
                    hasNextPage = page.hasNextPage,
                    nextOffset = page.nextOffset,
                    dataSource = page.source,
                    warningMessage = page.warningMessage
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                visibleExercises = filterByQuery(state.allLoadedExercises, query)
            )
        }
    }

    private suspend fun fetchFirstPage(categoryId: Int?) {
        val page = repository.fetchExercises(categoryId = categoryId, offset = 0)
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                isLoadingMore = false,
                allLoadedExercises = page.exercises,
                visibleExercises = filterByQuery(page.exercises, state.searchQuery),
                hasNextPage = page.hasNextPage,
                nextOffset = page.nextOffset,
                dataSource = page.source,
                warningMessage = page.warningMessage
            )
        }
    }

    private fun filterByQuery(list: List<ExerciseGuide>, rawQuery: String): List<ExerciseGuide> {
        val q = rawQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) return list
        return list.filter { guide ->
            guide.name.lowercase(Locale.getDefault()).contains(q) ||
                guide.categoryName.lowercase(Locale.getDefault()).contains(q) ||
                guide.primaryMuscles.any { it.lowercase(Locale.getDefault()).contains(q) } ||
                guide.equipment.any { it.lowercase(Locale.getDefault()).contains(q) }
        }
    }
}
