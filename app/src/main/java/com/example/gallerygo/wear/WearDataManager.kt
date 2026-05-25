package com.example.gallerygo.wear

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.example.gallerygo.model.Artwork
import com.example.gallerygo.model.Venue

/**
 * Manages data synchronization with the Wear OS app.
 */
class WearDataManager(context: Context) {
    private val dataClient = Wearable.getDataClient(context)

    // Syncs artwork data to Wear OS using the Data Layer API
    fun syncArtworkDetails(artwork: Artwork) {
        // Loads artwork attributes and current timestamp into a data map request
        val request = PutDataMapRequest.create("/artwork_detail").apply {
            dataMap.putString("title", artwork.title)
            dataMap.putString("artist", artwork.artist)
            dataMap.putString("year", artwork.year)
            dataMap.putString("description", artwork.description)
            dataMap.putString("imageUrl", artwork.imageUrl)
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()

        // Sends data payload and logs the success or failure status
        dataClient.putDataItem(request)
            .addOnSuccessListener { Log.d("WearDataManager", "Artwork details synced") }
            .addOnFailureListener { e -> Log.e("WearDataManager", "Sync failed", e) }
    }

    fun syncVenueDetails(venue: Venue) {
        val request = PutDataMapRequest.create("/venue_info").apply {
            dataMap.putString("name", venue.name)
            dataMap.putString("hours", venue.openingHours ?: "N/A")
            dataMap.putString("distance", venue.distance)
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()

        dataClient.putDataItem(request)
            .addOnSuccessListener { Log.d("WearDataManager", "Venue details synced") }
            .addOnFailureListener { e -> Log.e("WearDataManager", "Venue sync failed", e) }
    }

    fun syncAudioState(title: String, currentTime: String, totalTime: String, isPlaying: Boolean, progress: Float) {
        val request = PutDataMapRequest.create("/audio_guide").apply {
            dataMap.putString("title", title)
            dataMap.putString("currentTime", currentTime)
            dataMap.putString("totalTime", totalTime)
            dataMap.putBoolean("isPlaying", isPlaying)
            dataMap.putFloat("progress", progress)
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()

        dataClient.putDataItem(request)
            .addOnSuccessListener { Log.d("WearDataManager", "Audio state synced: $title ($currentTime) - $progress%") }
            .addOnFailureListener { e -> Log.e("WearDataManager", "Audio sync failed", e) }
    }

    fun syncNearbyVenues(venues: List<Venue>) {
        val request = PutDataMapRequest.create("/nearby_venues").apply {
            val venueStrings = venues.take(5).map { "${it.name}|${it.distance ?: "Nearby"}" }
            dataMap.putStringArray("venues", venueStrings.toTypedArray())
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()

        dataClient.putDataItem(request)
            .addOnSuccessListener { Log.d("WearDataManager", "Nearby venues synced") }
            .addOnFailureListener { e -> Log.e("WearDataManager", "Nearby sync failed", e) }
    }
}
