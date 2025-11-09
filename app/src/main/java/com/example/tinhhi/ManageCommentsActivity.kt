package com.example.tinhhi

import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tinhhi.adapters.AdminCommentAdapter
import com.example.tinhhi.databinding.ActivityManageCommentsBinding
import com.example.tinhhi.models.Comment
import com.google.firebase.Firebase
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.toObjects

class ManageCommentsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityManageCommentsBinding
    private lateinit var commentAdapter: AdminCommentAdapter
    private val db = Firebase.firestore
    private var storyId: String? = null
    private var chapterId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityManageCommentsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        storyId = intent.getStringExtra("STORY_ID")
        chapterId = intent.getStringExtra("CHAPTER_ID")
        val chapterTitle = intent.getStringExtra("CHAPTER_TITLE")

        if (storyId == null || chapterId == null) {
            Toast.makeText(this, "Lỗi: Thiếu ID truyện hoặc chương.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        setupToolbar(chapterTitle)
        setupRecyclerView()
        loadComments()
    }

    private fun setupToolbar(title: String?) {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Bình luận: ${title ?: ""}"
    }

    private fun setupRecyclerView() {
        commentAdapter = AdminCommentAdapter(
            mutableListOf(),
            onDeleteClick = { comment ->
                showDeleteConfirmationDialog(comment)
            }
        )
        binding.commentsRecyclerView.apply {
            adapter = commentAdapter
            layoutManager = LinearLayoutManager(this@ManageCommentsActivity)
            addItemDecoration(DividerItemDecoration(this@ManageCommentsActivity, LinearLayoutManager.VERTICAL))
        }
    }

    // <<< SỬA ĐỔI QUAN TRỌNG Ở ĐÂY >>>
    private fun loadComments() {
        binding.progressBar.visibility = View.VISIBLE
        binding.textViewEmpty.visibility = View.GONE
        binding.commentsRecyclerView.visibility = View.GONE

        db.collection("stories").document(storyId!!)
            .collection("chapters").document(chapterId!!)
            .collection("comments").orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { querySnapshot ->
                binding.progressBar.visibility = View.GONE
                if (querySnapshot.isEmpty) {
                    binding.textViewEmpty.visibility = View.VISIBLE
                } else {
                    // Duyệt qua từng document để lấy cả ID và dữ liệu
                    val comments = querySnapshot.documents.mapNotNull { document ->
                        // Chuyển đổi document thành đối tượng Comment
                        val comment = document.toObject(Comment::class.java)
                        // Gán ID của document vào đối tượng và trả về
                        comment?.copy(id = document.id)
                    }

                    commentAdapter.updateComments(comments)
                    binding.commentsRecyclerView.visibility = View.VISIBLE
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Lỗi khi tải bình luận: ${e.message}", Toast.LENGTH_SHORT).show()
                binding.textViewEmpty.text = "Lỗi khi tải bình luận."
                binding.textViewEmpty.visibility = View.VISIBLE
            }
    }

    private fun showDeleteConfirmationDialog(comment: Comment) {
        AlertDialog.Builder(this)
            .setTitle("Xác nhận xóa")
            .setMessage("Anh có chắc muốn xóa bình luận này không?\n\n\"${comment.text}\"")
            .setPositiveButton("Xóa") { _, _ -> deleteComment(comment) }
            .setNegativeButton("Hủy", null)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .show()
    }

    // <<< SỬA LỖI Ở HÀM NÀY >>>
    private fun deleteComment(comment: Comment) {
        val commentId = comment.id
        // Bắt lỗi null hoặc rỗng một cách an toàn
        if (commentId.isNullOrEmpty()) {
            Toast.makeText(this, "Lỗi: ID bình luận không hợp lệ.", Toast.LENGTH_SHORT).show()
            return // Dừng hàm ngay lập tức
        }

        // Sau khi kiểm tra, trình biên dịch Kotlin biết chắc chắn commentId là một String hợp lệ
        db.collection("stories").document(storyId!!)
            .collection("chapters").document(chapterId!!)
            .collection("comments").document(commentId) // Giờ đây an toàn để dùng
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Đã xóa bình luận.", Toast.LENGTH_SHORT).show()
                loadComments()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Lỗi khi xóa bình luận: ${e.message}", Toast.LENGTH_SHORT).show()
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