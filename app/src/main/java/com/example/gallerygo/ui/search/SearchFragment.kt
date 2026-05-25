package com.example.gallerygo.ui.search

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gallerygo.R
import com.example.gallerygo.data.local.AppDatabase
import com.example.gallerygo.databinding.FragmentSearchBinding
import com.example.gallerygo.ui.adapter.ArtworkAdapter
import com.example.gallerygo.ui.adapter.VenueRowAdapter
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.VenueRepository
import com.example.gallerygo.data.repository.SavedRepository
import com.example.gallerygo.ui.auth.AuthViewModel

/**
 * SearchFragment handles venue and artwork searching.
 */
class SearchFragment : Fragment() {
    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels()

    private val viewModel: SearchViewModel by viewModels {
        val database = AppDatabase.getDatabase(requireContext())
        SearchViewModelFactory(
            VenueRepository(),
            ArtworkRepository(),
            SavedRepository(database.savedItemDao())
        )
    }

    private lateinit var venueAdapter: VenueRowAdapter
    private lateinit var artworkAdapter: ArtworkAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        setupSearchInput()
        observeViewModel()
        
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    // Initializes list configurations and view handling for the search screen
    private fun setupRecyclerViews() {
        // Sets up venue clicks to bundle the unique document ID and open details
        venueAdapter = VenueRowAdapter { venue ->
            val bundle = bundleOf("venueId" to venue.documentId)
            findNavController().navigate(R.id.action_search_to_venueDetail, bundle)
        }
        // Configures artwork click directions and checks auth state for bookmarking
        artworkAdapter = ArtworkAdapter(
            onItemClick = { artwork ->
                val bundle = bundleOf("artworkId" to artwork.documentId)
                findNavController().navigate(R.id.action_search_to_artworkDetail, bundle)
            },
            onFavoriteClick = { artwork ->
                if (authViewModel.user.value == null) {
                    findNavController().navigate(R.id.navigation_login)
                } else {
                    viewModel.toggleArtworkFavorite(artwork)
                }
            }
        )

        binding.rvSearchVenues.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = venueAdapter
        }
        binding.rvSearchArtworks.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = artworkAdapter
        }
    }

    // Configures the search input text listeners and clear button actions
    private fun setupSearchInput() {
        // Triggers query updates and adjusts view visibilities whenever typing occurs
        binding.etSearch.doAfterTextChanged { text ->
            val query = text.toString()
            viewModel.performSearch(query)

            // Toggles search cleanup and popular suggestion layouts based on query state
            binding.btnClear.visibility = if (query.isEmpty()) View.GONE else View.VISIBLE
            binding.llPopularSearches.visibility = if (query.isEmpty()) View.VISIBLE else View.GONE
        }

        // Resets the search text box input value to empty when clicked
        binding.btnClear.setOnClickListener {
            binding.etSearch.text.clear()
        }
    }

    private fun observeViewModel() {
        viewModel.venueResults.observe(viewLifecycleOwner) { venues ->
            Log.d("SearchFragment", "Updating venues: ${venues.size}")
            binding.tvVenuesHeading.text = "Venues (${venues.size})"
            venueAdapter.submitList(venues)
            updateResultsVisibility()
        }

        viewModel.artworkResults.observe(viewLifecycleOwner) { artworks ->
            Log.d("SearchFragment", "Updating artworks: ${artworks.size}")
            binding.tvArtworksHeading.text = "Artworks (${artworks.size})"
            artworkAdapter.submitList(artworks)
            updateResultsVisibility()
        }
        
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            // Use progress bar if needed, or just let results update
        }
    }

    private fun updateResultsVisibility() {
        val hasResults = (viewModel.venueResults.value?.isNotEmpty() == true) || 
                         (viewModel.artworkResults.value?.isNotEmpty() == true)
        
        binding.llSearchResults.visibility = if (hasResults) View.VISIBLE else View.GONE
        binding.llNoResults.visibility = if (!hasResults && binding.etSearch.text.isNotEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clears the view binding reference to prevent memory leaks when the view is destroyed
        _binding = null
    }
}
