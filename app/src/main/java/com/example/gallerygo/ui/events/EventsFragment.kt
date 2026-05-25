package com.example.gallerygo.ui.events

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
import com.example.gallerygo.data.repository.EventRepository
import com.example.gallerygo.databinding.FragmentEventsBinding
import com.example.gallerygo.ui.adapter.EventAdapter
import com.google.android.material.chip.Chip

/**
 * EventsFragment displays a filterable list of upcoming events.
 */
class EventsFragment : Fragment() {

    private var _binding: FragmentEventsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: EventsViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return EventsViewModel(EventRepository(null)) as T
            }
        }
    }

    private lateinit var eventAdapter: EventAdapter

    // Inflates the fragment layout and initializes the user interface view tree
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Generates the binding hierarchy references for safe layout view access
        _binding = FragmentEventsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupFilters()
        observeViewModel()
        
        viewModel.loadEvents()
    }

    private fun setupRecyclerView() {
        eventAdapter = EventAdapter { event ->
            // If event has a venueId, we can navigate to venue detail
            event.venueId?.let { vId ->
                val bundle = bundleOf("venueId" to vId)
                findNavController().navigate(R.id.action_events_to_venueDetail, bundle)
            }
        }
        binding.rvEvents.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = eventAdapter
        }
    }

    private fun setupFilters() {
        binding.chipGroupCategories.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val chip = group.findViewById<Chip>(checkedIds.first())
                val category = chip.text.toString()
                viewModel.loadEvents(category)
            } else {
                viewModel.loadEvents("All")
            }
        }
    }

    private fun observeViewModel() {
        viewModel.events.observe(viewLifecycleOwner) { list ->
            Log.d("EventsFragment", "Updating UI with ${list.size} events")
            eventAdapter.submitList(list)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Clears the view binding reference to prevent memory leaks when the view is destroyed
        _binding = null
    }
}
