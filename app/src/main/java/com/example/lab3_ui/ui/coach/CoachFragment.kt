package com.example.lab3_ui.ui.coach

import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.example.lab3_ui.R
import com.example.lab3_ui.WorkoutRepository
import com.example.lab3_ui.data.db.Workout
import com.example.lab3_ui.data.remote.ExerciseCategory
import com.example.lab3_ui.data.remote.ExerciseGuide
import com.example.lab3_ui.data.remote.FitnessTutorParser
import com.example.lab3_ui.data.remote.TutorDataSource
import com.example.lab3_ui.databinding.DialogExerciseTutorDetailBinding
import com.example.lab3_ui.databinding.FragmentCoachBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CoachFragment : Fragment() {

    private var _binding: FragmentCoachBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: CoachViewModel
    private lateinit var workoutRepository: WorkoutRepository
    private lateinit var adapter: ExerciseGuideAdapter

    private var renderedCategoryIds: List<Int> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCoachBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(this)[CoachViewModel::class.java]
        workoutRepository = WorkoutRepository.getInstance(requireContext())

        ViewCompat.setOnApplyWindowInsetsListener(binding.appBarLayout) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.setPadding(v.paddingLeft, statusBars.top + 8, v.paddingRight, v.paddingBottom)
            insets
        }

        adapter = ExerciseGuideAdapter { guide ->
            showTutorDetailSheet(guide)
        }
        binding.rvExerciseGuides.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@CoachFragment.adapter
        }

        binding.etSearchCoach.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.updateSearchQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnRefreshCoach.setOnClickListener { viewModel.refresh() }
        binding.tvCoachRetry.setOnClickListener { viewModel.refresh() }
        binding.btnLoadMore.setOnClickListener { viewModel.loadMore() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderState(state)
                }
            }
        }
    }

    private fun renderState(state: CoachUiState) {
        val ctx = requireContext()

        // Data source badge
        binding.tvCoachSourceBadge.text = state.dataSource.badgeLabel
        val badgeColor = when (state.dataSource) {
            TutorDataSource.LIVE_API -> ContextCompat.getColor(ctx, R.color.accent_green)
            TutorDataSource.CACHED -> ContextCompat.getColor(ctx, R.color.garmin_blue)
            TutorDataSource.OFFLINE_FALLBACK -> ContextCompat.getColor(ctx, R.color.accent_orange)
        }
        binding.tvCoachSourceBadge.setTextColor(badgeColor)

        // Category chips (rebuilt only when category list changes)
        val newIds = state.categories.map { it.id }
        if (newIds != renderedCategoryIds && state.categories.isNotEmpty()) {
            renderedCategoryIds = newIds
            populateCategoryChips(state.categories, state.selectedCategoryId)
        }

        // Warning / offline banner
        if (!state.warningMessage.isNullOrBlank()) {
            binding.cardCoachWarning.visibility = View.VISIBLE
            binding.tvCoachWarning.text = state.warningMessage
        } else {
            binding.cardCoachWarning.visibility = View.GONE
        }

        // Loading / Content / Empty states
        if (state.isLoading) {
            binding.layoutCoachLoading.visibility = View.VISIBLE
            binding.scrollCoachContent.visibility = View.GONE
            binding.layoutCoachEmpty.visibility = View.GONE
            binding.tvCoachCount.text = "Fetching exercises..."
        } else {
            binding.layoutCoachLoading.visibility = View.GONE
            adapter.submitList(state.visibleExercises)

            val count = state.visibleExercises.size
            val word = if (count == 1) "Exercise Guide" else "Exercise Guides"
            binding.tvCoachCount.text = "$count $word"

            if (count == 0) {
                binding.scrollCoachContent.visibility = View.GONE
                binding.layoutCoachEmpty.visibility = View.VISIBLE
            } else {
                binding.scrollCoachContent.visibility = View.VISIBLE
                binding.layoutCoachEmpty.visibility = View.GONE
            }
        }

        // Pagination footer
        binding.progressLoadMore.visibility = if (state.isLoadingMore) View.VISIBLE else View.GONE
        binding.btnLoadMore.visibility =
            if (!state.isLoading && !state.isLoadingMore && state.hasNextPage && state.searchQuery.isBlank()) {
                View.VISIBLE
            } else {
                View.GONE
            }
    }

    private fun populateCategoryChips(categories: List<ExerciseCategory>, selectedCategoryId: Int?) {
        val group = binding.chipGroupCoachCategories
        group.setOnCheckedStateChangeListener(null)
        group.removeAllViews()

        val allChipId = View.generateViewId()
        val allChip = createGarminChip("All", allChipId).apply {
            tag = null
            isChecked = selectedCategoryId == null
        }
        group.addView(allChip)

        for (cat in categories) {
            val chipId = View.generateViewId()
            val chip = createGarminChip(cat.name, chipId).apply {
                tag = cat.id
                isChecked = selectedCategoryId == cat.id
            }
            group.addView(chip)
        }

        group.setOnCheckedStateChangeListener { chipGroup, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = chipGroup.findViewById<Chip>(checkedId)
            val categoryId = chip?.tag as? Int
            viewModel.selectCategory(categoryId)
        }
    }

    private fun createGarminChip(label: String, viewId: Int): Chip {
        val styledContext = android.view.ContextThemeWrapper(requireContext(), R.style.GarminFilterChip)
        return Chip(styledContext, null, 0).apply {
            id = viewId
            text = label
            isCheckable = true
            isCheckedIconVisible = false
            chipBackgroundColor = ContextCompat.getColorStateList(requireContext(), R.color.chip_bg_selector)
            setTextColor(ContextCompat.getColorStateList(requireContext(), R.color.chip_text_selector))
            chipStrokeColor = ContextCompat.getColorStateList(requireContext(), R.color.chip_stroke_selector)
            chipStrokeWidth = resources.displayMetrics.density
            shapeAppearanceModel = shapeAppearanceModel.toBuilder()
                .setAllCornerSizes(18f * resources.displayMetrics.density)
                .build()
        }
    }

    private fun showTutorDetailSheet(guide: ExerciseGuide) {
        val ctx = requireContext()
        val dialog = BottomSheetDialog(ctx, R.style.GarminBottomSheetDialogTheme)
        val sheet = DialogExerciseTutorDetailBinding.inflate(layoutInflater)
        dialog.setContentView(sheet.root)

        val equipSummary = guide.equipment.joinToString(", ")
        sheet.tvTutorCategoryPill.text = "${guide.categoryName.uppercase(Locale.US)} • ${equipSummary.uppercase(Locale.US)}"
        sheet.tvTutorTitle.text = guide.name
        sheet.tvTutorSets.text = guide.recommendedSets
        sheet.tvTutorCalories.text = "~${guide.estimatedCalories} kcal"

        if (!guide.imageUrl.isNullOrBlank()) {
            sheet.cardTutorImage.visibility = View.VISIBLE
            sheet.ivTutorHeroImage.load(guide.imageUrl) {
                crossfade(true)
                listener(onError = { _, _ -> sheet.cardTutorImage.visibility = View.GONE })
            }
        } else {
            sheet.cardTutorImage.visibility = View.GONE
        }

        if (guide.primaryMuscles.isEmpty() && guide.secondaryMuscles.isEmpty()) {
            sheet.layoutTutorMuscles.visibility = View.GONE
        } else {
            sheet.layoutTutorMuscles.visibility = View.VISIBLE
            sheet.tvTutorPrimaryMuscles.text = if (guide.primaryMuscles.isNotEmpty()) {
                "Primary: ${guide.primaryMuscles.joinToString(", ")}"
            } else {
                "Primary: ${guide.categoryName}"
            }
            if (guide.secondaryMuscles.isNotEmpty()) {
                sheet.tvTutorSecondaryMuscles.visibility = View.VISIBLE
                sheet.tvTutorSecondaryMuscles.text = "Secondary: ${guide.secondaryMuscles.joinToString(", ")}"
            } else {
                sheet.tvTutorSecondaryMuscles.visibility = View.GONE
            }
        }

        // Render numbered coaching steps
        sheet.layoutCoachingSteps.removeAllViews()
        val density = resources.displayMetrics.density
        guide.coachingSteps.forEachIndexed { index, stepText ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = (10 * density).toInt()
                }
            }
            val badge = TextView(ctx).apply {
                text = "${index + 1}"
                gravity = android.view.Gravity.CENTER
                setTextColor(ContextCompat.getColor(ctx, R.color.white))
                textSize = 12f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setBackgroundResource(R.drawable.bg_avatar_circle)
                val size = (24 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = (10 * density).toInt()
                    topMargin = (2 * density).toInt()
                }
            }
            val text = TextView(ctx).apply {
                text = stepText
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                textSize = 14f
                setLineSpacing(2f * density, 1.0f)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            row.addView(badge)
            row.addView(text)
            sheet.layoutCoachingSteps.addView(row)
        }

        // Interactive Rest Timer
        var timer: CountDownTimer? = null
        var remainingSeconds = 60
        var isRunning = false

        fun updateTimerLabel() {
            sheet.tvTimerDisplay.text = String.format(Locale.US, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60)
        }

        fun stopTimer() {
            timer?.cancel()
            timer = null
            isRunning = false
            sheet.btnTimerStartStop.text = "Start"
        }

        fun selectPreset(seconds: Int) {
            stopTimer()
            remainingSeconds = seconds
            updateTimerLabel()
        }

        sheet.btnTimer30.setOnClickListener { selectPreset(30) }
        sheet.btnTimer60.setOnClickListener { selectPreset(60) }
        sheet.btnTimer90.setOnClickListener { selectPreset(90) }

        sheet.btnTimerStartStop.setOnClickListener {
            if (isRunning) {
                stopTimer()
            } else {
                if (remainingSeconds <= 0) remainingSeconds = 60
                isRunning = true
                sheet.btnTimerStartStop.text = "Pause"
                timer = object : CountDownTimer(remainingSeconds * 1000L, 1000L) {
                    override fun onTick(millisUntilFinished: Long) {
                        remainingSeconds = ((millisUntilFinished + 999L) / 1000L).toInt()
                        updateTimerLabel()
                    }

                    override fun onFinish() {
                        remainingSeconds = 0
                        updateTimerLabel()
                        stopTimer()
                        Toast.makeText(ctx, "Rest complete — start your next set!", Toast.LENGTH_SHORT).show()
                    }
                }.start()
            }
        }

        dialog.setOnDismissListener {
            timer?.cancel()
        }

        // Log Completed Guided Session into existing Room DB
        sheet.btnLogGuidedSession.setOnClickListener {
            val now = System.currentTimeMillis()
            val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(now))
            val workout = Workout(
                workoutName = "Coach: ${guide.name}",
                workoutType = FitnessTutorParser.toWorkoutType(guide.categoryName),
                distance = if (guide.categoryName.equals("Cardio", ignoreCase = true)) 2.0 else 0.5,
                distanceUnit = "MILES",
                duration = if (guide.categoryName.equals("Cardio", ignoreCase = true)) "25:00" else "20:00",
                caloriesBurned = guide.estimatedCalories,
                averageHeartRate = if (guide.categoryName.equals("Cardio", ignoreCase = true)) 146 else 124,
                workoutDate = "Today",
                workoutTime = timeStr,
                notes = "Guided via Fitness Coach (${guide.categoryName} • ${guide.recommendedSets})",
                isFavorite = false,
                createdAt = now
            )

            viewLifecycleOwner.lifecycleScope.launch {
                workoutRepository.addWorkout(workout)
            }
            Toast.makeText(ctx, "Logged '${guide.name}' to your Activity History!", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
