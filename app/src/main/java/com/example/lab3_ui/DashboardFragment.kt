package com.example.lab3_ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.lab3_ui.databinding.DialogDeviceStatusBinding
import com.example.lab3_ui.databinding.DialogProfileSheetBinding
import com.example.lab3_ui.databinding.FragmentDashboardBinding
import com.example.lab3_ui.ui.login.LoginActivity
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch
import java.util.Locale

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: WorkoutRepository
    private lateinit var inFocusAdapter: InFocusPagerAdapter

    private var latestActivityItem: ActivityItem? = null
    private var latestTrainingSummary: TrainingSummary = TrainingSummary(0, 0, 0.0, 0, emptySet())
    private var latestWorkoutHrs: List<Int> = emptyList()

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                triggerSync()
            } else {
                Toast.makeText(
                    requireContext(),
                    "Notification permission denied. Sync will run silently.",
                    Toast.LENGTH_SHORT
                ).show()
                triggerSync()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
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

        setupTopBarWatchRing()
        setupInFocusCarousel()
        updateUserAvatar()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    repository.syncDataFlow.collect { syncData ->
                        renderSyncData(syncData)
                    }
                }

                launch {
                    repository.workoutsFlow.collect { items ->
                        val rawWorkouts = items.mapNotNull { it.rawWorkout }
                        latestActivityItem = items.firstOrNull()
                        latestTrainingSummary = WorkoutMetricsFormatter.computeTrainingSummary(rawWorkouts)
                        latestWorkoutHrs = rawWorkouts.mapNotNull { it.averageHeartRate }

                        renderLatestActivity(latestActivityItem)
                        renderTrainingMetrics(latestTrainingSummary, repository.syncDataFlow.value)
                    }
                }
            }
        }

        // Top Bar Controls
        binding.tvAvatarInitials.setOnClickListener { showProfileBottomSheet() }
        binding.btnNotifications.setOnClickListener {
            binding.vUnreadBellDot.visibility = View.GONE
            val lastSync = repository.syncDataFlow.value.lastSyncedTime
            Toast.makeText(requireContext(), "Garmin Connect • $lastSync", Toast.LENGTH_SHORT).show()
        }
        binding.btnSync.setOnClickListener { checkPermissionAndSync() }
        binding.btnDeviceStatus.setOnClickListener { showDeviceStatusBottomSheet() }

        // Section Links & Cards
        binding.tvSeeAllActivities.setOnClickListener {
            (activity as? MainActivity)?.navigateToActivities(false)
        }
        binding.tvGlanceSyncAction.setOnClickListener { checkPermissionAndSync() }

        binding.cardLatestActivity.setOnClickListener {
            val latest = latestActivityItem
            if (latest != null) {
                WorkoutSheetsHelper.showActivityDetailSheet(
                    context = requireContext(),
                    layoutInflater = layoutInflater,
                    scope = viewLifecycleOwner.lifecycleScope,
                    repository = repository,
                    item = latest
                )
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

        binding.cardGlanceHr.setOnClickListener { checkPermissionAndSync() }
        binding.cardGlanceSteps.setOnClickListener { checkPermissionAndSync() }
        binding.cardGlanceCalories.setOnClickListener {
            (activity as? MainActivity)?.navigateToActivities(false)
        }
        binding.cardGlanceDistance.setOnClickListener {
            (activity as? MainActivity)?.navigateToActivities(false)
        }
    }

    override fun onResume() {
        super.onResume()
        updateUserAvatar()
    }

    private fun setupTopBarWatchRing() {
        binding.watchSyncRing.setStrokeWidthDp(2.5f)
        binding.watchSyncRing.setTrackColor(ContextCompat.getColor(requireContext(), R.color.card_dark_stroke))
        binding.watchSyncRing.setAccentColor(ContextCompat.getColor(requireContext(), R.color.accent_green))
        binding.watchSyncRing.setProgress(1f, animate = false)
    }

    private fun setupInFocusCarousel() {
        inFocusAdapter = InFocusPagerAdapter { cardIndex ->
            if (cardIndex == 0) {
                checkPermissionAndSync()
            } else {
                (activity as? MainActivity)?.navigateToActivities(false)
            }
        }

        val layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvInFocus.layoutManager = layoutManager
        binding.rvInFocus.adapter = inFocusAdapter

        val snapHelper = PagerSnapHelper()
        snapHelper.attachToRecyclerView(binding.rvInFocus)

        binding.rvInFocus.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    val snapped = snapHelper.findSnapView(layoutManager) ?: return
                    val pos = layoutManager.getPosition(snapped)
                    updateFocusDots(pos)
                }
            }
        })
    }

    private fun updateFocusDots(selectedIndex: Int) {
        val active = ContextCompat.getColor(requireContext(), R.color.garmin_blue)
        val inactive = ContextCompat.getColor(requireContext(), R.color.card_dark_stroke)
        binding.dotFocus0.backgroundTintList = ColorStateList.valueOf(if (selectedIndex == 0) active else inactive)
        binding.dotFocus1.backgroundTintList = ColorStateList.valueOf(if (selectedIndex == 1) active else inactive)
    }

    private fun renderSyncData(syncData: SyncData) {
        val goal = WorkoutMetricsFormatter.DAILY_STEP_GOAL
        val stepsFormatted = String.format(Locale.getDefault(), "%,d", syncData.stepCount)
        binding.tvStepsValue.text = stepsFormatted
        binding.progressSteps.max = goal
        binding.progressSteps.progress = syncData.stepCount.coerceAtMost(goal)
        binding.tvStepsGoalText.text = if (syncData.stepCount >= goal) {
            "Goal met • ${String.format(Locale.getDefault(), "%,d", goal)}"
        } else {
            val left = String.format(Locale.getDefault(), "%,d", goal - syncData.stepCount)
            "$left steps to goal"
        }

        binding.tvSyncStatus.text = syncData.lastSyncedTime
        binding.tvHeartRateValue.text = syncData.heartRate.toString()
        binding.hrSparkline.setHeartRateSeries(syncData.heartRate, latestWorkoutHrs)
        val peakHr = (latestWorkoutHrs + syncData.heartRate).maxOrNull()?.coerceAtLeast(155) ?: 172
        binding.tvHrSubtext.text = "Resting 58 • High $peakHr"

        if (syncData.isSyncing) {
            binding.btnSync.visibility = View.INVISIBLE
            binding.syncProgressBar.visibility = View.VISIBLE
            binding.watchSyncRing.setAccentColor(ContextCompat.getColor(requireContext(), R.color.garmin_blue))
            binding.watchSyncRing.setProgress(0.35f, animate = true)
            binding.vWatchConnectedDot.visibility = View.INVISIBLE
        } else {
            binding.btnSync.visibility = View.VISIBLE
            binding.syncProgressBar.visibility = View.GONE
            binding.watchSyncRing.setAccentColor(ContextCompat.getColor(requireContext(), R.color.accent_green))
            binding.watchSyncRing.setProgress(1f, animate = true)
            binding.vWatchConnectedDot.visibility = View.VISIBLE
        }

        inFocusAdapter.updateData(syncData.stepCount, latestTrainingSummary)
    }

    private fun renderLatestActivity(latest: ActivityItem?) {
        val ctx = requireContext()
        if (latest != null && latest.rawWorkout != null) {
            val workout = latest.rawWorkout
            val style = WorkoutMetricsFormatter.sportStyleFor(workout.workoutType)
            val sportColor = ContextCompat.getColor(ctx, style.colorRes)

            binding.flLatestSportBadge.backgroundTintList = ColorStateList.valueOf(sportColor)
            binding.ivLatestSportIcon.setImageResource(style.iconRes)
            binding.tvLatestTitle.text = workout.workoutName
            binding.tvLatestDate.text = latest.date
            binding.tvMainStat.text = WorkoutMetricsFormatter.formatCompactDistance(workout.distance, workout.distanceUnit)
            binding.tvMainStatUnit.text = "Distance"
            binding.tvLatestDuration.text = workout.duration
            binding.tvLatestPace.text = WorkoutMetricsFormatter.formatPaceOrSpeed(workout)
            val hrPart = if (workout.averageHeartRate != null && workout.averageHeartRate > 0) {
                " • ${workout.averageHeartRate} bpm"
            } else {
                ""
            }
            binding.tvLatestMetrics.text = "${workout.caloriesBurned} kcal$hrPart"
        } else {
            binding.flLatestSportBadge.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.garmin_blue))
            binding.ivLatestSportIcon.setImageResource(R.drawable.ic_add)
            binding.tvLatestTitle.text = "No Activities Logged Yet"
            binding.tvLatestDate.text = "Tap to record your first workout"
            binding.tvMainStat.text = "--"
            binding.tvMainStatUnit.text = "Distance"
            binding.tvLatestDuration.text = "--:--"
            binding.tvLatestPace.text = "--"
            binding.tvLatestMetrics.text = "0 kcal"
        }
    }

    private fun renderTrainingMetrics(summary: TrainingSummary, syncData: SyncData) {
        binding.tvGlanceCalories.text = String.format(Locale.getDefault(), "%,d", summary.totalCalories)
        binding.tvGlanceCaloriesSub.text = if (summary.workoutCount == 1) {
            "Across 1 workout"
        } else {
            "Across ${summary.workoutCount} workouts"
        }

        binding.tvGlanceDistance.text = String.format(Locale.US, "%.1f", summary.totalDistanceMiles)
        binding.tvGlanceDistanceSub.text = if (summary.favoriteCount == 1) {
            "1 favorite pinned"
        } else {
            "${summary.favoriteCount} favorites pinned"
        }

        binding.hrSparkline.setHeartRateSeries(syncData.heartRate, latestWorkoutHrs)
        inFocusAdapter.updateData(syncData.stepCount, summary)
    }

    private fun getSavedUsername(): String {
        val prefs = requireContext().getSharedPreferences(SharedPrefActivity.PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(SharedPrefActivity.KEY_USERNAME, null)?.takeIf { it.isNotBlank() }
            ?: "Garmin Athlete"
    }

    private fun updateUserAvatar() {
        val username = getSavedUsername()
        binding.tvAvatarInitials.text = WorkoutMetricsFormatter.initialsFor(username)
    }

    private fun showDeviceStatusBottomSheet() {
        val dialog = BottomSheetDialog(requireContext(), R.style.GarminBottomSheetDialogTheme)
        val sheetBinding = DialogDeviceStatusBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        val syncData = repository.syncDataFlow.value
        sheetBinding.tvSheetLastSync.text = syncData.lastSyncedTime
        val stepsFormatted = String.format(Locale.getDefault(), "%,d", syncData.stepCount)
        sheetBinding.tvSheetSyncedMetrics.text = "Steps: $stepsFormatted • Heart Rate: ${syncData.heartRate} bpm"
        sheetBinding.tvSheetDeviceStatus.text = if (syncData.isSyncing) {
            "Syncing with Garmin Connect..."
        } else {
            "Connected • Battery 84%"
        }

        sheetBinding.btnSheetSyncNow.setOnClickListener {
            dialog.dismiss()
            checkPermissionAndSync()
        }

        dialog.show()
    }

    private fun showProfileBottomSheet() {
        val dialog = BottomSheetDialog(requireContext(), R.style.GarminBottomSheetDialogTheme)
        val sheetBinding = DialogProfileSheetBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        val username = getSavedUsername()
        val syncData = repository.syncDataFlow.value
        val stepsFormatted = String.format(Locale.getDefault(), "%,d", syncData.stepCount)

        sheetBinding.tvProfileInitials.text = WorkoutMetricsFormatter.initialsFor(username)
        sheetBinding.tvProfileName.text = username
        sheetBinding.tvProfileSubtitle.text = "${getString(R.string.device_full_name)} • Connected"
        sheetBinding.tvProfileStats.text =
            "${latestTrainingSummary.workoutCount} Activities • ${latestTrainingSummary.favoriteCount} Favorites • $stepsFormatted Steps"

        sheetBinding.btnProfileAccountData.setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(requireContext(), SharedPrefActivity::class.java))
        }

        sheetBinding.btnProfileSignOut.setOnClickListener {
            dialog.dismiss()
            logout()
        }

        dialog.show()
    }

    private fun logout() {
        val prefs = requireContext().getSharedPreferences(SharedPrefActivity.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            remove(SharedPrefActivity.KEY_USERNAME)
            putBoolean(SharedPrefActivity.KEY_IS_LOGGED_IN, false)
        }
        val intent = Intent(requireContext(), LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        requireActivity().finish()
    }

    private fun checkPermissionAndSync() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                triggerSync()
            } else {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            triggerSync()
        }
    }

    private fun triggerSync() {
        WatchSyncService.startSync(requireContext())
        binding.vUnreadBellDot.visibility = View.VISIBLE
        Toast.makeText(requireContext(), "Syncing with Forerunner 965...", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
