package com.example.gallerygo.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.VenueRepository
import com.example.gallerygo.data.repository.SavedRepository

/**
 * Factory for creating SearchViewModel.
 */
class SearchViewModelFactory(
    private val venueRepository: VenueRepository,
    private val artworkRepository: ArtworkRepository,
    private val savedRepository: SavedRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SearchViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SearchViewModel(venueRepository, artworkRepository, savedRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
