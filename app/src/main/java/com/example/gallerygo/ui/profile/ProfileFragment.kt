package com.example.gallerygo.ui.profile

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.gallerygo.R
import com.example.gallerygo.databinding.FragmentProfileBinding
import com.example.gallerygo.ui.auth.AuthViewModel
import com.example.gallerygo.util.SessionManager
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    // activityViewModels used to share authentication state across login/profile fragments
    private val authViewModel: AuthViewModel by activityViewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Initialize persistent local preferences via SessionManager
        sessionManager = SessionManager(requireContext())
        
        // Link the Room repository to the ViewModel for synchronization
        val database = com.example.gallerygo.data.local.AppDatabase.getDatabase(requireContext())
        authViewModel.setSavedRepository(com.example.gallerygo.data.repository.SavedRepository(database.savedItemDao()))

        setupClickListeners()
        setupSettings()
        observeViewModel()
    }

    /**
     * Initializes buttons for login/logout actions.
     */
    private fun setupClickListeners() {
        binding.btnGoToLogin.setOnClickListener {
            findNavController().navigate(R.id.action_profile_to_login)
        }

        binding.btnLogout.setOnClickListener {
            authViewModel.logout()
        }
    }

    /**
     * Configures the Theme and Text Size radio buttons based on local and cloud settings.
     */
    private fun setupSettings() {
        // Theme selection logic
        binding.rgTheme.setOnCheckedChangeListener(null)
        val currentTheme = sessionManager.getAppTheme().let { 
            if (it == -1) AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM else it 
        }
        when (currentTheme) {
            AppCompatDelegate.MODE_NIGHT_NO -> binding.rbLight.isChecked = true
            AppCompatDelegate.MODE_NIGHT_YES -> binding.rbDark.isChecked = true
            else -> binding.rbSystem.isChecked = true
        }

        binding.rgTheme.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.rb_light -> AppCompatDelegate.MODE_NIGHT_NO
                R.id.rb_dark -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            if (mode != currentTheme) {
                // Apply the theme immediately across the app
                AppCompatDelegate.setDefaultNightMode(mode)
                sessionManager.setAppTheme(mode)
                
                // Sync the theme preference to Firestore for cross-device consistency
                val currentTextSize = sessionManager.getTextSize()
                authViewModel.updateSettings(mode, currentTextSize)
            }
        }

        // Text Size selection logic
        binding.rgTextSize.setOnCheckedChangeListener(null)
        val currentTextSize = sessionManager.getTextSize()
        when (currentTextSize) {
            "small" -> binding.rbSmall.isChecked = true
            "large" -> binding.rbLarge.isChecked = true
            else -> binding.rbMedium.isChecked = true
        }

        binding.rgTextSize.setOnCheckedChangeListener { _, checkedId ->
            val size = when (checkedId) {
                R.id.rb_small -> "small"
                R.id.rb_large -> "large"
                else -> "medium"
            }
            if (size != currentTextSize) {
                sessionManager.setTextSize(size)
                
                // Sync the text size preference to Firestore
                val themeMode = sessionManager.getAppTheme().let {
                    if (it == -1) AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM else it
                }
                authViewModel.updateSettings(themeMode, size)
            }
        }
    }

    /**
     * Observes authentication and user profile data to dynamically update the UI.
     */
    private fun observeViewModel() {
        authViewModel.user.observe(viewLifecycleOwner) { user ->
            if (user != null) {
                // User is logged in: show profile info
                binding.llProfileHeader.visibility = View.VISIBLE
                binding.llLoggedOutHeader.visibility = View.GONE
                binding.btnLogout.visibility = View.VISIBLE
                binding.tvEmail.text = user.email
                authViewModel.fetchUserData(user.uid)
            } else {
                // User is logged out: show login prompt
                binding.llProfileHeader.visibility = View.GONE
                binding.llLoggedOutHeader.visibility = View.VISIBLE
                binding.btnLogout.visibility = View.GONE
            }
        }

        authViewModel.userData.observe(viewLifecycleOwner) { data ->
            data?.let {
                // Bind Firestore data to UI fields
                binding.tvUsername.text = it["name"] as? String ?: "Art Enthusiast"
                binding.tvEmail.text = it["email"] as? String ?: ""
                
                val numericId = it["numericId"] as? String ?: "N/A"
                binding.tvUserId.text = "User ID: $numericId"
                
                // Format the account creation date
                val createdAt = it["createdAt"] as? Timestamp
                createdAt?.let { ts ->
                    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    binding.tvMemberSince.text = "Member since: ${sdf.format(ts.toDate())}"
                }

                // Synchronize local settings with preferences retrieved from Firestore
                val settings = it["settings"] as? Map<String, Any>
                settings?.let { s ->
                    val theme = (s["theme"] as? Long)?.toInt() ?: AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    val textSize = s["textSize"] as? String ?: "medium"

                    val localTheme = sessionManager.getAppTheme().let {
                        if (it == -1) AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM else it
                    }
                    if (theme != localTheme) {
                        sessionManager.setAppTheme(theme)
                        AppCompatDelegate.setDefaultNightMode(theme)
                        when (theme) {
                            AppCompatDelegate.MODE_NIGHT_NO -> binding.rbLight.isChecked = true
                            AppCompatDelegate.MODE_NIGHT_YES -> binding.rbDark.isChecked = true
                            else -> binding.rbSystem.isChecked = true
                        }
                    }
                    
                    val localTextSize = sessionManager.getTextSize()
                    if (textSize != localTextSize) {
                        sessionManager.setTextSize(textSize)
                        when (textSize) {
                            "small" -> binding.rbSmall.isChecked = true
                            "large" -> binding.rbLarge.isChecked = true
                            else -> binding.rbMedium.isChecked = true
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clears the view binding reference to prevent memory leaks when the view is destroyed
        _binding = null
    }
}
