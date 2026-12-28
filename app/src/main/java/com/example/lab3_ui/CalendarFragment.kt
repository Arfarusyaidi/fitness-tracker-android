package com.example.lab3_ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.lab3_ui.databinding.FragmentCalendarBinding
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class CalendarFragment : Fragment() {

    private var _binding: FragmentCalendarBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: WorkoutRepository
    private lateinit var dayAdapter: CalendarDayAdapter
    private lateinit var dayActivitiesAdapter: ActivityAdapter

    private var displayedMonth: YearMonth = YearMonth.now()
    private var selectedDate: LocalDate = LocalDate.now()
    private var allItems: List<ActivityItem> = emptyList()

    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val dayHeaderFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCalendarBinding.inflate(inflater, container, false)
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

        dayAdapter = CalendarDayAdapter { date ->
            selectedDate = date
            renderCalendar()
        }
        binding.rvCalendarGrid.apply {
            layoutManager = GridLayoutManager(requireContext(), 7)
            adapter = dayAdapter
        }

        dayActivitiesAdapter = ActivityAdapter { item ->
            WorkoutSheetsHelper.showActivityDetailSheet(
                context = requireContext(),
                layoutInflater = layoutInflater,
                scope = viewLifecycleOwner.lifecycleScope,
                repository = repository,
                item = item
            )
        }
        binding.rvDayActivities.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = dayActivitiesAdapter
        }

        binding.btnPrevMonth.setOnClickListener {
            displayedMonth = displayedMonth.minusMonths(1)
            renderCalendar()
        }

        binding.btnNextMonth.setOnClickListener {
            displayedMonth = displayedMonth.plusMonths(1)
            renderCalendar()
        }

        binding.tvJumpToday.setOnClickListener {
            selectedDate = LocalDate.now()
            displayedMonth = YearMonth.from(selectedDate)
            renderCalendar()
        }

        binding.tvCalendarAddWorkout.setOnClickListener {
            val today = LocalDate.now()
            val label = when (selectedDate) {
                today -> "Today"
                today.minusDays(1) -> "Yesterday"
                else -> selectedDate.format(shortDateFormatter)
            }
            val epochMillis = selectedDate.atTime(9, 0)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

            WorkoutSheetsHelper.showWorkoutFormSheet(
                context = requireContext(),
                layoutInflater = layoutInflater,
                scope = viewLifecycleOwner.lifecycleScope,
                repository = repository,
                workoutToEdit = null,
                customDateLabel = label,
                customCreatedAt = epochMillis
            )
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.workoutsFlow.collect { items ->
                    allItems = items
                    renderCalendar()
                }
            }
        }
    }

    private fun renderCalendar() {
        val today = LocalDate.now()
        binding.tvMonthTitle.text = displayedMonth.format(monthFormatter)
        binding.tvSelectedDateHeader.text = selectedDate.format(dayHeaderFormatter)

        val itemsByDate = allItems.groupBy { item ->
            val createdAt = item.rawWorkout?.createdAt ?: item.timestamp
            WorkoutMetricsFormatter.localDateFromEpoch(createdAt)
        }

        // Build 7-column calendar cells (Sunday-first)
        val firstOfMonth = displayedMonth.atDay(1)
        val leadingBlanks = firstOfMonth.dayOfWeek.value % 7
        val daysInMonth = displayedMonth.lengthOfMonth()

        val cells = mutableListOf<CalendarDayCell>()
        repeat(leadingBlanks) {
            cells.add(CalendarDayCell(null, false, false, emptyList()))
        }

        var monthActivities = 0
        var monthActiveDays = 0
        var monthCalories = 0

        for (day in 1..daysInMonth) {
            val date = displayedMonth.atDay(day)
            val dayItems = itemsByDate[date].orEmpty()
            if (dayItems.isNotEmpty()) {
                monthActiveDays++
                monthActivities += dayItems.size
                monthCalories += dayItems.mapNotNull { it.rawWorkout?.caloriesBurned }.sum()
            }
            val sportColors = dayItems
                .map { WorkoutMetricsFormatter.sportStyleFor(it.activityType).colorRes }
                .distinct()
                .take(3)

            cells.add(
                CalendarDayCell(
                    date = date,
                    isToday = date == today,
                    isSelected = date == selectedDate,
                    sportColorResIds = sportColors
                )
            )
        }

        dayAdapter.submitCells(cells)

        binding.tvMonthActivities.text = monthActivities.toString()
        binding.tvMonthActiveDays.text = monthActiveDays.toString()
        binding.tvMonthCalories.text = String.format(Locale.getDefault(), "%,d", monthCalories)

        val selectedItems = itemsByDate[selectedDate].orEmpty()
        dayActivitiesAdapter.submitList(selectedItems)
        if (selectedItems.isEmpty()) {
            binding.rvDayActivities.visibility = View.GONE
            binding.cardRestDay.visibility = View.VISIBLE
        } else {
            binding.rvDayActivities.visibility = View.VISIBLE
            binding.cardRestDay.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
