package com.example.gallerygo.data.repository

import android.util.Log
import com.example.gallerygo.model.Track
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

/**
 * Repository for managing audio tracks.
 */
class TrackRepository(private val firestore: FirebaseFirestore? = null) {

    private fun getDb(): FirebaseFirestore {
        return firestore ?: FirebaseFirestore.getInstance()
    }

    /**
     * Fetches all audio tracks from the top-level collection using a real-time listener.
     */
    fun getAllTracks() = callbackFlow {
        Log.d("TrackRepository", "Starting real-time listener for all tracks")
        val listener = getDb().collection("tracks")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("TrackRepository", "Error listening to all tracks", error)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    Log.d("TrackRepository", "Snapshot received with ${snapshot.size()} documents from collection 'tracks'")
                    val tracks = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(Track::class.java)
                        } catch (e: Exception) {
                            Log.e("TrackRepository", "Mapping failed for track ${doc.id}", e)
                            null
                        }
                    }
                    Log.d("TrackRepository", "Successfully mapped ${tracks.size} tracks")
                    trySend(Result.success(tracks))
                }
            }
        awaitClose { 
            Log.d("TrackRepository", "Closing listener for all tracks")
            listener.remove() 
        }
    }

    /**
     * Fetches audio guide tracks for a specific artwork using a real-time listener.
     * This version checks both a sub-collection and a top-level query for flexibility.
     */
    fun getAudioTracks(artworkId: String) = callbackFlow {
        Log.d("TrackRepository", "Starting real-time listener for tracks of artwork $artworkId")
        
        var lastSubTracks = listOf<Track>()
        var lastTopTracks = listOf<Track>()

        fun emitCombined() {
            val combined = (lastSubTracks + lastTopTracks)
                .distinctBy { if (it.id.isNotBlank()) it.id else it.documentId }
                .sortedBy { it.number }
            trySend(Result.success(combined))
        }

        // Listen to the sub-collection: artworks/{artworkId}/tracks
        val subListener = getDb().collection("artworks")
            .document(artworkId)
            .collection("tracks")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("TrackRepository", "Sub-collection error for $artworkId", error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    lastSubTracks = snapshot.documents.mapNotNull { it.toObject(Track::class.java) }
                    emitCombined()
                }
            }

        // Listen to the top-level collection: tracks where artworkId == artworkId
        val topListener = getDb().collection("tracks")
            .whereEqualTo("artworkId", artworkId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("TrackRepository", "Top-level error for $artworkId", error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    lastTopTracks = snapshot.documents.mapNotNull { it.toObject(Track::class.java) }
                    emitCombined()
                }
            }

        awaitClose { 
            Log.d("TrackRepository", "Closing listeners for tracks of artwork $artworkId")
            subListener.remove() 
            topListener.remove()
        }
    }
}
