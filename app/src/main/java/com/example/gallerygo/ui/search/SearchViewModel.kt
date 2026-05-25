package com.example.gallerygo.ui.search

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gallerygo.data.repository.VenueRepository
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.SavedRepository
import com.example.gallerygo.data.local.SavedItemEntity
import com.example.gallerygo.model.Venue
import com.example.gallerygo.model.Artwork
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.lifecycle.asFlow
import androidx.lifecycle.asLiveData

import android.util.Log

/**
 * ViewModel for SearchFragment.
 */
class SearchViewModel(
    private val venueRepository: VenueRepository,
    private val artworkRepository: ArtworkRepository,
    private val savedRepository: SavedRepository
) : ViewModel() {

    // Filtered results for venues
    private val _venueResults = MutableLiveData<List<Venue>>(emptyList())
    val venueResults: LiveData<List<Venue>> = _venueResults

    // Filtered results for artworks, combined with their favorite status from Room
    private val _artworkResults = MutableLiveData<List<Artwork>>(emptyList())
    val artworkResults: LiveData<List<Artwork>> = _artworkResults.asFlow()
        .combine(savedRepository.allSavedItems) { artworkList, savedItems ->
            // Map Firestore artworks to include whether they are bookmarked locally
            val savedIds = savedItems.map { it.id }.toSet()
            artworkList.map { artwork ->
                artwork.copy(isFavorite = savedIds.contains(artwork.documentId))
            }
        }.asLiveData(viewModelScope.coroutineContext)

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private var venuesFirstLoad = false
    private var artworksFirstLoad = false
    
    // Local cache of all data for fast, client-side filtering without extra network calls
    private var allVenues: List<Venue> = emptyList()
    private var allArtworks: List<Artwork> = emptyList()
    private var currentQuery: String = ""

    private var venuesJob: kotlinx.coroutines.Job? = null
    private var artworksJob: kotlinx.coroutines.Job? = null

    init {
        // Start loading all searchable content
        loadInitialData()
    }

    /**
     * Loads venues and artworks from Firestore to enable fast local searching.
     */
    private fun loadInitialData() {
        _isLoading.value = true

        // Load venues asynchronously
        venuesJob?.cancel()
        venuesJob = viewModelScope.launch {
            venueRepository.getAllVenues().collectLatest { result ->
                venuesFirstLoad = true
                result.onSuccess {
                    allVenues = it
                    Log.d("SearchViewModel", "Loaded ${allVenues.size} venues for search")
                    checkLoadingComplete()
                    performSearch(currentQuery)
                }
                result.onFailure {
                    Log.e("SearchViewModel", "Search venues load failed", it)
                    checkLoadingComplete()
                }
            }
        }
        
        // Load artworks asynchronously
        artworksJob?.cancel()
        artworksJob = viewModelScope.launch {
            artworkRepository.getAllArtworks().collectLatest { result ->
                artworksFirstLoad = true
                result.onSuccess { 
                    allArtworks = it 
                    Log.d("SearchViewModel", "Loaded ${allArtworks.size} artworks for search")
                    checkLoadingComplete()
                    performSearch(currentQuery)
                }
                result.onFailure { 
                    Log.e("SearchViewModel", "Search artworks load failed", it)
                    checkLoadingComplete()
                }
            }
        }
    }

    /**
     * Checks if both datasets have finished their initial load.
     */
    private fun checkLoadingComplete() {
        if (venuesFirstLoad && artworksFirstLoad) {
            _isLoading.value = false
        }
    }

    /**
     * Performs a client-side search across both venues and artworks.
     * Case-insensitive matching on names, titles, locations, and artists.
     */
    fun performSearch(query: String) {
        currentQuery = query
        if (query.isBlank()) {
            _venueResults.value = allVenues
            _artworkResults.value = allArtworks
            return
        }

        val lowerQuery = query.trim().lowercase()

        // Filter Venues based on name, location, or category
        val filteredVenues = allVenues.filter {
            it.name.lowercase().contains(lowerQuery) || 
            it.location.lowercase().contains(lowerQuery) ||
            it.category.lowercase().contains(lowerQuery) ||
            it.tags.any { tag -> tag.lowercase().contains(lowerQuery) }
        }

        // Filter Artworks based on title, artist, or venue name
        val filteredArtworks = allArtworks.filter {
            it.title.lowercase().contains(lowerQuery) || 
            it.artist.lowercase().contains(lowerQuery) ||
            it.venueName.lowercase().contains(lowerQuery)
        }

        _venueResults.value = filteredVenues
        _artworkResults.value = filteredArtworks
    }

    /**
     * Toggles the favorite status of an artwork in the local Room database.
     */
    fun toggleArtworkFavorite(artwork: Artwork) {
        viewModelScope.launch {
            val isCurrentlySaved = savedRepository.isSaved(artwork.documentId).first()
            if (isCurrentlySaved) {
                // Remove from local storage
                savedRepository.deleteItem(SavedItemEntity(artwork.documentId, "ARTWORK", artwork.title, artwork.artist, artwork.imageUrl))
            } else {
                // Save to local storage
                savedRepository.saveItem(SavedItemEntity(artwork.documentId, "ARTWORK", artwork.title, artwork.artist, artwork.imageUrl))
            }
        }
    }
}
