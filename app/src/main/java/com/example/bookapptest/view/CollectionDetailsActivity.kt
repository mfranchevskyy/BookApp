package com.example.bookapptest.view

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.example.bookapptest.R
import com.example.bookapptest.controller.CollectionController
import com.example.bookapptest.databinding.ActivityCollectionDetailsBinding
import com.example.bookapptest.model.BookItem
import com.example.bookapptest.utils.CircularRippleDrawable
import com.example.bookapptest.utils.addPressAnimationWithRipple

class CollectionDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCollectionDetailsBinding
    private lateinit var bookAdapter: BookAdapter
    private val collectionController = CollectionController()
    private lateinit var collectionKey: String

    // Map for user-friendly collection names
    private val collectionNameMap = mapOf(
        "saved" to "Saved",
        "toBeRead" to "To be read"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCollectionDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Retrieve the collection name from intent
        collectionKey = intent.getStringExtra("collectionName") ?: run {
            showErrorAndFinish("Collection name missing")
            return
        }

        // Display user-friendly name using the map
        val collectionName = collectionNameMap[collectionKey] ?: collectionKey
        setupUI(collectionName)

        // Set up the ripple effect and press animation
        val rippleDrawable = CircularRippleDrawable(resources.getColor(R.color.ripple_color, theme))
        binding.backBtn.background = rippleDrawable
        binding.backBtn.addPressAnimationWithRipple(rippleDrawable)

        // Fetch books for the collection
        fetchBooksForCollection(collectionKey)
    }

    override fun onResume() {
        super.onResume()
        // Refresh books to update progress percentage when returning to this activity
        fetchBooksForCollection(collectionKey)
    }

    private fun setupUI(collectionName: String) {
        // Set collection name in the toolbar
        binding.collectionNameTv.text = collectionName

        // Set up RecyclerView with GridLayoutManager (2 columns)
        binding.booksRecyclerView.layoutManager = GridLayoutManager(this, 2)
        bookAdapter = BookAdapter(
            books = emptyList(),
            onAddToCollectionClick = {}, // Optional feature for adding books to collections
            isGrid = true,
            onBookClick = { book -> navigateToReadingTracker(book) } // Custom navigation for book click
        )
        binding.booksRecyclerView.adapter = bookAdapter

        // Set up Back Button
        binding.backBtn.setOnClickListener { finish() }
    }

    private fun fetchBooksForCollection(collectionKey: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.emptyStateTv.visibility = View.GONE

        collectionController.fetchBooksByCollection(collectionKey) { success, books, error ->
            binding.progressBar.visibility = View.GONE

            if (success) {
                if (books.isEmpty()) {
                    // Show empty state if no books exist
                    binding.emptyStateTv.visibility = View.VISIBLE
                    binding.booksRecyclerView.visibility = View.GONE
                } else {
                    // Sort books by timestamp in descending order
                    val sortedBooks = books.sortedByDescending { it.timestamp }

                    // Update adapter with sorted books
                    bookAdapter = BookAdapter(
                        books = sortedBooks,
                        onAddToCollectionClick = {}, // Optional feature for adding books to collections
                        isGrid = true,
                        onBookClick = { book -> navigateToReadingTracker(book) },
                        onRemoveBookClick = { book ->
                            // Handle book removal
                            collectionController.removeBookFromCollection(collectionKey, book) { success, error ->
                                if (success) {
                                    Toast.makeText(
                                        this,
                                        "${book.volumeInfo.title} removed from collection.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    fetchBooksForCollection(collectionKey) // Refresh collection
                                } else {
                                    Toast.makeText(
                                        this,
                                        "Failed to remove book: ${error ?: "Unknown error"}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        onChangePageCountClick = { book ->
                            // Show the change page count dialog
                            showChangePageCountDialog(book)
                        }
                    )
                    binding.booksRecyclerView.adapter = bookAdapter
                    binding.booksRecyclerView.visibility = View.VISIBLE
                    binding.emptyStateTv.visibility = View.GONE
                }
            } else {
                // Handle errors gracefully
                Toast.makeText(this, "Error fetching books: ${error ?: "Unknown error"}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun navigateToReadingTracker(book: BookItem) {
        val intent = Intent(this, ReadingTrackerActivity::class.java).apply {
            putExtra("collectionKey", collectionKey)
            putExtra("bookTitle", book.volumeInfo.title)
            putExtra("bookThumbnailUrl", book.volumeInfo.imageLinks?.thumbnail)
            putExtra("bookPageCount", book.volumeInfo.pageCount ?: 0)
            putExtra("bookAuthors", book.volumeInfo.authors?.joinToString(", ") ?: "Unknown Author")
            putExtra("bookDescription", book.volumeInfo.description ?: "No description available.")
        }
        startActivity(intent)
    }

    private fun showChangePageCountDialog(book: BookItem) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_page_count_input, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setTitle("Change Page Count")
            .setPositiveButton("Update") { _, _ ->
                val pageCountInput = dialogView.findViewById<EditText>(R.id.pageCountInput)
                val newPageCount = pageCountInput.text.toString().toIntOrNull()
                if (newPageCount != null && newPageCount > 0) {
                    collectionController.updateBookPageCount(collectionKey, book, newPageCount) { success, error ->
                        if (success) {
                            Toast.makeText(this, "Page count updated.", Toast.LENGTH_SHORT).show()
                            fetchBooksForCollection(collectionKey) // Refresh collection
                        } else {
                            Toast.makeText(this, "Failed to update page count: ${error ?: "Unknown error"}", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    Toast.makeText(this, "Invalid page count entered.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
    }

    private fun showErrorAndFinish(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }
}