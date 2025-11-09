package com.example.tinhhi

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tinhhi.adapters.ChapterAdapter
import com.example.tinhhi.databinding.ActivityStoryDetailBinding
import com.example.tinhhi.models.Chapter
import com.google.firebase.Firebase
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.toObjects

class StoryDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStoryDetailBinding
    private var storyId: String? = null
    private var storyTitle: String? = null
    private lateinit var chapterAdapter: ChapterAdapter
    private val db = Firebase.firestore

    private val chapterEditorLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            loadChapters()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStoryDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        storyId = intent.getStringExtra("STORY_ID")
        storyTitle = intent.getStringExtra("STORY_TITLE")

        if (storyId == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy ID truyện", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupToolbar()
        setupRecyclerView()

        binding.fabAddChapter.setOnClickListener {
            val intent = Intent(this, AddChapterActivity::class.java).apply {
                putExtra("STORY_ID", storyId)
            }
            chapterEditorLauncher.launch(intent)
        }

        loadChapters()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = storyTitle ?: "Chi tiết truyện"
    }

    // <<< SỬA LỖI Ở HÀM NÀY >>>
    private fun setupRecyclerView() {
        chapterAdapter = ChapterAdapter(
            mutableListOf(),
            onItemClick = { chapter, _ ->
                // Hành động khi nhấn click ngắn, có thể để trống hoặc làm gì đó sau
                Toast.makeText(this, "Chọn chương: ${chapter.title}", Toast.LENGTH_SHORT).show()
            }
        )
        // *** XÓA PHẦN BỊ LỖI ĐI ***
        // Vì ChapterAdapter đã tự xử lý long-click, chúng ta không cần gán listener ở đây nữa.
        // chapterAdapter.onItemLongClick = { chapter: Chapter ->
        //    showChapterOptionsDialog(chapter)
        // }

        binding.chaptersRecyclerView.adapter = chapterAdapter
        binding.chaptersRecyclerView.layoutManager = LinearLayoutManager(this)
    }
    // <<< KẾT THÚC SỬA LỖI >>>

    // Hàm này vẫn giữ nguyên, vì ChapterAdapter sẽ gọi nó từ bên trong.
    fun showChapterOptionsDialog(chapter: Chapter) {
        val options = arrayOf("Sửa chương", "Xóa chương", "Quản lý Bình luận")
        AlertDialog.Builder(this)
            .setTitle("Hành động cho '${chapter.title}'")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> { // Sửa chương
                        val intent = Intent(this, AddChapterActivity::class.java).apply {
                            putExtra("STORY_ID", storyId)
                            putExtra("CHAPTER_ID", chapter.id)
                        }
                        chapterEditorLauncher.launch(intent)
                    }
                    1 -> { // Xóa chương
                        showDeleteChapterConfirmationDialog(chapter)
                    }
                    2 -> { // Quản lý Bình luận
                        val intent = Intent(this, ManageCommentsActivity::class.java).apply {
                            putExtra("STORY_ID", storyId)
                            putExtra("CHAPTER_ID", chapter.id)
                            putExtra("CHAPTER_TITLE", chapter.title)
                        }
                        startActivity(intent)
                    }
                }
            }
            .show()
    }

    // --- Các hàm còn lại giữ nguyên, không có thay đổi ---

    private fun showDeleteChapterConfirmationDialog(chapter: Chapter) {
        AlertDialog.Builder(this)
            .setTitle("Xác nhận xóa")
            .setMessage("Anh có chắc muốn xóa chương '${chapter.title}' không?")
            .setPositiveButton("Xóa") { _, _ -> deleteChapter(chapter) }
            .setNegativeButton("Hủy", null)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .show()
    }

    private fun deleteChapter(chapter: Chapter) {
        val chapterId = chapter.id

        if (chapterId.isNullOrEmpty()) {
            Toast.makeText(this, "Lỗi: ID chương không hợp lệ, không thể xóa.", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE

        val storyRef = db.collection("stories").document(storyId!!)
        val chapterRef = storyRef.collection("chapters").document(chapterId)

        db.runTransaction { transaction ->
            val storySnapshot = transaction.get(storyRef)
            val currentCount = storySnapshot.getLong("chapterCount") ?: 0L
            transaction.delete(chapterRef)
            if (currentCount > 0) {
                transaction.update(storyRef, "chapterCount", currentCount - 1)
            }
        }.addOnSuccessListener {
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this, "Đã xóa chương.", Toast.LENGTH_SHORT).show()
            loadChapters()
        }.addOnFailureListener { e ->
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this, "Lỗi khi xóa chương: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadChapters() {
        binding.progressBar.visibility = View.VISIBLE
        db.collection("stories").document(storyId!!)
            .collection("chapters")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener { result ->
                binding.progressBar.visibility = View.GONE
                val chapters = result.toObjects<Chapter>()
                chapterAdapter.updateChapters(chapters)
                supportActionBar?.subtitle = "${chapters.size} chương"
            }
            .addOnFailureListener {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Lỗi tải chương: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onSupportNavigateUp()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}