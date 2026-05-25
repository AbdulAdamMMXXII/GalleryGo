package com.example.gallerygo.ui.saved

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gallerygo.data.local.AppDatabase
import com.example.gallerygo.data.repository.SavedRepository
import com.example.gallerygo.databinding.FragmentSavedBinding
import androidx.core.os.bundleOf
import androidx.navigation.fragment.findNavController
import com.example.gallerygo.R
import com.example.gallerygo.ui.adapter.SavedItemAdapter

/**
 * SavedFragment displays user's bookmarked venues and artworks.
 * Uses Room for local persistence.
 */
class SavedFragment : Fragment() {
    private var _binding: FragmentSavedBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SavedViewModel by viewModels {
        val database = AppDatabase.getDatabase(requireContext())
        SavedViewModelFactory(SavedRepository(database.savedItemDao()))
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSavedBinding.inflate(inflater, container, false)
        return binding.root
    }

    private lateinit var adapter: SavedItemAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupTabs()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        // Initialize adapter with click listeners for deletion and navigation
        adapter = SavedItemAdapter(
            items = emptyList(),
            onDeleteClick = { item -> viewModel.deleteSavedItem(item) },
            onItemClick = { item ->
                // Dynamically navigate to either Venue or Artwork detail based on item type
                val bundle = bundleOf(
                    if (item.type == "VENUE") "venueId" to item.id 
                    else "artworkId" to item.id
                )
                val actionId = if (item.type == "VENUE") 
                    R.id.action_navigation_saved_to_navigation_venue_detail
                else 
                    R.id.action_navigation_saved_to_navigation_artwork_detail
                
                findNavController().navigate(actionId, bundle)
            }
        )
        binding.rvSavedItems.layoutManager = LinearLayoutManager(context)
        binding.rvSavedItems.adapter = adapter
    }

    private fun setupTabs() {
        binding.tabLayout.addOnTabSelectedListener(object : com.google.android.material.tabs.TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: com.google.android.material.tabs.TabLayout.Tab?) {
                filterItems()
            }
            override fun onTabUnselected(tab: com.google.android.material.tabs.TabLayout.Tab?) {}
            override fun onTabReselected(tab: com.google.android.material.tabs.TabLayout.Tab?) {}
        })
    }

    private fun observeViewModel() {
        viewModel.savedItems.observe(viewLifecycleOwner) { items ->
            filterItems()
        }
    }

    /**
     * Filters the local database items based on the selected tab (Venues/Artworks).
     */
    private fun filterItems() {
        val allItems = viewModel.savedItems.value ?: emptyList()
        val selectedTab = binding.tabLayout.selectedTabPosition
        val filtered = if (selectedTab == 0) {
            allItems.filter { it.type == "VENUE" }
        } else {
            allItems.filter { it.type == "ARTWORK" }
        }

        // Show empty state UI if no items are found for the category
        if (filtered.isEmpty()) {
            binding.llEmptyState.visibility = View.VISIBLE
            binding.rvSavedItems.visibility = View.GONE
        } else {
            binding.llEmptyState.visibility = View.GONE
            binding.rvSavedItems.visibility = View.VISIBLE
            adapter.updateItems(filtered)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clears the view binding reference to prevent memory leaks when the view is destroyed
        _binding = null
    }
}
