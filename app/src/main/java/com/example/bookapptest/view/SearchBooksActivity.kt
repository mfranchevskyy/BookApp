package com.example.bookapptest.view

import CollectionAdapter
import android.app.Dialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.Toast
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.bookapptest.R
import com.example.bookapptest.controller.SearchBooksController
import com.example.bookapptest.controller.CollectionController
import com.example.bookapptest.databinding.ActivitySearchBooksBinding
import com.example.bookapptest.model.BookItem
import com.example.bookapptest.utils.CircularRippleDrawable
import com.example.bookapptest.utils.addPressAnimationWithRipple

class SearchBooksActivity : BaseActivity(), SearchBooksController.SearchCallback {

    private lateinit var binding: ActivitySearchBooksBinding
    private lateinit var bookController: SearchBooksController
    private lateinit var bookAdapter: BookAdapter

    private val handler = Handler(Looper.getMainLooper())
    private var currentQuery: String = ""

    override fun getLayoutResId(): Int = R.layout.activity_search_books
    override fun getSelectedNavItemId(): Int = R.id.nav_search

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        val contentFrame = findViewById<android.widget.FrameLayout>(R.id.contentFrame)
        binding = ActivitySearchBooksBinding.inflate(layoutInflater, contentFrame, true)

        // Set up the ripple effect and press animation
        val rippleDrawable = CircularRippleDrawable(resources.getColor(R.color.ripple_color, theme))
        binding.backBtn.background = rippleDrawable
        binding.backBtn.addPressAnimationWithRipple(rippleDrawable)

        bookController = SearchBooksController()

        bookAdapter = BookAdapter(emptyList(), { book ->
            showAddToCollectionDialog(book)
        }, isGrid = false) // Explicitly set isGrid to false for list layout

        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@SearchBooksActivity)
            adapter = bookAdapter
        }

        binding.backBtn.setOnClickListener {
            finish() // Close the activity
        }

        binding.searchEt.addTextChangedListener {
            val query = it.toString().trim()
            if (query != currentQuery) {
                currentQuery = query
                handler.removeCallbacksAndMessages(null)
                handler.postDelayed({
                    if (query.isNotEmpty()) performSearch(query)
                }, 500)
            }
        }
    }

    private fun performSearch(query: String) {
        binding.progressBar.visibility = android.view.View.VISIBLE
        bookController.searchBooks(query, this)
    }

    override fun onSuccess(bookResponse: List<BookItem>) {
        binding.progressBar.visibility = android.view.View.GONE
        bookAdapter = BookAdapter(bookResponse, { book ->
            showAddToCollectionDialog(book)
        }, isGrid = false) // Ensure it uses the list layout
        binding.recyclerView.adapter = bookAdapter
    }

    override fun onError(message: String) {
        binding.progressBar.visibility = android.view.View.GONE
        Toast.makeText(this, "Error: $message", Toast.LENGTH_SHORT).show()
    }

    private fun showAddToCollectionDialog(book: BookItem) {
        val collectionController = CollectionController()

        // Fetch collections dynamically
        collectionController.fetchCollectionsWithCounts { success, collectionsWithCounts, error ->
            if (success) {
                if (collectionsWithCounts.isNotEmpty()) {
                    // Inflate the custom dialog layout
                    val dialogView = layoutInflater.inflate(R.layout.dialog_add_book_to_collection, null)
                    val dialog = Dialog(this, R.style.Theme_MyApp_Dialog)
                    dialog.setContentView(dialogView)

                    // Set up RecyclerView
                    val collectionRecyclerView = dialogView.findViewById<RecyclerView>(R.id.collectionRecyclerView)
                    collectionRecyclerView.layoutManager = LinearLayoutManager(this)

                    val collectionAdapter = CollectionAdapter(
                        collectionsWithCounts,
                        onCollectionClick = { collectionName ->
                            addBookToCollection(collectionName, book)
                            dialog.dismiss() // Dismiss the dialog on selection
                        },
                        onRenameClick = {}, // No rename functionality needed here
                        onDeleteClick = {}  // No delete functionality needed here
                    )

                    collectionRecyclerView.adapter = collectionAdapter

                    // Set up Cancel button
                    val cancelBtn = dialogView.findViewById<Button>(R.id.cancelBtn)
                    cancelBtn.setOnClickListener { dialog.dismiss() }

                    dialog.setCancelable(true)
                    dialog.show()
                } else {
                    Toast.makeText(this, "No collections available to add the book.", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "Error fetching collections: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun addBookToCollection(collectionKey: String, book: BookItem) {
        val collectionController = CollectionController()

        collectionController.addBookToCollection(collectionKey, book) { success, error ->
            if (success) {
                Toast.makeText(this, "Book added to $collectionKey!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Error: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }
}