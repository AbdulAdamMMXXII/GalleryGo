package com.example.gallerygo.ui.saved

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.gallerygo.data.local.SavedItemEntity
import com.example.gallerygo.data.repository.SavedRepository
import kotlinx.coroutines.launch

/**
 * ViewModel for SavedFragment.
 * Observes local Room database for saved venues and artworks.
 */
class SavedViewModel(private val repository: SavedRepository) : ViewModel() {

    // Automatically updates when database changes
    val savedItems: LiveData<List<SavedItemEntity>> = repository.allSavedItems.asLiveData()

    /**
     * Deletes a saved item from the local database.
     */
    fun deleteSavedItem(item: SavedItemEntity) {
        viewModelScope.launch {
            repository.deleteItem(item)
        }
    }
}
