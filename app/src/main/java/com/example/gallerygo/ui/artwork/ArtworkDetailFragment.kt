package com.example.gallerygo.ui.artwork

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import coil.load
import com.example.gallerygo.R
import com.example.gallerygo.data.local.AppDatabase
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.SavedRepository
import com.example.gallerygo.databinding.FragmentArtworkDetailBinding
import com.example.gallerygo.ui.auth.AuthViewModel
import com.google.firebase.firestore.FirebaseFirestore

/**
 * ArtworkDetailFragment displays detailed information about a specific piece of art.
 * It includes an image, description, and an integrated audio guide controller.
 */
class ArtworkDetailFragment : Fragment() {
    private var _binding: FragmentArtworkDetailBinding? = null
    private val binding get() = _binding!!

    private val args: ArtworkDetailFragmentArgs by navArgs()
    private val authViewModel: AuthViewModel by activityViewModels()

    private val viewModel: ArtworkDetailViewModel by viewModels {
        val firestore = FirebaseFirestore.getInstance()
        val database = AppDatabase.getDatabase(requireContext())
        ArtworkDetailViewModelFactory(
            ArtworkRepository(firestore),
            SavedRepository(database.savedItemDao())
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentArtworkDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        observeViewModel()
        
        viewModel.loadArtworkDetails(args.artworkId)
        
        binding.btnPlayPause.setOnClickListener {

            val action = ArtworkDetailFragmentDirections.actionArtworkDetailToAudioGuide(args.artworkId)
            findNavController().navigate(action)
        }
    }

    // Handles the top-left back arrow click to pop the navigation stack
    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }

        // Toggles favorite status if logged in, otherwise redirects to the login screen
        binding.btnFavorite.setOnClickListener {
            if (authViewModel.user.value == null) {
                findNavController().navigate(R.id.navigation_login)
            } else {
                viewModel.artwork.value?.let { artwork ->
                    viewModel.toggleFavorite(artwork)
                }
            }
        }
    }

    private fun observeViewModel() {
        viewModel.artwork.observe(viewLifecycleOwner) { artwork ->
            artwork?.let {
                binding.tvArtworkTitle.text = it.title
                binding.tvArtistName.text = it.artist
                binding.tvArtworkYear.text = it.year
                binding.tvVenueName.text = it.venueName
                binding.tvArtworkDescription.text = it.description
                
                binding.ivArtworkImage.load(it.imageUrl) {
                    crossfade(true)
                    placeholder(R.color.border_gray)
                }

                // Sync to Wear OS
                com.example.gallerygo.wear.WearDataManager(requireContext()).syncArtworkDetails(it)
            }
        }

        viewModel.isArtworkFavorited(args.artworkId).observe(viewLifecycleOwner) { isFavorited ->
            if (isFavorited) {
                binding.btnFavorite.setImageResource(android.R.drawable.btn_star_big_on)
                binding.btnFavorite.setColorFilter(requireContext().getColor(R.color.error_red))
            } else {
                binding.btnFavorite.setImageResource(android.R.drawable.btn_star_big_off)
                binding.btnFavorite.setColorFilter(requireContext().getColor(R.color.text_hint))
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clears the view binding reference to prevent memory leaks when the view is destroyed
        _binding = null
    }
}
