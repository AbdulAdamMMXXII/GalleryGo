package com.example.gallerygo.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.gallerygo.data.repository.VenueRepository

/**
 * Factory for creating HomeViewModel with repositories.
 */
class HomeViewModelFactory(
    private val venueRepository: VenueRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(venueRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
