package com.example.bookapptest.view

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.bookapptest.R
import com.example.bookapptest.controller.RegisterController
import com.example.bookapptest.databinding.ActivityRegisterBinding
import com.example.bookapptest.utils.CircularRippleDrawable
import com.example.bookapptest.utils.addPressAnimationWithRipple

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var registerController: RegisterController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set up the ripple effect and press animation
        val rippleDrawable = CircularRippleDrawable(resources.getColor(R.color.ripple_color, theme))
        binding.backBtn.background = rippleDrawable
        binding.backBtn.addPressAnimationWithRipple(rippleDrawable)

        // Initialize the controller
        registerController = RegisterController()

        // Handle back button click
        binding.backBtn.setOnClickListener {
            onBackPressed() // Go back to the previous screen
        }

        // Handle register button click
        binding.registerBtn.setOnClickListener {
            val name = binding.nameEt.text.toString().trim()
            val email = binding.emailEt.text.toString().trim()
            val password = binding.passwordEt.text.toString().trim()
            val confirmPassword = binding.cPasswordEt.text.toString().trim()

            registerController.registerUser(name, email, password, confirmPassword) { success, message ->
                if (success) {
                    // Registration successful
                    startActivity(Intent(this, DashboardUserActivity::class.java))
                    finish()
                } else {
                    // Registration failed
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}