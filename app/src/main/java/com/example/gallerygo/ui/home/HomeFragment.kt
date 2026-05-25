package com.example.gallerygo.ui.home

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
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gallerygo.R
import com.example.gallerygo.data.repository.VenueRepository
import com.example.gallerygo.databinding.FragmentHomeBinding
import com.example.gallerygo.ui.adapter.VenueCardAdapter

/**
 * HomeFragment displays a search bar and a horizontal carousel of featured venues.
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repository = VenueRepository(null)
                return HomeViewModel(repository) as T
            }
        }
    }

    private lateinit var venueAdapter: VenueCardAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupNavigation()
        observeViewModel()
    }

    /**
     * Public method to refresh the data in this fragment.
     */
    fun refreshData() {
        viewModel.refresh()
        // Optionally scroll to top
        binding.rvFeaturedVenues.smoothScrollToPosition(0)
    }

    private fun setupNavigation() {
        // Search bar click
        binding.btnSearch.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_search)
        }

        // Nearby Venues click
        binding.cvNearbyVenues.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_map)
        }

        // Upcoming Events click
        binding.cvUpcomingEvents.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_events)
        }

        // See all venues
        binding.tvSeeAllVenues.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_search)
        }
    }

    private fun setupRecyclerView() {
        venueAdapter = VenueCardAdapter { venue ->
            // Navigate to Venue Detail with arguments - using documentId for real-time fetch
            val bundle = bundleOf("venueId" to venue.documentId)
            findNavController().navigate(R.id.action_home_to_venueDetail, bundle)
        }
        binding.rvFeaturedVenues.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = venueAdapter
        }
    }

    private fun observeViewModel() {
        viewModel.featuredVenues.observe(viewLifecycleOwner) { venues ->
            Log.d("HomeFragment", "Updating UI with ${venues.size} venues")
            venueAdapter.submitList(venues)
        }
        
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.pbHome.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clears the view binding reference to prevent memory leaks when the view is destroyed
        _binding = null
    }
}
