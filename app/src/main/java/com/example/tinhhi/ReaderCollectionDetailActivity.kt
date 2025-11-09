package com.example.tinhhi

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.tinhhi.adapters.StoryAdapter
import com.example.tinhhi.databinding.ActivityReaderCollectionDetailBinding
import com.example.tinhhi.models.Story
import com.example.tinhhi.models.StoryCollection
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class ReaderCollectionDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReaderCollectionDetailBinding
    private val db = Firebase.firestore
    private var collectionId: String? = null
    private lateinit var storyAdapter: StoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReaderCollectionDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        collectionId = intent.getStringExtra(EXTRA_COLLECTION_ID)
        val collectionTitle = intent.getStringExtra(EXTRA_COLLECTION_TITLE)

        if (collectionId == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy ID bộ truyện.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupToolbar(collectionTitle)
        setupRecyclerView()
        loadStoriesInCollection()
    }

    private fun setupToolbar(title: String?) {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = title ?: "Chi tiết Bộ truyện"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun setupRecyclerView() {
        // Tái sử dụng StoryAdapter cũ của bạn
        storyAdapter = StoryAdapter(mutableListOf()) { story ->
            val intent = Intent(this, ReaderStoryDetailActivity::class.java).apply {
                putExtra(ReaderStoryDetailActivity.EXTRA_STORY_ID, story.id)
            }
            startActivity(intent)
        }
        binding.storiesRecyclerView.adapter = storyAdapter
        binding.storiesRecyclerView.layoutManager = GridLayoutManager(this, 2)
    }

    private fun loadStoriesInCollection() {
        binding.progressBar.visibility = View.VISIBLE
        binding.storiesRecyclerView.visibility = View.GONE
        binding.textViewEmpty.visibility = View.GONE

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // Bước 1: Lấy danh sách ID truyện từ bộ truyện
                val collectionDoc = db.collection("storyCollections").document(collectionId!!).get().await()
                val storyIds = collectionDoc.toObject(StoryCollection::class.java)?.storyIds ?: emptyList()

                if (storyIds.isEmpty()) {
                    // Nếu bộ truyện rỗng, hiển thị thông báo
                    withContext(Dispatchers.Main) {
                        binding.progressBar.visibility = View.GONE
                        binding.textViewEmpty.visibility = View.VISIBLE
                    }
                    return@launch
                }

                // Bước 2: Lấy thông tin các truyện dựa trên danh sách ID
                val stories = mutableListOf<Story>()
                storyIds.chunked(10).forEach { idChunk ->
                    val storyDocs = db.collection("stories")
                        .whereIn(FieldPath.documentId(), idChunk)
                        .get().await()

                    val chunkStories = storyDocs.mapNotNull { it.toObject(Story::class.java)?.copy(id = it.id) }
                    stories.addAll(chunkStories)
                }

                // Sắp xếp lại danh sách truyện cho đúng thứ tự trong bộ
                val sortedStories = stories.sortedBy { story -> storyIds.indexOf(story.id) }

                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    binding.storiesRecyclerView.visibility = View.VISIBLE
                    storyAdapter.updateStories(sortedStories)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    binding.textViewEmpty.text = "Lỗi: ${e.message}"
                    binding.textViewEmpty.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    companion object {
        const val EXTRA_COLLECTION_ID = "EXTRA_COLLECTION_ID"
        const val EXTRA_COLLECTION_TITLE = "EXTRA_COLLECTION_TITLE"
    }
}