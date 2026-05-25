package com.example.gallerygo.ui.audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.TrackRepository

/**
 * Factory for creating AudioGuideViewModel.
 */
class AudioGuideViewModelFactory(
    private val artworkRepository: ArtworkRepository,
    private val trackRepository: TrackRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AudioGuideViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AudioGuideViewModel(artworkRepository, trackRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
