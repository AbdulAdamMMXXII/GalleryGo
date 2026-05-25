package com.example.gallerygo.ui.venue

import androidx.lifecycle.*
import com.example.gallerygo.data.local.SavedItemEntity
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.SavedRepository
import com.example.gallerygo.data.repository.VenueRepository
import com.example.gallerygo.model.Artwork
import com.example.gallerygo.model.Venue
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import androidx.lifecycle.asFlow
import androidx.lifecycle.asLiveData

import android.util.Log

/**
 * ViewModel for VenueDetailFragment.
 */
class VenueDetailViewModel(
    private val venueRepository: VenueRepository,
    private val artworkRepository: ArtworkRepository,
    private val savedRepository: SavedRepository
) : ViewModel() {

    // Observable current venue details
    private val _venue = MutableLiveData<Venue?>()
    val venue: LiveData<Venue?> = _venue

    // Observable list of artworks in the venue, enriched with favorite status
    private val _artworks = MutableLiveData<List<Artwork>>(emptyList())
    val artworks: LiveData<List<Artwork>> = _artworks.asFlow().combine(savedRepository.allSavedItems) { artworkList: List<Artwork>, savedItems: List<SavedItemEntity> ->
        val savedIds = savedItems.map { it.id }.toSet()
        artworkList.map { artwork ->
            artwork.copy(isFavorite = savedIds.contains(artwork.documentId))
        }
    }.asLiveData(viewModelScope.coroutineContext)

    private var venueJob: kotlinx.coroutines.Job? = null
    private var artworksJob: kotlinx.coroutines.Job? = null

    /**
     * Checks if a venue is bookmarked locally.
     */
    fun isVenueBookmarked(venueId: String): LiveData<Boolean> = 
        savedRepository.isSaved(venueId).asLiveData()

    /**
     * Loads specific venue information and its associated artworks from Firestore.
     */
    fun loadVenueDetails(venueId: String) {
        // Cancel previous job to ensure only one real-time listener is active
        venueJob?.cancel()
        venueJob = viewModelScope.launch {
            // Fetch venue data asynchronously
            venueRepository.getVenueById(venueId).collectLatest { result ->
                result.onSuccess { venue ->
                    _venue.value = venue
                    if (venue != null) {
                        // Once venue is loaded, fetch its artworks
                        artworksJob?.cancel()
                        artworksJob = viewModelScope.launch {
                            artworkRepository.getArtworksForVenue(venue.documentId, venue.id).collectLatest { artResult ->
                                artResult.onSuccess { list ->
                                    _artworks.value = list
                                    Log.d("VenueDetailViewModel", "Loaded ${list.size} artworks for venue ${venue.name}")
                                }
                                artResult.onFailure { Log.e("VenueDetailViewModel", "Failed to load artworks", it) }
                            }
                        }
                    }
                }
                result.onFailure { Log.e("VenueDetailViewModel", "Failed to load venue", it) }
            }
        }
    }

    /**
     * Toggles the bookmark status for the current venue in the local Room database.
     */
    fun toggleBookmark(venue: Venue) {
        viewModelScope.launch {
            val vId = venue.documentId
            val isCurrentlySaved = savedRepository.isSaved(vId).first()
            if (isCurrentlySaved) {
                // Remove bookmark
                savedRepository.deleteItem(SavedItemEntity(vId, "VENUE", venue.name, venue.location, venue.imageUrl))
            } else {
                // Add bookmark
                savedRepository.saveItem(SavedItemEntity(vId, "VENUE", venue.name, venue.location, venue.imageUrl))
            }
        }
    }

    /**
     * Toggles favorite status for an artwork from the venue's list.
     */
    fun toggleArtworkFavorite(artwork: Artwork) {
        viewModelScope.launch {
            val isCurrentlySaved = savedRepository.isSaved(artwork.documentId).first()
            if (isCurrentlySaved) {
                savedRepository.deleteItem(SavedItemEntity(artwork.documentId, "ARTWORK", artwork.title, artwork.artist, artwork.imageUrl))
            } else {
                savedRepository.saveItem(SavedItemEntity(artwork.documentId, "ARTWORK", artwork.title, artwork.artist, artwork.imageUrl))
            }
        }
    }
}
