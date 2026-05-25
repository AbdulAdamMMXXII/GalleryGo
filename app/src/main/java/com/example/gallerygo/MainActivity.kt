package com.example.gallerygo

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatDelegate
import com.example.gallerygo.ui.auth.AuthViewModel
import com.example.gallerygo.databinding.ActivityMainBinding
import com.example.gallerygo.util.SessionManager

/**
 * MainActivity serves as the single entry point for the app.
 * It manages the global navigation bar and handles system-level permissions.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val authViewModel: AuthViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    // Permission launcher for Android 13+ notification permission
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Permission granted, notifications will show for audio playback
        } else {
            // Permission denied, explain to the user that they won't see playback controls
            Toast.makeText(this, "Notifications are required for audio guide controls", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize SessionManager and apply the saved theme preference
        sessionManager = SessionManager(this)
        applySavedTheme()

        // Set up View Binding for layout interaction
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize core app components
        setupNavigation()
        checkNotificationPermission()
        observeAuthentication()
    }

    /**
     * Applies the theme mode saved in SessionManager.
     */
    private fun applySavedTheme() {
        val themeMode = sessionManager.getAppTheme()
        if (themeMode != -1) {
            AppCompatDelegate.setDefaultNightMode(themeMode)
        }
    }

    override fun onStart() {
        super.onStart()
        authViewModel.checkSession()
    }

    private fun observeAuthentication() {
        authViewModel.user.observe(this) { user ->
            if (user == null) {
                // For now, we stay on the current screen. 
                // The fragments (like ProfileFragment) handle their own logged-out UI.
            }
        }
    }

    private fun setupNavigation() {
        // Find NavHostFragment and link it to the BottomNavigationView
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        binding.bottomNavigation.setupWithNavController(navController)

        // Handle tab clicks to trigger refreshes
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            val handled = androidx.navigation.ui.NavigationUI.onNavDestinationSelected(item, navController)
            if (handled) {
                // Short delay to allow fragment transaction to complete before refreshing
                binding.root.postDelayed({
                    triggerRefresh(navHostFragment)
                }, 100)
            }
            handled
        }

        // Handle re-clicks on the current tab to refresh active content
        binding.bottomNavigation.setOnItemReselectedListener { item ->
            triggerRefresh(navHostFragment)
        }
    }

    private fun triggerRefresh(navHostFragment: NavHostFragment) {
        val currentFragment = navHostFragment.childFragmentManager.primaryNavigationFragment
        when (currentFragment) {
            is com.example.gallerygo.ui.home.HomeFragment -> currentFragment.refreshData()
            is com.example.gallerygo.ui.map.MapFragment -> currentFragment.refreshData()
        }
    }

    /**
     * Checks if the POST_NOTIFICATIONS permission is required and granted.
     * Required for Android 13 (API 33) and above.
     */
    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            when (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)) {
                PackageManager.PERMISSION_GRANTED -> {
                    // Already granted
                }
                else -> {
                    // Directly ask for the permission
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
}
