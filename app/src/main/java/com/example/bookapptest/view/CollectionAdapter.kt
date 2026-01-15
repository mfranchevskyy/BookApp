import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.MenuInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.RecyclerView
import com.example.bookapptest.R
import com.example.bookapptest.databinding.ItemCollectionBinding

class CollectionAdapter(
    private val collections: List<Pair<String, Int>>, // Pair of collection name and item count
    private val onCollectionClick: (String) -> Unit,  // Callback for collection item clicks
    private val onRenameClick: ((String) -> Unit)? = null, // Callback for renaming (nullable)
    private val onDeleteClick: ((String) -> Unit)? = null  // Callback for deletion (nullable)
) : RecyclerView.Adapter<CollectionAdapter.CollectionViewHolder>() {

    private val collectionNameMap = mapOf(
        "saved" to "Saved",
        "toBeRead" to "To be read"
    )

    inner class CollectionViewHolder(private val binding: ItemCollectionBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(collection: Pair<String, Int>) {
            val collectionKey = collection.first
            val itemCount = collection.second

            val displayName = collectionNameMap[collectionKey] ?: collectionKey
            binding.collectionNameTv.text = "$displayName ($itemCount)" // Display name with count

            // Invoke the onCollectionClick callback when the root view is clicked
            binding.root.setOnClickListener {
                onCollectionClick(collectionKey)
            }

            // Hide or show menu based on callbacks provided
            if (onRenameClick == null || onDeleteClick == null) {
                binding.menuBtn.visibility = View.GONE
            } else {
                binding.menuBtn.visibility = View.VISIBLE
                binding.menuBtn.setOnClickListener { view ->
                    showPopupMenu(view, collectionKey)
                }
            }
        }

        private fun showPopupMenu(view: View, collectionKey: String) {
            val popupMenu = PopupMenu(view.context, view)
            MenuInflater(view.context).inflate(R.menu.menu_collection_item, popupMenu.menu)

            popupMenu.setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.action_rename -> {
                        onRenameClick?.invoke(collectionKey)
                        true
                    }
                    R.id.action_delete -> {
                        onDeleteClick?.invoke(collectionKey)
                        true
                    }
                    else -> false
                }
            }
            popupMenu.show()
        }

    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CollectionViewHolder {
        val binding = ItemCollectionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CollectionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CollectionViewHolder, position: Int) {
        holder.bind(collections[position])
    }

    override fun getItemCount(): Int = collections.size
}