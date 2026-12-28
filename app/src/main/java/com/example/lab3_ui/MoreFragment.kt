package com.example.lab3_ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import com.example.lab3_ui.databinding.FragmentMoreBinding
import com.example.lab3_ui.ui.login.LoginActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.util.Locale

class MoreFragment : Fragment() {

    private var _binding: FragmentMoreBinding? = null
    private val binding get() = _binding!!

    private lateinit var repository: WorkoutRepository

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            triggerSync()
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMoreBinding.inflate(inflater, container, false)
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

        renderProfile()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    repository.syncDataFlow.collect { syncData ->
                        binding.tvMoreSyncTime.text = if (syncData.isSyncing) {
                            "Syncing with Garmin Connect..."
                        } else {
                            syncData.lastSyncedTime
                        }
                        binding.btnMoreSync.isEnabled = !syncData.isSyncing
                    }
                }

                launch {
                    repository.workoutsFlow.collect { items ->
                        val summary = WorkoutMetricsFormatter.computeTrainingSummary(
                            items.mapNotNull { it.rawWorkout }
                        )
                        val countWord = if (summary.workoutCount == 1) "Activity" else "Activities"
                        binding.tvMoreSummary.text = String.format(
                            Locale.US,
                            "%d %s • %.1f mi logged",
                            summary.workoutCount,
                            countWord,
                            summary.totalDistanceMiles
                        )
                    }
                }
            }
        }

        binding.btnMoreSync.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                triggerSync()
            }
        }

        binding.rowAllActivities.setOnClickListener {
            (activity as? MainActivity)?.navigateToActivities(favoritesOnly = false)
        }

        binding.rowFavoriteActivities.setOnClickListener {
            (activity as? MainActivity)?.navigateToActivities(favoritesOnly = true)
        }

        binding.rowFitnessCoach.setOnClickListener {
            (activity as? MainActivity)?.navigateToCoach()
        }

        binding.rowAccountStorage.setOnClickListener {
            startActivity(Intent(requireContext(), SharedPrefActivity::class.java))
        }

        binding.btnMoreSignOut.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sign Out")
                .setMessage("Sign out of Garmin Connect on this device?")
                .setPositiveButton("Sign Out") { _, _ -> logout() }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        renderProfile()
    }

    private fun renderProfile() {
        val prefs = requireContext().getSharedPreferences(SharedPrefActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val username = prefs.getString(SharedPrefActivity.KEY_USERNAME, null)?.takeIf { it.isNotBlank() }
            ?: "Garmin Athlete"
        binding.tvMoreUsername.text = username
        binding.tvMoreAvatar.text = WorkoutMetricsFormatter.initialsFor(username)
    }

    private fun triggerSync() {
        WatchSyncService.startSync(requireContext())
        Toast.makeText(requireContext(), "Syncing with Forerunner 965...", Toast.LENGTH_SHORT).show()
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
