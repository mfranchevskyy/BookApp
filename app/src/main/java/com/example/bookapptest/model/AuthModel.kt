package com.example.bookapptest.model

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase

object AuthModel {

    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()

    fun registerUser(
        name: String,
        email: String,
        password: String,
        callback: (Boolean, String?) -> Unit
    ) {
        firebaseAuth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                val uid = firebaseAuth.currentUser?.uid
                val timestamp = System.currentTimeMillis()

                val userData = mapOf(
                    "uid" to uid,
                    "email" to email,
                    "name" to name,
                    "profileImage" to "",
                    "userType" to "user",
                    "timestamp" to timestamp
                )
                val defaultCollections = mapOf(
                    "saved" to mapOf("placeholder" to true),
                    "toBeRead" to mapOf("placeholder" to true)
                )

                val database = FirebaseDatabase.getInstance().getReference("Users").child(uid!!)
                database.setValue(userData)
                    .addOnSuccessListener {
                        database.child("Collections").setValue(defaultCollections)
                            .addOnSuccessListener { callback(true, null) }
                            .addOnFailureListener { e ->
                                callback(false, "Failed to save collections: ${e.message}")
                            }
                    }
                    .addOnFailureListener { e ->
                        callback(false, "Failed to save user info: ${e.message}")
                    }
            }
            .addOnFailureListener { e ->
                callback(false, "Failed to register: ${e.message}")
            }
    }

    fun loginUser(
        email: String,
        password: String,
        callback: (Boolean, String?) -> Unit
    ) {
        firebaseAuth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                callback(true, null)
            }
            .addOnFailureListener { e ->
                callback(false, "Login failed: ${e.message}")
            }
    }
}
