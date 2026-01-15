package com.example.bookapptest.model

data class BookResponse(
    val items: List<BookItem>?
)

data class BookItem(
    val id: String = "",
    val volumeInfo: VolumeInfo = VolumeInfo(),
    val progressPages: Int = 0,
    val readingSessions: List<ReadingSession> = emptyList(),
    val timestamp: Long = 0L
)

data class VolumeInfo(
    val title: String = "",                // Book title
    val authors: List<String>? = null,       // List of authors
    val description: String? = null,         // Short description of the book
    var pageCount: Int? = null,              // Number of pages
    val categories: List<String>? = null,    // Categories or genres
    val averageRating: Double? = null,       // Average rating
    val ratingsCount: Int? = null,           // Number of ratings
    val imageLinks: ImageLinks? = null,       // Links to book thumbnails
    val language: String = "unknown"       // Language of the book
)

data class ImageLinks(
    val smallThumbnail: String? = null,      // URL for a small thumbnail
    val thumbnail: String? = null            // URL for a larger thumbnail
)
