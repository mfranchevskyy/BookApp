package com.example.bookapptest.view

import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import com.example.bookapptest.R
import com.example.bookapptest.databinding.ActivityDashboardUserBinding
import com.example.bookapptest.utils.CircularRippleDrawable
import com.example.bookapptest.utils.addPressAnimationWithRipple
import com.google.firebase.auth.FirebaseAuth

class DashboardUserActivity : BaseActivity() {

    override fun getLayoutResId(): Int {
        return R.layout.activity_dashboard_user
    }

    override fun getSelectedNavItemId(): Int {
        return R.id.nav_dashboard
    }

    private lateinit var binding: ActivityDashboardUserBinding
    private lateinit var firebaseAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootView = findViewById<FrameLayout>(R.id.contentFrame)
        binding = ActivityDashboardUserBinding.inflate(layoutInflater, rootView, true)

        val rippleDrawable = CircularRippleDrawable(resources.getColor(R.color.ripple_color, theme))
        binding.logoutBtn.background = rippleDrawable
        binding.logoutBtn.addPressAnimationWithRipple(rippleDrawable)

        firebaseAuth = FirebaseAuth.getInstance()
        checkUser()

        binding.logoutBtn.setOnClickListener {
            firebaseAuth.signOut()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    private fun checkUser() {
        val firebaseUser = firebaseAuth.currentUser
        binding.subTitleTv.text = firebaseUser?.email ?: "Guest"
    }
}
