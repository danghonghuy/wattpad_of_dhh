package com.example.tinhhi

import android.widget.TextView
import android.widget.ProgressBar
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tinhhi.adapters.ChapterAdapter
import com.example.tinhhi.databinding.ActivityReaderStoryDetailBinding
import com.example.tinhhi.models.Chapter
import com.example.tinhhi.models.ChapterMetadata
import com.google.firebase.Firebase
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.File
import java.io.FileOutputStream

class ReaderStoryDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReaderStoryDetailBinding
    private lateinit var chapterAdapter: ChapterAdapter
    private val db = Firebase.firestore
    private var chaptersListener: ListenerRegistration? = null
    private var storyId: String? = null
    // THÊM BIẾN NÀY
    private var storyTitleForExport: String? = null

    companion object {
        const val EXTRA_STORY_ID = "STORY_ID"
        const val EXTRA_STORY_TITLE = "STORY_TITLE"
        const val PREFS_NAME = "StoryReaderPrefs"
        const val KEY_LAST_READ_PREFIX = "last_read_index_"
    }

    // ================= SỬA LẠI HÀM ONCREATE =================
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReaderStoryDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        storyId = intent.getStringExtra(EXTRA_STORY_ID)
        val storyTitle = intent.getStringExtra(EXTRA_STORY_TITLE)
        // Lưu lại tên truyện để dùng cho việc đặt tên file
        this.storyTitleForExport = storyTitle

        if (storyId == null) {
            Toast.makeText(this, "Lỗi: Không tìm thấy truyện.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setupToolbar(storyTitle)
        setupRecyclerView()
    }

    // ================= CÁC HÀM GỐC GIỮ NGUYÊN =================
    override fun onStart() {
        super.onStart()
        storyId?.let { loadChaptersRealtime(it) }
    }

    override fun onResume() {
        super.onResume()
        loadAndScrollToLastReadPosition()
    }

    override fun onStop() {
        super.onStop()
        chaptersListener?.remove()
    }

    private fun setupToolbar(storyTitle: String?) {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = storyTitle
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun setupRecyclerView() {
        chapterAdapter = ChapterAdapter(
            mutableListOf(),
            onItemClick = { _, position ->
                val currentStoryId = storyId
                if (currentStoryId.isNullOrEmpty()) {
                    Toast.makeText(this, "Lỗi: Không tìm thấy ID truyện.", Toast.LENGTH_SHORT).show()
                    return@ChapterAdapter
                }

                val allChaptersList = chapterAdapter.getChapters()
                if (allChaptersList.isEmpty()) return@ChapterAdapter

                val allMetadata = ArrayList(allChaptersList.map { chapter ->
                    ChapterMetadata(chapter.id, chapter.title, chapter.chapterNumber, chapter.timestamp)
                })

                val intent = Intent(this, ReaderChapterContentActivity::class.java).apply {
                    putExtra(ReaderChapterContentActivity.EXTRA_STORY_ID, currentStoryId)
                    putParcelableArrayListExtra(ReaderChapterContentActivity.EXTRA_ALL_CHAPTERS_METADATA, allMetadata)
                    putExtra(ReaderChapterContentActivity.EXTRA_CURRENT_CHAPTER_INDEX, position)
                }
                startActivity(intent)
            }
        )
        binding.chaptersRecyclerView.adapter = chapterAdapter
        binding.chaptersRecyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun loadChaptersRealtime(storyId: String) {
        if (chapterAdapter.itemCount == 0) {
            binding.progressBar.visibility = View.VISIBLE
        }

        chaptersListener = db.collection("stories").document(storyId)
            .collection("chapters")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                binding.progressBar.visibility = View.GONE
                if (error != null) { return@addSnapshotListener }
                if (snapshot != null) {
                    val hadChapters = chapterAdapter.itemCount > 0
                    val chapters = snapshot.toObjects(Chapter::class.java)
                    chapterAdapter.updateChapters(chapters)
                    supportActionBar?.subtitle = "${chapters.size} chương"

                    if (!hadChapters && chapters.isNotEmpty()) {
                        loadAndScrollToLastReadPosition()
                    }
                }
            }
    }

    private fun loadAndScrollToLastReadPosition() {
        storyId?.let {
            val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastIndex = prefs.getInt("$KEY_LAST_READ_PREFIX$it", 0)

            chapterAdapter.setLastReadIndex(lastIndex)

            if (lastIndex > 0 && lastIndex < chapterAdapter.itemCount) {
                binding.chaptersRecyclerView.post {
                    (binding.chaptersRecyclerView.layoutManager as LinearLayoutManager)
                        .scrollToPositionWithOffset(lastIndex, 0)
                }
            }
        }
    }

    // ================= THÊM MỚI 2 HÀM CHO MENU =================
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.story_detail_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_export_word -> {
                AlertDialog.Builder(this)
                    .setTitle("Xác nhận xuất file")
                    .setMessage("Quá trình này sẽ tải nội dung của tất cả các chương. Bạn có muốn tiếp tục không?")
                    .setPositiveButton("Đồng ý") { _, _ ->
                        exportStoryToWord()
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    private fun openDownloadsFolder() {
        val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK

        // Kiểm tra xem có ứng dụng nào có thể xử lý việc mở thư mục Downloads không
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "Không tìm thấy ứng dụng quản lý tệp tin.", Toast.LENGTH_LONG).show()
        }
    }
    // ================= THÊM MỚI HÀM XUẤT FILE WORD =================
    private fun exportStoryToWord() {
        val currentStoryId = storyId ?: return

        // <<< THAY ĐỔI 1: Chuẩn bị view và các thành phần của dialog trước >>>
        // Inflate a custom view for the dialog.
        val dialogView = layoutInflater.inflate(R.layout.dialog_progress, null)
        val progressBar = dialogView.findViewById<ProgressBar>(R.id.progress_bar_horizontal)
        val progressText = dialogView.findViewById<TextView>(R.id.progress_text)
        val progressDetailText = dialogView.findViewById<TextView>(R.id.progress_detail_text)

        // Create the dialog using the custom view.
        val progressDialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(false)
            .show()


        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // 1. Get metadata from adapter
                val chaptersMetadata = chapterAdapter.getChapters().map {
                    ChapterMetadata(it.id, it.title, it.chapterNumber, it.timestamp)
                }

                if (chaptersMetadata.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        progressDialog.dismiss()
                        Toast.makeText(this@ReaderStoryDetailActivity, "Không có chương nào để xuất.", Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }

                val totalChapters = chaptersMetadata.size

                // <<< THAY ĐỔI 2: Cài đặt giá trị ban đầu cho ProgressBar >>>
                withContext(Dispatchers.Main) {
                    progressText.text = "Đang tải nội dung các chương..."
                    progressBar.max = totalChapters
                    progressBar.progress = 0
                    progressDetailText.text = "0/${totalChapters}"
                }


                // 2. Download content for each chapter
                val chaptersWithContent = mutableListOf<Pair<String, String>>()

                // <<< THAY ĐỔI 3: Dùng forEachIndexed để cập nhật tiến độ trong vòng lặp >>>
                chaptersMetadata.forEachIndexed { index, meta ->
                    val chapterDoc = db.collection("stories").document(currentStoryId)
                        .collection("chapters").document(meta.id!!).get().await()
                    val content = chapterDoc.getString("content") ?: ""

                    val chapterTitle = meta.title ?: "Chương không có tên"
                    chaptersWithContent.add(Pair(chapterTitle, content))

                    // <<< THAY ĐỔI 4: Cập nhật UI trên Main thread >>>
                    // Chuyển sang Main thread để cập nhật giao diện
                    withContext(Dispatchers.Main) {
                        // Cập nhật thanh progress
                        progressBar.progress = index + 1
                        // Cập nhật text hiển thị số chương
                        progressDetailText.text = "${index + 1}/${totalChapters}"
                    }
                }

                // <<< THAY ĐỔI 5: Thông báo cho người dùng biết đang tạo file Word >>>
                withContext(Dispatchers.Main) {
                    progressText.text = "Đang tạo file Word..."
                    progressDetailText.text = "Vui lòng chờ trong giây lát..."
                }


                // 3. Create Word document
                // ... (Phần code tạo document giữ nguyên)
                val document = XWPFDocument()

                document.createParagraph().createRun().apply {
                    setText(storyTitleForExport ?: "Nội dung truyện")
                    isBold = true
                    setFontSize(22)
                }

                chaptersWithContent.forEach { (chapterTitle, chapterContent) ->
                    document.createParagraph().createRun().apply {
                        addBreak()
                        setText(chapterTitle)
                        isBold = true
                        setFontSize(16)
                    }
                    chapterContent.split('\n').forEach { line ->
                        document.createParagraph().createRun().setText(line)
                    }
                    val pageBreakParagraph = document.createParagraph()
                    pageBreakParagraph.isPageBreak = true
                }

                // 4. Save the file to Downloads directory
                // ... (Phần code lưu file giữ nguyên)
                val safeTitle = storyTitleForExport
                    ?.trim()
                    ?.replace("\\s+".toRegex(), "_")
                    ?: "truyen"
                val fileName = "$safeTitle.docx"

                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val file = File(downloadsDir, fileName)
                FileOutputStream(file).use { fileOut ->
                    document.write(fileOut)
                }
                document.close()

                // 5. Notify user of success
                // ... (Phần code thông báo thành công giữ nguyên)
                withContext(Dispatchers.Main) {
                    progressDialog.dismiss()
                    AlertDialog.Builder(this@ReaderStoryDetailActivity)
                        .setTitle("Xuất thành công!")
                        .setMessage("File đã được lưu tại thư mục Downloads với tên:\n$fileName")
                        .setPositiveButton("OK", null)
                        .setNeutralButton("Đến vị trí đã lưu") { _, _ ->
                            openDownloadsFolder()
                        }
                        .show()
                }

            } catch (e: Exception) {
                // Handle errors
                withContext(Dispatchers.Main) {
                    progressDialog.dismiss()
                    Toast.makeText(this@ReaderStoryDetailActivity, "Xuất file thất bại: ${e.message}", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            }
        }
    }
}