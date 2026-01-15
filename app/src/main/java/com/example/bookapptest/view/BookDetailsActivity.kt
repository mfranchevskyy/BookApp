package com.example.bookapptest.view

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.bookapptest.R
import com.example.bookapptest.databinding.ActivityBookDetailsBinding
import com.example.bookapptest.utils.CircularRippleDrawable
import com.example.bookapptest.utils.addPressAnimationWithRipple

class BookDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set up the ripple effect and press animation
        val rippleDrawable = CircularRippleDrawable(resources.getColor(R.color.ripple_color, theme))
        binding.backBtn.background = rippleDrawable
        binding.backBtn.addPressAnimationWithRipple(rippleDrawable)

        // Retrieve data from intent
        val title = intent.getStringExtra("title") ?: "Unknown Title"
        val author = intent.getStringExtra("author") ?: "Unknown Author"
        val pageCount = intent.getIntExtra("pageCount", 0)
        val thumbnail = intent.getStringExtra("thumbnail")
        val description = intent.getStringExtra("description") ?: "No description available."

        // Replace the zoom parameter in the thumbnail URL to request a high-quality image
        val highQualityThumbnail = thumbnail?.replace("zoom=5", "zoom=0")?.replace("zoom=1", "zoom=0")

        // Bind data to UI
        binding.titleTv.text = title
        binding.authorTv.text = author
        binding.pageCountTv.text = "$pageCount pages"
        binding.descriptionTv.text = description

        // Load thumbnail
        if (!highQualityThumbnail.isNullOrEmpty()) {
            Glide.with(this)
                .load(highQualityThumbnail.replace("http://", "https://"))
                .placeholder(R.drawable.ic_image_placeholder)
                .error(R.drawable.ic_image_placeholder)
                .into(binding.thumbnailIv)
        } else {
            binding.thumbnailIv.setImageResource(R.drawable.ic_image_placeholder)
        }

        // Handle back button
        binding.backBtn.setOnClickListener {
            onBackPressed() // Navigate back
        }
    }
}
