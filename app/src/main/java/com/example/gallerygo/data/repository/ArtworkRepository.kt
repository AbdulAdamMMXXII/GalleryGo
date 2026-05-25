package com.example.gallerygo.data.repository

import android.util.Log
import com.example.gallerygo.model.Artwork
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.flow

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

/**
 * Repository for fetching artwork data from Firestore.
 */
class ArtworkRepository(private val firestore: FirebaseFirestore? = null) {

    private fun getDb() = firestore ?: FirebaseFirestore.getInstance()

    /**
     * Fetches all artworks using a real-time listener.
     */
    fun getAllArtworks() = callbackFlow {
        Log.d("ArtworkRepository", "Starting real-time listener for all artworks")
        val listener = getDb().collection("artworks")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ArtworkRepository", "Error listening to all artworks", error)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    Log.d("ArtworkRepository", "Snapshot received with ${snapshot.size()} documents from collection 'artworks'")
                    val artworks = snapshot.documents.mapNotNull { doc ->
                        try {
                            val artwork = doc.toObject(Artwork::class.java)
                            if (artwork == null) {
                                Log.w("ArtworkRepository", "Document ${doc.id} could not be mapped to Artwork")
                            }
                            artwork
                        } catch (e: Exception) {
                            Log.e("ArtworkRepository", "Mapping failed for artwork ${doc.id}. Data: ${doc.data}", e)
                            null
                        }
                    }
                    Log.d("ArtworkRepository", "Successfully mapped ${artworks.size} artworks out of ${snapshot.size()} documents")
                    trySend(Result.success(artworks))
                }
            }
        awaitClose { 
            Log.d("ArtworkRepository", "Closing listener for all artworks")
            listener.remove() 
        }
    }

    /**
     * Fetches artworks belonging to specific venue IDs (can be document ID or manual ID).
     */
    fun getArtworksByVenueIds(venueIds: List<String>) = callbackFlow {
        if (venueIds.isEmpty()) {
            trySend(Result.success(emptyList<Artwork>()))
            return@callbackFlow
        }
        
        val uniqueIds = venueIds.filter { it.isNotBlank() }.distinct()
        if (uniqueIds.isEmpty()) {
            trySend(Result.success(emptyList<Artwork>()))
            return@callbackFlow
        }

        val listener = getDb().collection("artworks")
            .whereIn("venueId", uniqueIds)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ArtworkRepository", "Error listening to artworks for venues $uniqueIds", error)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    Log.d("ArtworkRepository", "Snapshot received with ${snapshot.size()} artworks for venues $uniqueIds")
                    val artworks = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(Artwork::class.java)
                        } catch (e: Exception) {
                            Log.e("ArtworkRepository", "Mapping failed for artwork ${doc.id}. Data: ${doc.data}", e)
                            null
                        }
                    }
                    Log.d("ArtworkRepository", "Successfully mapped ${artworks.size} artworks")
                    trySend(Result.success(artworks))
                }
            }
        awaitClose { 
            Log.d("ArtworkRepository", "Closing listener for artworks of venues $uniqueIds")
            listener.remove() 
        }
    }

    /**
     * Fetches artworks belonging to a specific venue using a real-time listener.
     * Searches by both documentId and a manual id if provided.
     */
    fun getArtworksForVenue(venueDocumentId: String, manualId: String? = null) : kotlinx.coroutines.flow.Flow<Result<List<Artwork>>> {
        val ids = mutableListOf(venueDocumentId)
        if (manualId != null && manualId.isNotBlank() && manualId != venueDocumentId) {
            ids.add(manualId)
        }
        return getArtworksByVenueIds(ids)
    }

    /**
     * Legacy method for backward compatibility.
     */
    fun getArtworksByVenue(venueId: String) = getArtworksByVenueIds(listOf(venueId))

    /**
     * Fetches a specific artwork by its Document ID using a real-time listener.
     */
    fun getArtworkById(id: String) = callbackFlow {
        Log.d("ArtworkRepository", "Starting real-time listener for artwork $id")
        val listener = getDb().collection("artworks").document(id)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ArtworkRepository", "Error listening to artwork $id", error)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    try {
                        val artwork = snapshot.toObject(Artwork::class.java)
                        trySend(Result.success(artwork))
                    } catch (e: Exception) {
                        Log.e("ArtworkRepository", "Mapping failed for artwork $id", e)
                        trySend(Result.failure(e))
                    }
                } else {
                    Log.w("ArtworkRepository", "Artwork $id not found")
                    trySend(Result.failure(Exception("Artwork not found")))
                }
            }
        awaitClose { 
            Log.d("ArtworkRepository", "Closing listener for artwork $id")
            listener.remove() 
        }
    }
}
