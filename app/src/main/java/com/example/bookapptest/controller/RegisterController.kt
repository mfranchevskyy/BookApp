package com.example.bookapptest.controller

import com.example.bookapptest.model.AuthModel

class RegisterController {

    fun registerUser(
        name: String,
        email: String,
        password: String,
        confirmPassword: String,
        callback: (Boolean, String?) -> Unit
    ) {
        // Input validation
        if (name.isBlank()) {
            callback(false, "Please enter your name")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            callback(false, "Invalid email format")
            return
        }
        if (password.isBlank()) {
            callback(false, "Please enter your password")
            return
        }
        if (confirmPassword.isBlank()) {
            callback(false, "Please confirm your password")
            return
        }
        if (password != confirmPassword) {
            callback(false, "Passwords do not match")
            return
        }

        // Call AuthModel to handle registration
        AuthModel.registerUser(name, email, password) { success, message ->
            callback(success, message)
        }
    }
}
