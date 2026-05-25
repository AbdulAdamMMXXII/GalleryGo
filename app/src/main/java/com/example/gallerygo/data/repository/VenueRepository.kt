package com.example.gallerygo.data.repository

import android.util.Log
import com.example.gallerygo.model.Venue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.flow

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

/**
 * Repository for fetching venue data from Firestore.
 */
class VenueRepository(private val firestore: FirebaseFirestore? = null) {

    private fun getDb() = firestore ?: FirebaseFirestore.getInstance()

    fun getFeaturedVenues() = callbackFlow {
        Log.d("VenueRepository", "Starting real-time listener for featured venues")
        val listener = getDb().collection("venues")
            .whereEqualTo("isFeatured", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("VenueRepository", "Error listening to featured venues", error)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    Log.d("VenueRepository", "Snapshot received with ${snapshot.size()} featured venues")
                    val venues = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(Venue::class.java)
                        } catch (e: Exception) {
                            Log.e("VenueRepository", "Mapping failed for featured venue ${doc.id}", e)
                            null
                        }
                    }
                    trySend(Result.success(venues))
                }
            }
        awaitClose { 
            Log.d("VenueRepository", "Closing listener for featured venues")
            listener.remove() 
        }
    }

    /**
     * Fetches all venues using a real-time listener.
     */
    fun getAllVenues() = callbackFlow {
        Log.d("VenueRepository", "Starting real-time listener for all venues")
        val listener = getDb().collection("venues")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("VenueRepository", "Error listening to all venues", error)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    Log.d("VenueRepository", "Snapshot received with ${snapshot.size()} documents from collection 'venues'")
                    val venues = snapshot.documents.mapNotNull { doc ->
                        Log.d("VenueRepository", "Mapping document ${doc.id}, fields: ${doc.data?.keys}")
                        try {
                            val venue = doc.toObject(Venue::class.java)
                            if (venue == null) {
                                Log.w("VenueRepository", "Document ${doc.id} could not be mapped to Venue (returned null)")
                            }
                            venue
                        } catch (e: Exception) {
                            Log.e("VenueRepository", "Mapping failed for document ${doc.id}. Data: ${doc.data}", e)
                            null
                        }
                    }
                    Log.d("VenueRepository", "Successfully mapped ${venues.size} venues out of ${snapshot.size()} documents")
                    trySend(Result.success(venues))
                }
            }
        awaitClose { 
            Log.d("VenueRepository", "Closing listener for all venues")
            listener.remove() 
        }
    }

    /**
     * Fetches a specific venue by its ID (either Document ID or manual 'id' field).
     * Uses real-time listeners for both possibilities to ensure dynamic loading.
     */
    fun getVenueById(id: String) = callbackFlow {
        // We use a listener on the collection filtered by either documentId or manual 'id'
        // Since we can't do OR easily in Firestore queries for documentId and fields,
        // we'll listen to any document where the manual 'id' matches, 
        // AND also try a direct document listener.
        
        var foundByDocId = false

        val docListener = getDb().collection("venues").document(id)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null && snapshot.exists()) {
                    foundByDocId = true
                    try {
                        trySend(Result.success(snapshot.toObject(Venue::class.java)))
                    } catch (e: Exception) {
                        trySend(Result.failure(e))
                    }
                }
            }

        val queryListener = getDb().collection("venues")
            .whereEqualTo("id", id)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (!foundByDocId) trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snapshot != null && !snapshot.isEmpty && !foundByDocId) {
                    try {
                        trySend(Result.success(snapshot.documents[0].toObject(Venue::class.java)))
                    } catch (e: Exception) {
                        trySend(Result.failure(e))
                    }
                } else if (snapshot != null && snapshot.isEmpty && !foundByDocId) {
                    // Still waiting or truly not found
                    Log.d("VenueRepository", "Venue $id not found yet in query")
                }
            }

        awaitClose {
            docListener.remove()
            queryListener.remove()
        }
    }
}
