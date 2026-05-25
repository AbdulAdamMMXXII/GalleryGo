package com.example.gallerygo.data.repository

import com.example.gallerygo.data.local.SavedItemDao
import com.example.gallerygo.data.local.SavedItemEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository for managing saved items in the local Room database and Firestore.
 */
class SavedRepository(private val savedItemDao: SavedItemDao) {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    val allSavedItems: Flow<List<SavedItemEntity>> = savedItemDao.getAllSavedItems()

    suspend fun saveItem(item: SavedItemEntity) {
        savedItemDao.saveItem(item)
        
        // Sync to Firestore if user is logged in
        auth.currentUser?.uid?.let { uid ->
            db.collection("users").document(uid)
                .collection("saved_items").document(item.id)
                .set(item)
        }
    }

    suspend fun deleteItem(item: SavedItemEntity) {
        savedItemDao.deleteItem(item)
        
        // Sync to Firestore if user is logged in
        auth.currentUser?.uid?.let { uid ->
            db.collection("users").document(uid)
                .collection("saved_items").document(item.id)
                .delete()
        }
    }

    fun isSaved(id: String): Flow<Boolean> {
        return savedItemDao.getSavedItemById(id).map { it != null }
    }
}
