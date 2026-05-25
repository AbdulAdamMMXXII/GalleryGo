package com.example.gallerygo.ui.venue

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.GridLayoutManager
import coil.load
import com.example.gallerygo.R
import com.example.gallerygo.data.local.AppDatabase
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.SavedRepository
import com.example.gallerygo.data.repository.VenueRepository
import com.example.gallerygo.databinding.FragmentVenueDetailBinding
import com.example.gallerygo.ui.adapter.ArtworkAdapter
import com.example.gallerygo.ui.auth.AuthViewModel
import com.google.android.material.chip.Chip
import com.google.android.material.tabs.TabLayout

/**
 * Fragment displaying detailed information about a Venue, including its artworks.
 */
class VenueDetailFragment : Fragment() {

    private var _binding: FragmentVenueDetailBinding? = null
    private val binding get() = _binding!!

    private val args: VenueDetailFragmentArgs by navArgs()
    private val authViewModel: AuthViewModel by activityViewModels()

    // Retrieves venue-specific data and associated artworks from Firestore
    private val viewModel: VenueDetailViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = AppDatabase.getDatabase(requireContext())
                return VenueDetailViewModel(
                    VenueRepository(null),
                    ArtworkRepository(null),
                    SavedRepository(db.savedItemDao())
                ) as T
            }
        }
    }

    private lateinit var artworkAdapter: ArtworkAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVenueDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbar()
        setupRecyclerView()
        setupTabs()
        observeViewModel()
        
        viewModel.loadVenueDetails(args.venueId)
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupRecyclerView() {
        artworkAdapter = ArtworkAdapter(
            onItemClick = { artwork ->
                val bundle = bundleOf("artworkId" to artwork.documentId)
                findNavController().navigate(R.id.action_venueDetail_to_artworkDetail, bundle)
            },
            onFavoriteClick = { artwork ->
                if (authViewModel.user.value == null) {
                    findNavController().navigate(R.id.navigation_login)
                } else {
                    viewModel.toggleArtworkFavorite(artwork)
                }
            }
        )
        binding.rvArtworks.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = artworkAdapter
        }
    }

    private fun setupTabs() {
        binding.venueTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> {
                        binding.llOverview.visibility = View.VISIBLE
                        binding.rvArtworks.visibility = View.GONE
                        binding.llVisitInfo.visibility = View.GONE
                    }
                    1 -> {
                        binding.llOverview.visibility = View.GONE
                        binding.rvArtworks.visibility = View.VISIBLE
                        binding.llVisitInfo.visibility = View.GONE
                    }
                    2 -> {
                        binding.llOverview.visibility = View.GONE
                        binding.rvArtworks.visibility = View.GONE
                        binding.llVisitInfo.visibility = View.VISIBLE
                    }
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun observeViewModel() {
        viewModel.venue.observe(viewLifecycleOwner) { venue ->
            venue?.let {
                binding.tvVenueName.text = it.name
                binding.tvVenueCategory.text = it.category
                binding.tvDescription.text = it.description
                binding.tvAddress.text = it.address ?: it.location
                binding.tvOpeningHours.text = it.openingHours ?: "N/A"
                binding.tvContact.text = it.contact ?: "N/A"
                
                // Dynamically populate tags
                binding.cgTags.removeAllViews()
                it.tags.forEach { tag ->
                    val chip = Chip(requireContext())
                    chip.text = tag
                    chip.isClickable = false
                    chip.setChipIconResource(
                        when (tag.lowercase()) {
                            "accessible" -> android.R.drawable.ic_menu_directions
                            "audio guide" -> android.R.drawable.ic_lock_silent_mode_off
                            else -> android.R.drawable.ic_menu_myplaces
                        }
                    )
                    binding.cgTags.addView(chip)
                }

                // Loading the hero image
                binding.ivVenueHero.load(it.imageUrl) {
                    crossfade(true)
                    placeholder(R.color.border_gray)
                    error(R.color.border_gray)
                }

                // Sync to Wear OS
                com.example.gallerygo.wear.WearDataManager(requireContext()).syncVenueDetails(it)

                binding.btnAudioGuide.setOnClickListener {
                    // Navigate to the Artworks tab to let user choose a track
                    binding.venueTabs.getTabAt(1)?.select()
                }

                binding.btnBookmark.setOnClickListener {
                    if (authViewModel.user.value == null) {
                        findNavController().navigate(R.id.navigation_login)
                    } else {
                        viewModel.toggleBookmark(venue)
                    }
                }
            }
        }

        viewModel.artworks.observe(viewLifecycleOwner) { artworks ->
            Log.d("VenueDetailFragment", "Updating artworks list with ${artworks.size} items")
            artworkAdapter.submitList(artworks)
        }

        viewModel.isVenueBookmarked(args.venueId).observe(viewLifecycleOwner) { isBookmarked ->
            if (isBookmarked) {
                binding.btnBookmark.setImageResource(android.R.drawable.btn_star_big_on)
                binding.btnBookmark.setColorFilter(requireContext().getColor(R.color.error_red))
            } else {
                binding.btnBookmark.setImageResource(android.R.drawable.btn_star_big_off)
                binding.btnBookmark.setColorFilter(requireContext().getColor(R.color.white))
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clears the view binding reference to prevent memory leaks when the view is destroyed
        _binding = null
    }
}
