package com.example.bookapptest.view

import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import com.example.bookapptest.R
import com.google.android.material.bottomnavigation.BottomNavigationView

abstract class BaseActivity : AppCompatActivity() {

    abstract fun getLayoutResId(): Int // Each activity provides its layout
    abstract fun getSelectedNavItemId(): Int // Each activity specifies which menu item is selected

    private lateinit var bottomNavigationView: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_with_bottom_nav)

        // Inflate the specific activity layout into contentFrame
        val contentFrame = findViewById<FrameLayout>(R.id.contentFrame)
        layoutInflater.inflate(getLayoutResId(), contentFrame)

        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        updateBottomNavSelection()
    }

    private fun setupBottomNavigation() {
        bottomNavigationView = findViewById(R.id.bottomNavigationView)

        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_collections -> {
                    if (this !is CollectionsActivity) {
                        navigateTo(CollectionsActivity::class.java)
                    }
                    true
                }
                R.id.nav_dashboard -> {
                    if (this !is DashboardUserActivity) {
                        navigateTo(DashboardUserActivity::class.java)
                    }
                    true
                }
                R.id.nav_search -> {
                    if (this !is SearchBooksActivity) {
                        navigateTo(SearchBooksActivity::class.java)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun navigateTo(targetActivity: Class<out AppCompatActivity>) {
        val intent = Intent(this, targetActivity)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        startActivity(intent)
        overridePendingTransition(0, 0) // No animation
    }

    private fun updateBottomNavSelection() {
        val selectedItemId = getSelectedNavItemId()
        if (::bottomNavigationView.isInitialized && bottomNavigationView.selectedItemId != selectedItemId) {
            bottomNavigationView.selectedItemId = selectedItemId
        }
    }
}
