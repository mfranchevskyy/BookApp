package com.example.bookapptest.controller

import com.example.bookapptest.model.ReadingSession
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class ReadingSessionController {

    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()

    fun addReadingSessionToMemory(
        bookTitle: String,
        durationMillis: Long,
        startPage: Int,
        endPage: Int,
        memorySessions: MutableMap<String, MutableList<ReadingSession>>
    ) {
        if (durationMillis <= 0) return

        val session = ReadingSession.createSession(
            startPage = startPage,
            endPage = endPage,
            durationMillis = durationMillis,
            date = getCurrentDate()
        )

        memorySessions[bookTitle]?.add(0, session) ?: run {
            memorySessions[bookTitle] = mutableListOf(session)
        }
    }

    fun saveReadingSessionToFirebase(
        collectionKey: String,
        bookTitle: String,
        session: ReadingSession,
        callback: (Boolean, String?) -> Unit
    ) {
        val uid = firebaseAuth.currentUser?.uid ?: return callback(false, "User not logged in")

        val sessionId = System.currentTimeMillis().toString()
        val sessionRef = FirebaseDatabase.getInstance()
            .getReference("Users/$uid/Collections/$collectionKey/${bookTitle.replaceInvalidFirebaseChars()}/readingSessions/$sessionId")

        sessionRef.setValue(session)
            .addOnSuccessListener { callback(true, null) }
            .addOnFailureListener { e -> callback(false, e.message) }
    }

    private fun getCurrentDate(): String {
        return java.text.SimpleDateFormat("dd-MM-yyyy", java.util.Locale.getDefault()).format(java.util.Date())
    }

    private fun String.replaceInvalidFirebaseChars(): String {
        return replace("[.#$\\[\\]]".toRegex(), "_")
    }
}
