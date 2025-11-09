package com.example.tinhhi

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tinhhi.adapters.AdminStoryAdapter
import com.example.tinhhi.databinding.ActivityCollectionDetailBinding
import com.example.tinhhi.models.Story
import com.example.tinhhi.models.StoryCollection
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class CollectionDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCollectionDetailBinding
    private val db = Firebase.firestore
    private var collectionId: String? = null
    private lateinit var storyAdapter: AdminStoryAdapter
    private var currentStoryIds = ArrayList<String>()

    private val manageStoriesLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            loadCollectionAndStories()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCollectionDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        collectionId = intent.getStringExtra(EXTRA_COLLECTION_ID)
        val collectionTitle = intent.getStringExtra(EXTRA_COLLECTION_TITLE)

        if (collectionId == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy ID bộ truyện", Toast.LENGTH_SHORT).show()
            finish(); return
        }
        setupToolbar(collectionTitle)
        setupRecyclerView()
        loadCollectionAndStories()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.collection_detail_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_manage_stories -> {
                val intent = Intent(this, SelectStoriesActivity::class.java).apply {
                    putExtra(SelectStoriesActivity.EXTRA_COLLECTION_ID, collectionId)
                    putStringArrayListExtra(SelectStoriesActivity.EXTRA_EXISTING_STORY_IDS, currentStoryIds)
                }
                manageStoriesLauncher.launch(intent)
                true
            }
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupToolbar(title: String?) {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = title ?: "Chi tiết Bộ Truyện"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun setupRecyclerView() {
        storyAdapter = AdminStoryAdapter(mutableListOf(),
            onStoryClick = { story ->
                val intent = Intent(this, StoryDetailActivity::class.java).apply {
                    putExtra("STORY_ID", story.id)
                    putExtra("STORY_TITLE", story.title)
                }
                startActivity(intent)
            },
            onEditClick = {},
            onDeleteClick = { story -> removeStoryFromCollection(story) }
        )
        binding.storiesInCollectionRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.storiesInCollectionRecyclerView.adapter = storyAdapter
    }

    private fun removeStoryFromCollection(story: Story) {
        if (collectionId == null) return
        db.collection("storyCollections").document(collectionId!!).update("storyIds", FieldValue.arrayRemove(story.id)).addOnSuccessListener {
            Toast.makeText(this, "'${story.title}' đã được xóa khỏi bộ.", Toast.LENGTH_SHORT).show()
            loadCollectionAndStories()
        }.addOnFailureListener { Toast.makeText(this, "Lỗi khi xóa.", Toast.LENGTH_SHORT).show() }
    }

    private fun loadCollectionAndStories() {
        binding.progressBar.visibility = View.VISIBLE
        binding.storiesInCollectionRecyclerView.visibility = View.GONE
        binding.textViewEmpty.visibility = View.GONE

        if (collectionId == null) {
            binding.progressBar.visibility = View.GONE; return
        }
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val collectionSnapshot = db.collection("storyCollections").document(collectionId!!).get().await()
                val storyIds = collectionSnapshot.toObject(StoryCollection::class.java)?.storyIds ?: emptyList()

                withContext(Dispatchers.Main) {
                    currentStoryIds.clear()
                    currentStoryIds.addAll(storyIds)
                }
                val storiesInCollection = mutableListOf<Story>()
                if (storyIds.isNotEmpty()) {
                    storyIds.chunked(10).forEach { chunkOfIds ->
                        val storySnapshots = db.collection("stories").whereIn(FieldPath.documentId(), chunkOfIds).get().await()
                        val stories = storySnapshots.documents.mapNotNull { doc -> doc.toObject(Story::class.java)?.copy(id = doc.id) }
                        storiesInCollection.addAll(stories)
                    }
                }
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    if (storiesInCollection.isEmpty()) {
                        binding.textViewEmpty.visibility = View.VISIBLE
                    } else {
                        binding.storiesInCollectionRecyclerView.visibility = View.VISIBLE
                        val sortedStories = storiesInCollection.sortedBy { story -> storyIds.indexOf(story.id) }
                        storyAdapter.updateStories(sortedStories)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    binding.textViewEmpty.text = "Lỗi tải truyện: ${e.message}"
                    binding.textViewEmpty.visibility = View.VISIBLE
                }
            }
        }
    }

    companion object {
        const val EXTRA_COLLECTION_ID = "EXTRA_COLLECTION_ID"
        const val EXTRA_COLLECTION_TITLE = "EXTRA_COLLECTION_TITLE"
    }
}