package com.example.bookapptest.view

import android.content.Intent
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.bookapptest.R
import com.example.bookapptest.databinding.ItemBookSearchBinding
import com.example.bookapptest.databinding.ItemBookGridBinding
import com.example.bookapptest.model.BookItem
import com.example.bookapptest.model.ReadingSession

class BookAdapter(
    private val books: List<BookItem>,
    private val onAddToCollectionClick: (BookItem) -> Unit,
    private val isGrid: Boolean = false, // Determines if adapter should use grid-style
    private val onBookClick: ((BookItem) -> Unit)? = null, // Optional custom book click callback
    private val onRemoveBookClick: ((BookItem) -> Unit)? = null, // Callback for removing a book
    private val onChangePageCountClick: ((BookItem) -> Unit)? = null // Callback for changing page count
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val VIEW_TYPE_LIST = 0
        private const val VIEW_TYPE_GRID = 1
    }

    inner class ListViewHolder(private val binding: ItemBookSearchBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(book: BookItem) {
            binding.titleTv.text = book.volumeInfo.title
            binding.authorTv.text = book.volumeInfo.authors?.joinToString(", ") ?: "Unknown Author"
            binding.pageCountTv.text = "${book.volumeInfo.pageCount ?: "N/A"} pages"

            val originalThumbnail = book.volumeInfo.imageLinks?.thumbnail ?: book.volumeInfo.imageLinks?.smallThumbnail
            val highQualityThumbnail = originalThumbnail?.replace("zoom=5", "zoom=0")?.replace("zoom=1", "zoom=0")

            if (!highQualityThumbnail.isNullOrEmpty()) {
                Glide.with(binding.root.context)
                    .load(highQualityThumbnail.replace("http://", "https://"))
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_image_placeholder)
                    .into(binding.bookIv)
            } else {
                binding.bookIv.setImageResource(R.drawable.ic_image_placeholder)
            }

            binding.root.setOnClickListener {
                // Use the custom click handler if provided, otherwise fallback to BookDetailsActivity
                onBookClick?.invoke(book) ?: navigateToBookDetails(book)
            }

            binding.addToCollectionBtn.setOnClickListener {
                onAddToCollectionClick(book)
            }
        }

        private fun navigateToBookDetails(book: BookItem) {
            val context = binding.root.context
            val intent = Intent(context, BookDetailsActivity::class.java)
            intent.putExtra("title", book.volumeInfo.title)
            intent.putExtra("author", book.volumeInfo.authors?.joinToString(", ") ?: "Unknown Author")
            intent.putExtra("pageCount", book.volumeInfo.pageCount ?: 0)
            intent.putExtra("thumbnail",book.volumeInfo.imageLinks?.thumbnail ?: book.volumeInfo.imageLinks?.smallThumbnail
            )
            intent.putExtra("description", book.volumeInfo.description ?: "No description available.")
            context.startActivity(intent)
            Log.d("BookAdapter", "Navigating to BookDetailsActivity with $book")
        }
    }

    inner class GridViewHolder(private val binding: ItemBookGridBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(book: BookItem) {
            val originalThumbnail = book.volumeInfo.imageLinks?.thumbnail ?: book.volumeInfo.imageLinks?.smallThumbnail
            val highQualityThumbnail = originalThumbnail?.replace("zoom=5", "zoom=0")?.replace("zoom=1", "zoom=0")

            // Load the high-quality thumbnail
            if (!highQualityThumbnail.isNullOrEmpty()) {
                Glide.with(binding.root.context)
                    .load(highQualityThumbnail.replace("http://", "https://"))
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_image_placeholder)
                    .into(binding.bookThumbnail)
            } else {
                binding.bookThumbnail.setImageResource(R.drawable.ic_image_placeholder)
            }

            // Calculate progress percentage
            val progressPages = book.progressPages ?: 0
            val pageCount = book.volumeInfo.pageCount ?: 0
            val progressPercentage = ReadingSession.calculateProgressPercentage(progressPages, pageCount)

            // Set progress percentage text and style
            if (progressPercentage == 100) {
                binding.bookProgressText.apply {
                    text = "100% Finished"
                    setTextColor(binding.root.context.getColor(R.color.ripple_color))
                    setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_check_purple, 0, 0, 0) // Add checkmark icon
                }
            } else {
                binding.bookProgressText.apply {
                    text = "$progressPercentage%"
                    setTextColor(binding.root.context.getColor(R.color.text_primary))
                    setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0) // Remove checkmark icon
                }
            }

            // Handle the three dots menu
            binding.bookMenu.setOnClickListener {
                showPopupMenu(it, book)
            }

            // Set click listener to navigate to book details
            binding.root.setOnClickListener {
                onBookClick?.invoke(book) ?: navigateToBookDetails(book)
            }
        }

        private fun showPopupMenu(view: View, book: BookItem) {
            val context = binding.root.context
            val popupMenu = PopupMenu(context, view)
            popupMenu.inflate(R.menu.menu_book_item)

            // Set the current page count in the menu
            val pageCount = book.volumeInfo.pageCount ?: 0
            popupMenu.menu.findItem(R.id.action_change_page_count).title =
                "Change Page Count (Current: $pageCount)"

            popupMenu.setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.action_remove_book -> {
                        onRemoveBookClick?.invoke(book)
                        true
                    }
                    R.id.action_change_page_count -> {
                        onChangePageCountClick?.invoke(book)
                        true
                    }
                    else -> false
                }
            }
            popupMenu.show()
        }

        private fun navigateToBookDetails(book: BookItem) {
            val context = binding.root.context
            val intent = Intent(context, BookDetailsActivity::class.java)

            val originalThumbnail = book.volumeInfo.imageLinks?.thumbnail ?: book.volumeInfo.imageLinks?.smallThumbnail
            val highQualityThumbnail = originalThumbnail?.replace("zoom=5", "zoom=0")?.replace("zoom=1", "zoom=0")

            intent.putExtra("title", book.volumeInfo.title)
            intent.putExtra("author", book.volumeInfo.authors?.joinToString(", ") ?: "Unknown Author")
            intent.putExtra("pageCount", book.volumeInfo.pageCount ?: 0)
            intent.putExtra("thumbnail", highQualityThumbnail) // Pass high-quality URL
            intent.putExtra("description", book.volumeInfo.description ?: "No description available.")

            context.startActivity(intent)
        }
    }


    override fun getItemViewType(position: Int): Int {
        return if (isGrid) VIEW_TYPE_GRID else VIEW_TYPE_LIST
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_GRID) {
            val binding = ItemBookGridBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            GridViewHolder(binding)
        } else {
            val binding = ItemBookSearchBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            ListViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val book = books[position]
        if (holder is ListViewHolder) {
            holder.bind(book)
        } else if (holder is GridViewHolder) {
            holder.bind(book)
        }
    }

    override fun getItemCount(): Int = books.size
}