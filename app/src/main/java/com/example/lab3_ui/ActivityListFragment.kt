package com.example.lab3_ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lab3_ui.databinding.FragmentActivityListBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.util.Locale

class ActivityListFragment : Fragment() {

    private var _binding: FragmentActivityListBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: WorkoutRepository
    private lateinit var activityAdapter: ActivityAdapter

    private var allItems: List<ActivityItem> = emptyList()
    private var selectedFilter: String = "All"
    private var searchQuery: String = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentActivityListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = WorkoutRepository.getInstance(requireContext())

        ViewCompat.setOnApplyWindowInsetsListener(binding.appBarLayout) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.setPadding(v.paddingLeft, statusBars.top + 8, v.paddingRight, v.paddingBottom)
            insets
        }

        setupRecyclerView()
        setupFiltersAndSearch()

        val favoritesOnly = arguments?.getBoolean("favoritesOnly", false) ?: false
        if (favoritesOnly) {
            selectedFilter = "Favorites"
            binding.chipFavorites.isChecked = true
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.workoutsFlow.collect { workouts ->
                    allItems = workouts
                    applyFilters()
                }
            }
        }

        binding.btnAddActivity.setOnClickListener {
            WorkoutSheetsHelper.showWorkoutFormSheet(
                context = requireContext(),
                layoutInflater = layoutInflater,
                scope = viewLifecycleOwner.lifecycleScope,
                repository = repository,
                workoutToEdit = null,
                onSaved = {
                    if (_binding != null) {
                        binding.rvActivities.scrollToPosition(0)
                    }
                }
            )
        }

        binding.btnEmptyAdd.setOnClickListener {
            if (allItems.isNotEmpty() && (selectedFilter != "All" || searchQuery.isNotBlank())) {
                selectedFilter = "All"
                searchQuery = ""
                binding.chipAll.isChecked = true
                binding.etSearchActivities.setText("")
                applyFilters()
            } else {
                WorkoutSheetsHelper.showWorkoutFormSheet(
                    context = requireContext(),
                    layoutInflater = layoutInflater,
                    scope = viewLifecycleOwner.lifecycleScope,
                    repository = repository,
                    workoutToEdit = null
                )
            }
        }
    }

    private fun setupFiltersAndSearch() {
        binding.chipGroupFilters.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull() ?: R.id.chipAll
            selectedFilter = when (id) {
                R.id.chipFavorites -> "Favorites"
                R.id.chipRunning -> "Running"
                R.id.chipCycling -> "Cycling"
                R.id.chipSwimming -> "Swimming"
                R.id.chipTrailRun -> "Trail Run"
                R.id.chipWalking -> "Walking"
                R.id.chipHiking -> "Hiking"
                else -> "All"
            }
            applyFilters()
        }

        binding.etSearchActivities.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun applyFilters() {
        val filtered = allItems.filter { item ->
            val matchesChip = when (selectedFilter) {
                "All" -> true
                "Favorites" -> item.isFavorite
                else -> item.activityType.equals(selectedFilter, ignoreCase = true)
            }
            val matchesQuery = if (searchQuery.isBlank()) {
                true
            } else {
                val q = searchQuery.lowercase(Locale.getDefault())
                item.title.lowercase(Locale.getDefault()).contains(q) ||
                    item.activityType.lowercase(Locale.getDefault()).contains(q) ||
                    (item.rawWorkout?.notes?.lowercase(Locale.getDefault())?.contains(q) == true)
            }
            matchesChip && matchesQuery
        }

        activityAdapter.submitList(filtered)

        val totalMiles = filtered.mapNotNull { it.rawWorkout }
            .sumOf { WorkoutMetricsFormatter.toMiles(it.distance, it.distanceUnit) }
        val countWord = if (filtered.size == 1) "Activity" else "Activities"
        binding.tvTotalCount.text = String.format(Locale.US, "%d %s • %.1f mi", filtered.size, countWord, totalMiles)

        if (filtered.isEmpty()) {
            binding.rvActivities.visibility = View.GONE
            binding.layoutEmptyState.visibility = View.VISIBLE
            if (allItems.isEmpty()) {
                binding.tvEmptyTitle.text = getString(R.string.no_workouts_title)
                binding.tvEmptyDesc.text = getString(R.string.no_workouts_desc)
                binding.btnEmptyAdd.text = "+ Record Activity"
            } else {
                binding.tvEmptyTitle.text = getString(R.string.no_matching_workouts_title)
                binding.tvEmptyDesc.text = getString(R.string.no_matching_workouts_desc)
                binding.btnEmptyAdd.text = "Reset Filters"
            }
        } else {
            binding.rvActivities.visibility = View.VISIBLE
            binding.layoutEmptyState.visibility = View.GONE
        }
    }

    private fun setupRecyclerView() {
        activityAdapter = ActivityAdapter { item ->
            WorkoutSheetsHelper.showActivityDetailSheet(
                context = requireContext(),
                layoutInflater = layoutInflater,
                scope = viewLifecycleOwner.lifecycleScope,
                repository = repository,
                item = item
            )
        }

        val swipeCallback = SwipeGestureCallback(
            context = requireContext(),
            onSwipeLeft = { position ->
                val currentList = activityAdapter.currentList
                if (position in currentList.indices) {
                    val itemToDelete = currentList[position]
                    val rawWorkout = itemToDelete.rawWorkout

                    viewLifecycleOwner.lifecycleScope.launch {
                        if (rawWorkout != null) {
                            repository.deleteWorkout(rawWorkout)
                        } else {
                            val workoutId = itemToDelete.id.toIntOrNull()
                            if (workoutId != null) {
                                repository.deleteWorkoutById(workoutId)
                            }
                        }
                    }

                    Snackbar.make(binding.root, "Deleted '${itemToDelete.title}'", Snackbar.LENGTH_LONG)
                        .setAction("UNDO") {
                            if (rawWorkout != null) {
                                viewLifecycleOwner.lifecycleScope.launch {
                                    repository.addWorkout(rawWorkout)
                                }
                            }
                        }
                        .show()
                }
            },
            onSwipeRight = { position ->
                val currentList = activityAdapter.currentList
                if (position in currentList.indices) {
                    val itemToFavorite = currentList[position]
                    val workoutId = itemToFavorite.id.toIntOrNull()

                    if (workoutId != null) {
                        viewLifecycleOwner.lifecycleScope.launch {
                            repository.toggleFavorite(workoutId)
                        }
                        val statusMsg = if (!itemToFavorite.isFavorite) {
                            "Pinned '${itemToFavorite.title}' to Favorites"
                        } else {
                            "Removed '${itemToFavorite.title}' from Favorites"
                        }
                        Toast.makeText(requireContext(), statusMsg, Toast.LENGTH_SHORT).show()
                    }
                    activityAdapter.notifyItemChanged(position)
                }
            }
        )

        binding.rvActivities.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = activityAdapter
        }

        ItemTouchHelper(swipeCallback).attachToRecyclerView(binding.rvActivities)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
