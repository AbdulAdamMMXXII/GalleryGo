package com.example.gallerygo.ui.artwork

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.SavedRepository

/**
 * Factory for creating ArtworkDetailViewModel with required repositories.
 */
class ArtworkDetailViewModelFactory(
    private val artworkRepository: ArtworkRepository,
    private val savedRepository: SavedRepository
) : ViewModelProvider.Factory {
    // Instantiates and returns the specific ViewModel class with its required dependency repositories
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ArtworkDetailViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ArtworkDetailViewModel(artworkRepository, savedRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
