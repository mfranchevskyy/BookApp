package com.example.bookapptest.view

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import androidx.activity.ComponentActivity
import com.example.bookapptest.R
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : ComponentActivity() {

    private lateinit var firebaseAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        firebaseAuth = FirebaseAuth.getInstance()

        Handler().postDelayed({
            checkUser()
        }, 1000) // 1 second
    }

    private fun checkUser() {
        val firebaseUser = firebaseAuth.currentUser
        if (firebaseUser == null) {
            // Not logged in, go to MainActivity
            startActivity(Intent(this, MainActivity::class.java))
        } else {
            // Logged in, go to DashboardUserActivity
            startActivity(Intent(this, DashboardUserActivity::class.java))
        }
        finish()
    }
}
