package com.example.lab3_ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.NavigationUI
import com.example.lab3_ui.databinding.ActivityMainBinding
import com.example.lab3_ui.ui.login.LoginActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(SharedPrefActivity.PREFS_NAME, MODE_PRIVATE)
        val isLoggedIn = prefs.getBoolean(SharedPrefActivity.KEY_IS_LOGGED_IN, false)
        val savedUser = prefs.getString(SharedPrefActivity.KEY_USERNAME, null)
        if (!isLoggedIn || savedUser.isNullOrBlank()) {
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
            return
        }

        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainRoot) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, 0, systemBars.right, 0)
            binding.bottomNavigation.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        NavigationUI.setupWithNavController(binding.bottomNavigation, navController)
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (navController.currentDestination?.id == item.itemId) {
                true
            } else {
                val options = NavOptions.Builder()
                    .setLaunchSingleTop(true)
                    .setRestoreState(false)
                    .setPopUpTo(navController.graph.startDestinationId, false)
                    .build()
                navController.navigate(item.itemId, null, options)
                true
            }
        }
    }

    fun navigateToActivities(favoritesOnly: Boolean = false) {
        val options = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setPopUpTo(navController.graph.startDestinationId, false)
            .build()
        val args = Bundle().apply {
            putBoolean("favoritesOnly", favoritesOnly)
        }
        navController.navigate(R.id.activityListFragment, args, options)
        binding.bottomNavigation.menu.findItem(R.id.activityListFragment)?.isChecked = true
    }

    fun navigateToCoach() {
        val options = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setPopUpTo(navController.graph.startDestinationId, false)
            .build()
        navController.navigate(R.id.coachFragment, null, options)
        binding.bottomNavigation.menu.findItem(R.id.coachFragment)?.isChecked = true
    }
}
