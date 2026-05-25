package com.example.gallerygo.ui.artwork

import androidx.lifecycle.*
import com.example.gallerygo.data.local.SavedItemEntity
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.SavedRepository
import com.example.gallerygo.model.Artwork
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import android.util.Log

/**
 * ViewModel for ArtworkDetailFragment.
 * Manages artwork details and favoriting logic.
 */
class ArtworkDetailViewModel(
    private val artworkRepository: ArtworkRepository,
    private val savedRepository: SavedRepository
) : ViewModel() {

    private val _artwork = MutableLiveData<Artwork?>()
    val artwork: LiveData<Artwork?> = _artwork

    /**
     * Observable for favorite status of the current artwork.
     */
    fun isArtworkFavorited(artworkId: String): LiveData<Boolean> = 
        savedRepository.isSaved(artworkId).asLiveData()

    /**
     * Loads artwork details from the repository.
     */
    fun loadArtworkDetails(artworkId: String) {
        viewModelScope.launch {
            artworkRepository.getArtworkById(artworkId).collectLatest { result ->
                result.onSuccess { _artwork.value = it }
                result.onFailure { Log.e("ArtworkDetailViewModel", "Failed to load artwork", it) }
            }
        }
    }

    /**
     * Toggles the favorite status for the current artwork.
     */
    fun toggleFavorite(artwork: Artwork) {
        viewModelScope.launch {
            val artId = artwork.documentId
            // Check if already saved in Room
            val isCurrentlySaved = savedRepository.isSaved(artId).first()
            if (isCurrentlySaved) {
                savedRepository.deleteItem(SavedItemEntity(artId, "ARTWORK", artwork.title, artwork.artist, artwork.imageUrl))
            } else {
                savedRepository.saveItem(SavedItemEntity(artId, "ARTWORK", artwork.title, artwork.artist, artwork.imageUrl))
            }
        }
    }
}
