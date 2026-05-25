package com.example.gallerygo.ui.events

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gallerygo.data.repository.EventRepository
import com.example.gallerygo.model.Event
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

import android.util.Log

/**
 * ViewModel for EventsFragment.
 */
class EventsViewModel(private val repository: EventRepository) : ViewModel() {

    private val _events = MutableLiveData<List<Event>>()
    val events: LiveData<List<Event>> = _events

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private var eventsJob: kotlinx.coroutines.Job? = null

    /**
     * Loads events from repository based on category.
     */
    fun loadEvents(category: String = "All") {
        eventsJob?.cancel()
        eventsJob = viewModelScope.launch {
            _isLoading.value = true
            // Fetches data stream from repository and updates the UI state reactively
            repository.getEvents(category).collectLatest { result ->
                _isLoading.value = false
                result.onSuccess { list ->
                    _events.value = list
                    Log.d("EventsViewModel", "Loaded ${list.size} events for $category")
                }
                result.onFailure { 
                    _isLoading.value = false
                    Log.e("EventsViewModel", "Failed to load events", it) 
                }
            }
        }
    }
}
