package com.example.tinhhi

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tinhhi.adapters.SelectableStory
import com.example.tinhhi.adapters.SelectableStoryAdapter
import com.example.tinhhi.databinding.ActivitySelectStoriesBinding
import com.example.tinhhi.models.Story
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class SelectStoriesActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySelectStoriesBinding
    private val db = Firebase.firestore
    private lateinit var adapter: SelectableStoryAdapter

    private var collectionId: String? = null
    private lateinit var existingStoryIds: Set<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySelectStoriesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Lấy dữ liệu từ Intent
        collectionId = intent.getStringExtra(EXTRA_COLLECTION_ID)
        val idsList = intent.getStringArrayListExtra(EXTRA_EXISTING_STORY_IDS) ?: arrayListOf()
        existingStoryIds = idsList.toSet()

        if (collectionId == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy ID bộ truyện.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupToolbar()
        setupRecyclerView()
        loadAllStories()

        binding.buttonSaveSelection.setOnClickListener {
            saveSelection()
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Chọn truyện cho bộ"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        adapter = SelectableStoryAdapter(mutableListOf())
        binding.storiesToSelectRecyclerView.adapter = adapter
        binding.storiesToSelectRecyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun loadAllStories() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val storySnapshots = db.collection("stories")
                    .orderBy("title", Query.Direction.ASCENDING)
                    .get().await()

                val allStories = storySnapshots.documents.mapNotNull {
                    it.toObject(Story::class.java)?.copy(id = it.id)
                }

                val selectableList = allStories.map { story ->
                    SelectableStory(story, isSelected = existingStoryIds.contains(story.id))
                }

                adapter.updateData(selectableList)
                binding.progressBar.visibility = View.GONE
            } catch (e: Exception) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this@SelectStoriesActivity, "Lỗi tải danh sách truyện: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveSelection() {
        binding.progressBar.visibility = View.VISIBLE
        binding.buttonSaveSelection.isEnabled = false

        val newSelectedIds = adapter.getSelectedStoryIds()

        lifecycleScope.launch {
            try {
                db.collection("storyCollections").document(collectionId!!)
                    .update("storyIds", newSelectedIds)
                    .await()

                // Sửa lỗi ở đây:
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@SelectStoriesActivity, "Đã cập nhật bộ truyện!", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK) // Báo cho Activity trước biết là đã thành công
                    finish()
                }
            } catch (e: Exception) {
                // Sửa lỗi ở đây:
                withContext(Dispatchers.Main) {
                    binding.progressBar.visibility = View.GONE
                    binding.buttonSaveSelection.isEnabled = true
                    Toast.makeText(this@SelectStoriesActivity, "Lỗi khi lưu: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    companion object {
        const val EXTRA_COLLECTION_ID = "EXTRA_COLLECTION_ID"
        const val EXTRA_EXISTING_STORY_IDS = "EXTRA_EXISTING_STORY_IDS"
    }
}