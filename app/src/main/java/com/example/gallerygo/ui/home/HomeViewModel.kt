package com.example.gallerygo.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gallerygo.data.repository.VenueRepository
import com.example.gallerygo.model.Venue
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

import android.util.Log

/**
 * ViewModel for the HomeFragment.
 */
class HomeViewModel(
    private val venueRepository: VenueRepository
) : ViewModel() {

    // Observable list of venues for the Home screen
    private val _featuredVenues = MutableLiveData<List<Venue>>()
    val featuredVenues: LiveData<List<Venue>> = _featuredVenues

    // State for showing a progress bar during data fetch
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    init {
        // Fetch data immediately when the ViewModel is created
        fetchData()
    }

    /**
     * Public refresh method to trigger data reload.
     */
    fun refresh() {
        fetchData()
    }

    /**
     * Triggers the real-time data fetching process from the VenueRepository.
     */
    private fun fetchData() {
        viewModelScope.launch {
            _isLoading.value = true
            
            // Collect venue updates from Firestore using a Kotlin Flow
            venueRepository.getAllVenues().collectLatest { result ->
                _isLoading.value = false
                result.onSuccess { venues ->
                    // Update the UI with the retrieved venues
                    _featuredVenues.value = venues
                    Log.d("HomeViewModel", "Received ${venues.size} venues from Firestore")
                }
                result.onFailure { e ->
                    Log.e("HomeViewModel", "Failed to fetch venues", e)
                }
            }
        }
    }
}
