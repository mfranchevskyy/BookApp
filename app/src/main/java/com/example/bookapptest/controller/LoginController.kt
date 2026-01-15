package com.example.bookapptest.controller

import com.example.bookapptest.model.AuthModel

class LoginController {

    fun loginUser(
        email: String,
        password: String,
        callback: (Boolean, String?) -> Unit
    ) {
        // Input validation
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            callback(false, "Invalid email format")
            return
        }
        if (password.isBlank()) {
            callback(false, "Please enter your password")
            return
        }

        // Call AuthModel to handle login
        AuthModel.loginUser(email, password) { success, message ->
            callback(success, message)
        }
    }
}
