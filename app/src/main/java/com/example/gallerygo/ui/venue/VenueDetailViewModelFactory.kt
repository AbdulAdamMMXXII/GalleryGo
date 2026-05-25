package com.example.gallerygo.ui.venue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.SavedRepository
import com.example.gallerygo.data.repository.VenueRepository

/**
 * Factory for creating VenueDetailViewModel with required repositories.
 */
class VenueDetailViewModelFactory(
    private val venueRepository: VenueRepository,
    private val artworkRepository: ArtworkRepository,
    private val savedRepository: SavedRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(VenueDetailViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return VenueDetailViewModel(venueRepository, artworkRepository, savedRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
