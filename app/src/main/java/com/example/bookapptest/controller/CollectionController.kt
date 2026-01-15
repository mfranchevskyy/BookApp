package com.example.bookapptest.controller

import android.util.Log
import com.example.bookapptest.model.BookItem
import com.example.bookapptest.model.VolumeInfo
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseException
import com.google.firebase.database.FirebaseDatabase

class CollectionController {

    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()

    // Fetch collections with their book counts
    fun fetchCollectionsWithCounts(callback: (Boolean, List<Pair<String, Int>>, String?) -> Unit) {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            callback(false, emptyList(), "User not logged in")
            return
        }

        val defaultCollections = listOf("saved", "toBeRead") // Default collection keys

        val collectionRef = FirebaseDatabase.getInstance()
            .getReference("Users")
            .child(uid)
            .child("Collections")

        collectionRef.get()
            .addOnSuccessListener { snapshot ->
                val collectionsWithCounts = mutableListOf<Pair<String, Int>>()

                snapshot.children.forEach { collection ->
                    val collectionName = collection.key ?: "Unnamed"
                    val itemCount = collection.children.count { it.key != "placeholder" }
                    collectionsWithCounts.add(Pair(collectionName, itemCount))
                }

                // Ensure default collections are included
                defaultCollections.forEach { defaultCollection ->
                    if (collectionsWithCounts.none { it.first == defaultCollection }) {
                        collectionsWithCounts.add(Pair(defaultCollection, 0))
                    }
                }

                callback(true, collectionsWithCounts, null)
            }
            .addOnFailureListener { e ->
                callback(false, emptyList(), e.message)
            }
    }

    // Create a new collection
    fun createCollection(collectionName: String, callback: (Boolean, String?) -> Unit) {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            callback(false, "User not logged in")
            return
        }

        val sanitizedCollectionName = collectionName.replace("[.#$\\[\\]]".toRegex(), "_")
        val collectionRef = FirebaseDatabase.getInstance()
            .getReference("Users")
            .child(uid)
            .child("Collections")
            .child(sanitizedCollectionName)

        val placeholderData = mapOf("placeholder" to true)
        collectionRef.setValue(placeholderData)
            .addOnSuccessListener {
                callback(true, null)
            }
            .addOnFailureListener { e ->
                callback(false, "Failed to create collection: ${e.message}")
            }
    }

    // Rename a collection
    fun renameCollection(oldName: String, newName: String, callback: (Boolean, String?) -> Unit) {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            callback(false, "User not logged in")
            return
        }

        val userCollectionsRef = FirebaseDatabase.getInstance()
            .getReference("Users")
            .child(uid)
            .child("Collections")

        userCollectionsRef.child(oldName)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    val sanitizedNewName = newName.replace("[.#$\\[\\]]".toRegex(), "_")
                    val newCollectionRef = userCollectionsRef.child(sanitizedNewName)
                    newCollectionRef.setValue(snapshot.value)
                        .addOnSuccessListener {
                            userCollectionsRef.child(oldName).removeValue()
                                .addOnSuccessListener {
                                    callback(true, null)
                                }
                                .addOnFailureListener { e ->
                                    callback(false, "Failed to delete old collection: ${e.message}")
                                }
                        }
                        .addOnFailureListener { e ->
                            callback(false, "Failed to create new collection: ${e.message}")
                        }
                } else {
                    callback(false, "Collection does not exist")
                }
            }
            .addOnFailureListener { e ->
                callback(false, "Failed to rename collection: ${e.message}")
            }
    }

    // Delete a collection
    fun deleteCollection(collectionName: String, callback: (Boolean, String?) -> Unit) {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            callback(false, "User not logged in")
            return
        }

        val collectionRef = FirebaseDatabase.getInstance()
            .getReference("Users")
            .child(uid)
            .child("Collections")
            .child(collectionName)

        collectionRef.removeValue()
            .addOnSuccessListener {
                callback(true, null)
            }
            .addOnFailureListener { e ->
                callback(false, "Failed to delete collection: ${e.message}")
            }
    }

    // Fetch books by collection
    fun fetchBooksByCollection(
        collectionName: String,
        callback: (Boolean, List<BookItem>, String?) -> Unit
    ) {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            callback(false, emptyList(), "User not logged in")
            return
        }

        val collectionRef = FirebaseDatabase.getInstance()
            .getReference("Users")
            .child(uid)
            .child("Collections")
            .child(collectionName)

        collectionRef.get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.exists() || snapshot.childrenCount == 0L) {
                    callback(true, emptyList(), null)
                    return@addOnSuccessListener
                }

                val books = mutableListOf<BookItem>()

                snapshot.children.forEach { bookSnapshot ->
                    try {
                        // Skip placeholder nodes
                        if (bookSnapshot.key == "placeholder") return@forEach

                        // Parse volumeInfo manually
                        val volumeInfo = bookSnapshot.child("volumeInfo").getValue(VolumeInfo::class.java)

                        // Parse progressPages
                        val progressPages = bookSnapshot.child("progressPages").getValue(Int::class.java) ?: 0

                        if (volumeInfo != null) {
                            val book = BookItem(
                                id = bookSnapshot.child("id").getValue(String::class.java) ?: "",
                                volumeInfo = volumeInfo,
                                timestamp = bookSnapshot.child("timestamp").getValue(Long::class.java) ?: 0L,
                                progressPages = progressPages
                            )
                            books.add(book)
                        }
                    } catch (e: Exception) {
                        // Log parsing issues (optional for debugging)
                        Log.e("CollectionController", "Error parsing book: ${bookSnapshot.key}", e)
                    }
                }

                callback(true, books, null)
            }
            .addOnFailureListener { e ->
                callback(false, emptyList(), e.message)
            }
    }

    // Add a book to a collection
    fun addBookToCollection(
        collectionKey: String,
        book: BookItem,
        callback: (Boolean, String?) -> Unit
    ) {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            callback(false, "User not logged in")
            return
        }

        val sanitizedTitle = book.volumeInfo.title.replace("[.#$\\[\\]]".toRegex(), "_")
        val collectionRef = FirebaseDatabase.getInstance()
            .getReference("Users")
            .child(uid)
            .child("Collections")
            .child(collectionKey)
            .child(sanitizedTitle)

        val bookWithTimestamp = book.copy(timestamp = System.currentTimeMillis())
        collectionRef.setValue(bookWithTimestamp)
            .addOnSuccessListener { callback(true, null) }
            .addOnFailureListener { e -> callback(false, e.message) }
    }

    fun removeBookFromCollection(
        collectionKey: String,
        book: BookItem,
        callback: (Boolean, String?) -> Unit
    ) {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            callback(false, "User not logged in")
            return
        }

        val sanitizedTitle = book.volumeInfo.title.replace("[.#$\\[\\]]".toRegex(), "_")
        val collectionRef = FirebaseDatabase.getInstance()
            .getReference("Users")
            .child(uid)
            .child("Collections")
            .child(collectionKey)
            .child(sanitizedTitle)

        collectionRef.removeValue()
            .addOnSuccessListener { callback(true, null) }
            .addOnFailureListener { e -> callback(false, e.message) }
    }

    fun updateBookPageCount(
        collectionKey: String,
        book: BookItem,
        newPageCount: Int,
        callback: (Boolean, String?) -> Unit
    ) {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            callback(false, "User not logged in")
            return
        }

        // Navigate to the specific book in the collection
        val sanitizedTitle = book.volumeInfo.title.replace("[.#$\\[\\]]".toRegex(), "_")
        val bookRef = FirebaseDatabase.getInstance()
            .getReference("Users")
            .child(uid)
            .child("Collections")
            .child(collectionKey)
            .child(sanitizedTitle)
            .child("volumeInfo") // Update inside volumeInfo

        bookRef.child("pageCount").setValue(newPageCount)
            .addOnSuccessListener {
                callback(true, null) // Success callback
            }
            .addOnFailureListener { e ->
                callback(false, e.message) // Failure callback
            }
    }


    /*// Fetch all collections dynamically (keys and friendly names)
    fun fetchAllCollections(callback: (Boolean, List<Pair<String, String>>, String?) -> Unit) {
        val uid = firebaseAuth.currentUser?.uid
        if (uid == null) {
            callback(false, emptyList(), "User not logged in")
            return
        }

        val collectionRef = FirebaseDatabase.getInstance()
            .getReference("Users")
            .child(uid)
            .child("Collections")

        collectionRef.get()
            .addOnSuccessListener { snapshot ->
                val collections = mutableListOf<Pair<String, String>>()
                snapshot.children.forEach { collection ->
                    val key = collection.key ?: "Unnamed"
                    val friendlyName = key.capitalize()
                    collections.add(Pair(key, friendlyName))
                }
                callback(true, collections, null)
            }
            .addOnFailureListener { e ->
                callback(false, emptyList(), e.message)
            }
    }*/
}