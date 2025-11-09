package com.example.tinhhi

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.tinhhi.databinding.ActivityAddChapterBinding
import com.example.tinhhi.models.Chapter
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore

class AddChapterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddChapterBinding
    private var storyId: String? = null
    private var chapterId: String? = null
    private var isEditMode = false
    private val db = Firebase.firestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddChapterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        storyId = intent.getStringExtra("STORY_ID")
        chapterId = intent.getStringExtra("CHAPTER_ID")
        isEditMode = chapterId != null

        if (storyId == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy ID truyện", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupToolbar()

        if (isEditMode) {
            loadChapterData()
        }

        binding.btnSaveChapter.setOnClickListener {
            saveChapter()
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = if (isEditMode) "Sửa Chương" else "Thêm Chương Mới"
    }

    private fun loadChapterData() {
        binding.progressBar.visibility = View.VISIBLE
        db.collection("stories").document(storyId!!)
            .collection("chapters").document(chapterId!!)
            .get()
            .addOnSuccessListener { document ->
                binding.progressBar.visibility = View.GONE
                if (document != null && document.exists()) {
                    val chapter = document.toObject(Chapter::class.java)
                    binding.etChapterTitle.setText(chapter?.title)
                    binding.etChapterContent.setText(chapter?.content)
                } else {
                    Toast.makeText(this, "Không tìm thấy chương để sửa", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Lỗi khi tải dữ liệu chương: ${e.message}", Toast.LENGTH_LONG).show()
                finish()
            }
    }

    // <<< NÂNG CẤP LOGIC LƯU BẰNG TRANSACTION >>>
    private fun saveChapter() {
        val title = binding.etChapterTitle.text.toString().trim()
        val content = binding.etChapterContent.text.toString().trim()

        if (title.isEmpty() || content.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đủ tiêu đề và nội dung", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        val storyRef = db.collection("stories").document(storyId!!)

        db.runTransaction { transaction ->
            if (isEditMode) {
                // Chế độ Sửa: Chỉ cần update chương
                val chapterRef = storyRef.collection("chapters").document(chapterId!!)
                val chapterUpdates = mapOf("title" to title, "content" to content)
                transaction.update(chapterRef, chapterUpdates)
            } else {
                // Chế độ Thêm mới: Phải thêm chương MỚI và tăng chapterCount
                val storySnapshot = transaction.get(storyRef)
                val currentCount = storySnapshot.getLong("chapterCount") ?: 0

                val newChapterRef = storyRef.collection("chapters").document()
                val chapter = Chapter(id = newChapterRef.id, title = title, content = content)

                transaction.set(newChapterRef, chapter)
                transaction.update(storyRef, "chapterCount", currentCount + 1)
            }
            null // Transaction phải trả về một giá trị, ở đây không cần nên trả về null
        }.addOnSuccessListener {
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this, "Lưu thành công!", Toast.LENGTH_SHORT).show()
            setResult(RESULT_OK)
            finish()
        }.addOnFailureListener { e ->
            binding.progressBar.visibility = View.GONE
            Toast.makeText(this, "Lỗi khi lưu: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}