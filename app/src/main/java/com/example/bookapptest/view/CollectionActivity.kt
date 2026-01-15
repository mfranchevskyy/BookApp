package com.example.bookapptest.view

import CollectionAdapter
import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bookapptest.R
import com.example.bookapptest.controller.CollectionController
import com.example.bookapptest.databinding.ActivityCollectionsBinding
import com.example.bookapptest.utils.CircularRippleDrawable
import com.example.bookapptest.utils.addPressAnimationWithRipple

class CollectionsActivity : BaseActivity() {

    private lateinit var binding: ActivityCollectionsBinding
    private lateinit var collectionAdapter: CollectionAdapter
    private val collectionController = CollectionController()

    private val defaultCollections = listOf("saved", "toBeRead") // Default collection keys

    override fun getLayoutResId(): Int {
        return R.layout.activity_collections
    }

    override fun getSelectedNavItemId(): Int {
        return R.id.nav_collections
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val contentFrame = findViewById<android.widget.FrameLayout>(R.id.contentFrame)
        binding = ActivityCollectionsBinding.inflate(layoutInflater, contentFrame, true)

        // Set up the ripple effect for Back Button
        val backBtnRippleDrawable = CircularRippleDrawable(resources.getColor(R.color.ripple_color, theme))
        binding.backBtn.background = backBtnRippleDrawable
        binding.backBtn.addPressAnimationWithRipple(backBtnRippleDrawable)

        // Set up the ripple effect for Add Button
        val addBtnRippleDrawable = CircularRippleDrawable(resources.getColor(R.color.ripple_color, theme))
        //binding.addCollectionBtn.background = addBtnRippleDrawable //Ripple effect stuck
        binding.addCollectionBtn.addPressAnimationWithRipple(addBtnRippleDrawable)

        collectionAdapter = CollectionAdapter(
            emptyList(),
            onCollectionClick = { collectionName ->
                navigateToCollectionDetails(collectionName)
            },
            onRenameClick = { collectionName ->
                if (collectionName in defaultCollections) {
                    Toast.makeText(this, "Cannot rename default collections", Toast.LENGTH_SHORT).show()
                } else {
                    showRenameCollectionDialog(collectionName)
                }
            },
            onDeleteClick = { collectionName ->
                if (collectionName in defaultCollections) {
                    Toast.makeText(this, "Cannot delete default collections", Toast.LENGTH_SHORT).show()
                } else {
                    deleteCollection(collectionName)
                }
            }
        )

        binding.collectionsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@CollectionsActivity)
            adapter = collectionAdapter
        }

        binding.backBtn.setOnClickListener {
            finish()
        }

        binding.addCollectionBtn.setOnClickListener {
            showAddCollectionDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh the collection data every time the activity is resumed
        fetchCollections()
    }

    private fun fetchCollections() {
        collectionController.fetchCollectionsWithCounts { success, collectionsWithCounts, error ->
            if (success) {
                collectionAdapter = CollectionAdapter(
                    collectionsWithCounts,
                    onCollectionClick = { collectionName ->
                        navigateToCollectionDetails(collectionName)
                    },
                    onRenameClick = { collectionName ->
                        if (collectionName in defaultCollections) {
                            Toast.makeText(this, "Cannot rename default collections", Toast.LENGTH_SHORT).show()
                        } else {
                            showRenameCollectionDialog(collectionName)
                        }
                    },
                    onDeleteClick = { collectionName ->
                        if (collectionName in defaultCollections) {
                            Toast.makeText(this, "Cannot delete default collections", Toast.LENGTH_SHORT).show()
                        } else {
                            deleteCollection(collectionName)
                        }
                    }
                )
                binding.collectionsRecyclerView.adapter = collectionAdapter
            } else {
                Toast.makeText(this, "Error fetching collections: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun navigateToCollectionDetails(collectionName: String) {
        val intent = Intent(this, CollectionDetailsActivity::class.java)
        intent.putExtra("collectionName", collectionName)
        startActivity(intent)
    }

    private fun showAddCollectionDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_collection, null)
        val dialog = Dialog(this, R.style.Theme_MyApp_Dialog)
        dialog.setContentView(dialogView)

        val collectionNameEt = dialogView.findViewById<EditText>(R.id.collectionNameEt)
        val cancelBtn = dialogView.findViewById<Button>(R.id.cancelBtn)
        val addBtn = dialogView.findViewById<Button>(R.id.addBtn)

        cancelBtn.setOnClickListener { dialog.dismiss() }

        addBtn.setOnClickListener {
            val collectionName = collectionNameEt.text.toString().trim()
            if (collectionName.isEmpty()) {
                Toast.makeText(this, "Collection name cannot be empty", Toast.LENGTH_SHORT).show()
            } else {
                // Clear focus and manually reset the button state
                addBtn.isPressed = false
                addBtn.isEnabled = false
                addBtn.post {
                    addNewCollection(collectionName)
                    addBtn.isEnabled = true
                    dialog.dismiss()
                }
            }
        }

        dialog.setCancelable(true)
        dialog.show()
    }

    private fun showRenameCollectionDialog(oldName: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_collection, null)
        val dialog = Dialog(this, R.style.Theme_MyApp_Dialog)
        dialog.setContentView(dialogView)

        val collectionNameEt = dialogView.findViewById<EditText>(R.id.collectionNameEt)
        val cancelBtn = dialogView.findViewById<Button>(R.id.cancelBtn)
        val renameBtn = dialogView.findViewById<Button>(R.id.addBtn)

        collectionNameEt.setText(oldName)
        renameBtn.text = "Rename"

        cancelBtn.setOnClickListener { dialog.dismiss() }

        renameBtn.setOnClickListener {
            val newName = collectionNameEt.text.toString().trim()
            if (newName.isEmpty()) {
                Toast.makeText(this, "Collection name cannot be empty", Toast.LENGTH_SHORT).show()
            } else {
                renameCollection(oldName, newName)
                dialog.dismiss()
            }
        }

        dialog.setCancelable(true)
        dialog.show()
    }

    private fun addNewCollection(collectionName: String) {
        collectionController.createCollection(collectionName) { success, error ->
            if (success) {
                fetchCollections()
            } else {
                Toast.makeText(this, "Error adding collection: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun renameCollection(oldName: String, newName: String) {
        collectionController.renameCollection(oldName, newName) { success, error ->
            if (success) {
                fetchCollections()
            } else {
                Toast.makeText(this, "Error renaming collection: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteCollection(collectionName: String) {
        collectionController.deleteCollection(collectionName) { success, error ->
            if (success) {
                fetchCollections()
            } else {
                Toast.makeText(this, "Error deleting collection: $error", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
