package com.example.gallerygo.data.repository

import android.util.Log
import com.example.gallerygo.model.Event
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.flow

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

/**
 * Repository for fetching event data from Firestore.
 */
class EventRepository(private val firestore: FirebaseFirestore? = null) {

    private fun getDb() = firestore ?: FirebaseFirestore.getInstance()

    /**
     * Fetches all events using a real-time listener from the 'events' collection in Firestore.
     */
    fun getAllEvents() = callbackFlow {
        Log.d("EventRepository", "Starting real-time listener for all events")
        val listener = getDb().collection("events")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("EventRepository", "Error listening to all events", error)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    Log.d("EventRepository", "Snapshot received with ${snapshot.size()} documents from collection 'events'")
                    val events = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(Event::class.java)
                        } catch (e: Exception) {
                            Log.e("EventRepository", "Mapping failed for event ${doc.id}", e)
                            null
                        }
                    }
                    Log.d("EventRepository", "Successfully mapped ${events.size} events")
                    trySend(Result.success(events))
                }
            }
        awaitClose { 
            Log.d("EventRepository", "Closing listener for all events")
            listener.remove() 
        }
    }

    /**
     * Fetches events based on category filter using a real-time listener.
     * If category is "All", it returns all events.
     */
    fun getEvents(category: String) = callbackFlow {
        Log.d("EventRepository", "Starting real-time listener for events with category: $category")
        var query: Query = getDb().collection("events")
        if (category != "All") {
            query = query.whereEqualTo("category", category)
        }
        
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e("EventRepository", "Error listening to events", error)
                trySend(Result.failure(error))
                return@addSnapshotListener
            }
            if (snapshot != null) {
                Log.d("EventRepository", "Snapshot received with ${snapshot.size()} events for category $category")
                val events = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(Event::class.java)
                    } catch (e: Exception) {
                        Log.e("EventRepository", "Mapping failed for event ${doc.id}", e)
                        null
                    }
                }
                Log.d("EventRepository", "Successfully mapped ${events.size} events")
                trySend(Result.success(events))
            }
        }
        awaitClose { 
            Log.d("EventRepository", "Closing listener for events category $category")
            listener.remove() 
        }
    }
}
