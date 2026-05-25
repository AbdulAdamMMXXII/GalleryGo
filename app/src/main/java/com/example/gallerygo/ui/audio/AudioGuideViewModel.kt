package com.example.gallerygo.ui.audio

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gallerygo.data.repository.ArtworkRepository
import com.example.gallerygo.data.repository.TrackRepository
import com.example.gallerygo.model.Artwork
import com.example.gallerygo.model.Track
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

import android.util.Log

/**
 * ViewModel for AudioGuideFragment.
 */
class AudioGuideViewModel(
    private val artworkRepository: ArtworkRepository,
    private val trackRepository: TrackRepository
) : ViewModel() {

    // Current artwork being listened to
    private val _artwork = MutableLiveData<Artwork?>()
    val artwork: LiveData<Artwork?> = _artwork

    // List of audio tracks (sections) for the guide
    private val _tracks = MutableLiveData<List<Track>>()
    val tracks: LiveData<List<Track>> = _tracks

    // Current playing track index
    private val _currentTrackIndex = MutableLiveData<Int>(0)
    val currentTrackIndex: LiveData<Int> = _currentTrackIndex

    // Loading state for the tracks and artwork details
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private var loadJob: kotlinx.coroutines.Job? = null

    /**
     * Updates track status to highlight which one is currently active in the UI.
     */
    private fun updateTracksWithActiveStatus(activeIndex: Int) {
        val currentList = _tracks.value ?: return
        val updatedList = currentList.mapIndexed { index, track ->
            track.copy(isActive = index == activeIndex)
        }
        _tracks.value = updatedList
    }

    /**
     * Loads artwork details and its associated audio tracks using real-time Firestore listeners.
     */
    fun loadArtworkAndTracks(artworkId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            
            // Load artwork details asynchronously
            launch {
                artworkRepository.getArtworkById(artworkId).collectLatest { result ->
                    result.onSuccess { _artwork.value = it }
                }
            }
            
            // Load associated audio tracks asynchronously
            launch {
                trackRepository.getAudioTracks(artworkId).collectLatest { result ->
                    _isLoading.value = false
                    result.onSuccess { list ->
                        val currentIndex = _currentTrackIndex.value ?: 0
                        // Map tracks to include active playing status
                        val updatedList = list.mapIndexed { index, track ->
                            track.copy(isActive = index == currentIndex)
                        }
                        _tracks.value = updatedList
                        Log.d("AudioGuideViewModel", "Loaded ${list.size} tracks for artwork $artworkId")
                    }
                    result.onFailure { 
                        _isLoading.value = false
                        Log.e("AudioGuideViewModel", "Failed to load tracks", it) 
                    }
                }
            }
        }
    }

    /**
     * Updates the current track pointer and refreshes the list active states.
     */
    fun setCurrentTrack(index: Int) {
        _currentTrackIndex.value = index
        updateTracksWithActiveStatus(index)
    }
}
