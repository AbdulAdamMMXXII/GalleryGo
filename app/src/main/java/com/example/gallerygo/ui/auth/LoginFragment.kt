package com.example.gallerygo.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.gallerygo.R
import com.example.gallerygo.databinding.FragmentLoginBinding

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    // Use activityViewModels to share state with Profile fragment
    private val viewModel: AuthViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val database = com.example.gallerygo.data.local.AppDatabase.getDatabase(requireContext())
        viewModel.setSavedRepository(com.example.gallerygo.data.repository.SavedRepository(database.savedItemDao()))

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString()
            val pass = binding.etPassword.text.toString()

            if (email.isNotEmpty() && pass.isNotEmpty()) {
                viewModel.login(email, pass)
            } else {
                Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
            }
        }

        binding.tvGoToSignup.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_signup)
        }

        viewModel.loading.observe(viewLifecycleOwner) {
            binding.pbLoading.visibility = if (it) View.VISIBLE else View.GONE
            binding.btnLogin.isEnabled = !it
        }

        viewModel.error.observe(viewLifecycleOwner) {
            it?.let {
                Toast.makeText(context, it, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }

        viewModel.authSuccess.observe(viewLifecycleOwner) {
            if (it) {
                // Ensure we pop back to the profile and let it refresh
                findNavController().popBackStack(R.id.navigation_profile, false)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clears the view binding reference to prevent memory leaks when the view is destroyed
        _binding = null
    }
}