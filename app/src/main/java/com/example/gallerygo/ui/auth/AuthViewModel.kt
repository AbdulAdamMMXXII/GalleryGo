package com.example.gallerygo.ui.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.example.gallerygo.data.local.SavedItemEntity
import com.example.gallerygo.data.repository.SavedRepository
import com.example.gallerygo.util.SessionManager
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.util.Date

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    // Core Firebase and Session components
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val sessionManager = SessionManager(application)
    private var savedRepository: SavedRepository? = null

    /**
     * Sets the local repository for database operations.
     */
    fun setSavedRepository(repo: SavedRepository) {
        this.savedRepository = repo
    }

    // Observables for UI state
    private val _user = MutableLiveData<FirebaseUser?>()
    val user: LiveData<FirebaseUser?> = _user

    private val _userData = MutableLiveData<Map<String, Any>?>()
    val userData: LiveData<Map<String, Any>?> = _userData

    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    private val _authSuccess = MutableLiveData<Boolean>()
    val authSuccess: LiveData<Boolean> = _authSuccess

    init {
        // Automatically check if a user session is active on startup
        checkSession()
    }

    /**
     * Verifies the current authentication state and session validity.
     */
    fun checkSession() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            if (sessionManager.hasSession()) {
                if (sessionManager.isSessionValid()) {
                    _user.value = currentUser
                    fetchUserData(currentUser.uid)
                } else {
                    logout()
                }
            } else {
                // Initialize session tracking for an existing logged-in user
                sessionManager.startSession()
                _user.value = currentUser
                fetchUserData(currentUser.uid)
            }
        } else {
            _user.value = null
        }
    }

    /**
     * Signs in a user using Firebase Email/Password authentication.
     */
    fun login(email: String, pass: String) {
        _loading.value = true
        _error.value = null
        auth.signInWithEmailAndPassword(email, pass)
            .addOnSuccessListener { result ->
                sessionManager.startSession()
                _user.value = result.user
                // Sync login metadata to Firestore
                updateUserData(result.user?.uid, null, isSignup = false)
            }
            .addOnFailureListener {
                _error.value = it.message
                _loading.value = false
            }
    }

    /**
     * Registers a new user account and creates their profile in Firestore.
     */
    fun signup(name: String, email: String, pass: String) {
        _loading.value = true
        _error.value = null
        auth.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener { result ->
                sessionManager.startSession()
                _user.value = result.user
                // Create user profile record
                updateUserData(result.user?.uid, name, isSignup = true)
            }
            .addOnFailureListener {
                _error.value = it.message
                _loading.value = false
            }
    }

    /**
     * Updates or creates the user's document in Firestore.
     */
    private fun updateUserData(uid: String?, name: String?, isSignup: Boolean) {
        if (uid == null) return
        
        val data = mutableMapOf<String, Any>(
            "lastLogin" to Date(),
            "uid" to uid,
            "email" to (auth.currentUser?.email ?: "")
        )
        
        if (name != null) {
            data["name"] = name
        }

        if (isSignup) {
            data["createdAt"] = Date()
            // Generate a unique 10-digit ID for the gallery profile
            val numericId = (1000000000..9999999999L).random().toString()
            data["numericId"] = numericId
        }

        // Use merge to avoid overwriting existing fields (like settings)
        db.collection("users").document(uid).set(data, SetOptions.merge())
            .addOnSuccessListener {
                syncFavoritesFromFirestore(uid)
                fetchUserData(uid)
                _authSuccess.value = true
                _loading.value = false
            }
            .addOnFailureListener {
                _error.value = it.message
                _loading.value = false
            }
    }

    /**
     * Synchronizes favorited items from the cloud (Firestore) to the local database (Room).
     */
    private fun syncFavoritesFromFirestore(uid: String) {
        db.collection("users").document(uid).collection("saved_items").get()
            .addOnSuccessListener { snapshot ->
                viewModelScope.launch {
                    snapshot.documents.forEach { doc ->
                        val entity = doc.toObject(SavedItemEntity::class.java)
                        entity?.let { savedRepository?.saveItem(it) }
                    }
                }
            }
    }

    /**
     * Saves user preferences (Theme, Text Size) to Firestore.
     */
    fun updateSettings(theme: Int, textSize: String) {
        val uid = auth.currentUser?.uid ?: return

        // Update local cache immediately to prevent UI revert during sync/recreation
        val currentData = _userData.value?.toMutableMap() ?: mutableMapOf()
        val settingsMap = mapOf(
            "theme" to theme.toLong(),
            "textSize" to textSize
        )
        currentData["settings"] = settingsMap
        _userData.value = currentData

        val data = mapOf(
            "settings" to settingsMap
        )
        db.collection("users").document(uid).set(data, SetOptions.merge())
            .addOnSuccessListener {
                fetchUserData(uid)
            }
    }

    /**
     * Fetches user profile data from the Firestore 'users' collection.
     */
    fun fetchUserData(uid: String) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                _userData.value = doc.data
            }
    }

    /**
     * Signs out the user and clears all session data.
     */
    fun logout() {
        auth.signOut()
        sessionManager.clearSession()
        _user.value = null
        _userData.value = null
        _authSuccess.value = false
    }

    /**
     * Resets the authentication error message.
     */
    fun clearError() {
        _error.value = null
    }
}