package com.example.gallerygo.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

/**
 * Data model for a Venue (Museum or Gallery).
 */
data class Venue(
    @DocumentId var documentId: String = "",
    @PropertyName("id") var id: String = "",
    @PropertyName("name") var name: String = "",
    @PropertyName("location") var location: String = "",
    @PropertyName("distance") var distance: String = "",
    @PropertyName("category") var category: String = "",
    @PropertyName("imageUrl") var imageUrl: String = "",
    @PropertyName("description") var description: String = "",
    @PropertyName("tags") var tags: List<String> = emptyList(),
    @PropertyName("address") var address: String? = null,
    @PropertyName("openingHours") var openingHours: String? = null,
    @PropertyName("admissionPrice") var admissionPrice: String? = null,
    @PropertyName("contact") var contact: String? = null,
    @PropertyName("isFeatured") var isFeatured: Boolean = false,
    @PropertyName("latitude") var latitude: Double? = null,
    @PropertyName("longitude") var longitude: Double? = null
)

/**
 * Data model for an Artwork.
 */
data class Artwork(
    @DocumentId var documentId: String = "",
    @PropertyName("id") var id: String = "",
    @PropertyName("title") var title: String = "",
    @PropertyName("artist") var artist: String = "",
    @PropertyName("year") var year: String = "",
    @PropertyName("imageUrl") var imageUrl: String = "",
    @PropertyName("description") var description: String = "",
    @PropertyName("venueId") var venueId: String = "",
    @PropertyName("venueName") var venueName: String = "",
    @get:PropertyName("isFavorite") @set:PropertyName("isFavorite") var isFavorite: Boolean = false,
    @PropertyName("audioTrackId") var audioTrackId: String? = null
)

/**
 * Data model for an Event (Exhibition, Tour, Workshop).
 */
data class Event(
    @DocumentId var documentId: String = "",
    @PropertyName("id") var id: String = "",
    @PropertyName("title") var title: String = "",
    @PropertyName("venueName") var venueName: String = "",
    @PropertyName("dateMonth") var dateMonth: String = "",
    @PropertyName("dateDay") var dateDay: String = "",
    @PropertyName("timeRange") var timeRange: String = "",
    @PropertyName("category") var category: String = "",
    @PropertyName("imageUrl") var imageUrl: String? = null,
    @PropertyName("venueId") var venueId: String? = null
)

/**
 * Data model for an Audio Track.
 */
data class Track(
    @DocumentId var documentId: String = "",
    @PropertyName("id") var id: String = "",
    @PropertyName("number") var number: Int = 0,
    @PropertyName("title") var title: String = "",
    @PropertyName("artist") var artist: String = "",
    @PropertyName("duration") var duration: String = "",
    @PropertyName("audioUrl") var audioUrl: String = "",
    @get:PropertyName("isActive") @set:PropertyName("isActive") var isActive: Boolean = false,
    @PropertyName("artworkId") var artworkId: String? = null
)
