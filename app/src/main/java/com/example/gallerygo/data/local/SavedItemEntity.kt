package com.example.gallerygo.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a saved item (Venue or Artwork) for offline access.
 */
@Entity(tableName = "saved_items")
data class SavedItemEntity(
    @PrimaryKey val id: String,
    val type: String, // "VENUE" or "ARTWORK"
    val name: String,
    val subtext: String, // Location for venues, Artist for artworks
    val imageUrl: String,
    val timestamp: Long = System.currentTimeMillis()
)
