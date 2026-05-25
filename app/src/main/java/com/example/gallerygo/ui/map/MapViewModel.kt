package com.example.gallerygo.ui.map

import androidx.lifecycle.*
import com.example.gallerygo.data.repository.VenueRepository
import com.example.gallerygo.model.Venue
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MapViewModel(private val repository: VenueRepository) : ViewModel() {
    private val _venues = MutableLiveData<List<Venue>>()
    val venues: LiveData<List<Venue>> = _venues

    private var userLocation: android.location.Location? = null

    fun refresh() {
        loadVenues()
    }

    fun loadVenues() {
        viewModelScope.launch {
            repository.getAllVenues().collectLatest { result ->
                result.onSuccess { list ->
                    _venues.value = sortVenues(list)
                }
            }
        }
    }

    fun updateUserLocation(location: android.location.Location) {
        userLocation = location
        _venues.value?.let {
            _venues.value = sortVenues(it)
        }
    }

    private fun sortVenues(list: List<Venue>): List<Venue> {
        val loc = userLocation
        return if (loc != null) {
            // Sort: Birmingham first, then London, then by distance
            list.sortedWith(
                compareByDescending<Venue> { it.name.contains("Birmingham", ignoreCase = true) }
                .thenByDescending { it.name.contains("London", ignoreCase = true) || it.location.contains("London", ignoreCase = true) }
                .thenBy { venue ->
                    val venueLoc = android.location.Location("").apply {
                        latitude = venue.latitude ?: 0.0
                        longitude = venue.longitude ?: 0.0
                    }
                    loc.distanceTo(venueLoc)
                }
            )
        } else {
            // Priority for Birmingham, then London
            list.sortedWith(
                compareByDescending<Venue> { it.name.contains("Birmingham", ignoreCase = true) }
                .thenByDescending { it.name.contains("London", ignoreCase = true) || it.location.contains("London", ignoreCase = true) }
            )
        }
    }
}

class MapViewModelFactory(private val repository: VenueRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MapViewModel(repository) as T
    }
}
