package com.example.bookapptest.controller

import com.example.bookapptest.model.Note
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class NoteController {
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()

    fun saveNote(
        collectionKey: String,
        bookTitle: String,
        note: Note,
        callback: (Boolean, String?) -> Unit
    ) {
        val uid = firebaseAuth.currentUser?.uid ?: return callback(false, "User not logged in")

        val noteRef = FirebaseDatabase.getInstance()
            .getReference("Users/$uid/Collections/$collectionKey/${bookTitle.replaceInvalidFirebaseChars()}/note")

        noteRef.setValue(note)
            .addOnSuccessListener { callback(true, null) }
            .addOnFailureListener { e -> callback(false, e.message) }
    }

    fun loadNote(
        collectionKey: String,
        bookTitle: String,
        callback: (Note?) -> Unit
    ) {
        val uid = firebaseAuth.currentUser?.uid ?: return

        val noteRef = FirebaseDatabase.getInstance()
            .getReference("Users/$uid/Collections/$collectionKey/${bookTitle.replaceInvalidFirebaseChars()}/note")

        noteRef.get()
            .addOnSuccessListener { snapshot ->
                val note = snapshot.getValue(Note::class.java)
                callback(note)
            }
            .addOnFailureListener {
                callback(null)
            }
    }

    private fun String.replaceInvalidFirebaseChars(): String {
        return this.replace("[.#$\\[\\]]".toRegex(), "_")
    }
}
