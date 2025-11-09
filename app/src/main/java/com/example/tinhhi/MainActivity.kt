package com.example.tinhhi
import androidx.lifecycle.lifecycleScope

import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.recyclerview.widget.GridLayoutManager
import com.bumptech.glide.Glide
import com.example.tinhhi.adapters.MainAdapter
import com.example.tinhhi.databinding.ActivityMainBinding
import com.example.tinhhi.models.ChapterMetadata
import com.example.tinhhi.models.DisplayableItem
import com.example.tinhhi.models.Story
import com.example.tinhhi.models.StoryCollection
import com.example.tinhhi.utils.GameSaveManager
import com.google.android.material.card.MaterialCardView
import com.google.firebase.Firebase
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var mainAdapter: MainAdapter
    private val db = Firebase.firestore
    private val fullItemList = mutableListOf<DisplayableItem>()
    private val DEBUG_TAG = "ContinueReadingFlow"

    private var storiesListener: ListenerRegistration? = null
    private var collectionsListener: ListenerRegistration? = null
    private val currentStories = mutableListOf<Story>()
    private val currentCollections = mutableListOf<StoryCollection>()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        setupRecyclerView()
    }

    override fun onStart() {
        super.onStart()
        loadContentRealtime()
        loadAndShowContinueReading()
    }

    override fun onStop() {
        super.onStop()
        storiesListener?.remove()
        collectionsListener?.remove()
        Log.d("FIRESTORE_LIFECYCLE", "Listeners đã được dọn dẹp.")
    }

    private fun setupRecyclerView() {
        mainAdapter = MainAdapter(
            onStoryClick = { story ->
                val intent = Intent(this, ReaderStoryDetailActivity::class.java).apply {
                    putExtra(ReaderStoryDetailActivity.EXTRA_STORY_ID, story.id)
                    putExtra(ReaderStoryDetailActivity.EXTRA_STORY_TITLE, story.title)
                }
                startActivity(intent)
            },
            onCollectionClick = { collection ->
                val intent = Intent(this, ReaderCollectionDetailActivity::class.java).apply {
                    putExtra(ReaderCollectionDetailActivity.EXTRA_COLLECTION_ID, collection.id)
                    putExtra(ReaderCollectionDetailActivity.EXTRA_COLLECTION_TITLE, collection.title)
                }
                startActivity(intent)
            }
        )

        val layoutManager = GridLayoutManager(this, 2)
        // Sửa lại trong hàm setupRecyclerView()

        layoutManager.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int {
                return when (mainAdapter.getItemViewType(position)) {
                    // Thêm số 3 (TYPE_TRENDING_ROW) vào đây
                    0, 1, 3 -> 2
                    else -> 1
                }
            }
        }

        binding.storiesRecyclerView.adapter = mainAdapter
        binding.storiesRecyclerView.layoutManager = layoutManager
    }

    private fun loadAndShowContinueReading() {
        val prefs = getSharedPreferences(ReaderChapterContentActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val storyId = prefs.getString(ReaderChapterContentActivity.KEY_GLOBAL_LAST_READ_STORY_ID, null)
        val chapterIndex = prefs.getInt(ReaderChapterContentActivity.KEY_GLOBAL_LAST_READ_CHAPTER_INDEX, -1)

        if (storyId == null || chapterIndex == -1) {
            binding.continueReadingContainer.visibility = View.GONE
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val storyDoc = db.collection("stories").document(storyId).get().await()
                val story = storyDoc.toObject(Story::class.java)?.copy(id = storyDoc.id) ?: return@launch

                val chaptersMetadataSnapshot = db.collection("stories").document(storyId)
                    .collection("chapters").orderBy("timestamp").get().await()
                val chaptersMetadata = chaptersMetadataSnapshot.toObjects(ChapterMetadata::class.java)

                val chapterTitle = chaptersMetadata.getOrNull(chapterIndex)?.title ?: "Không rõ tên chương"

                runOnUiThread {
                    val container = binding.continueReadingContainer
                    val coverImageView = container.findViewById<ImageView>(R.id.iv_continue_story_cover)
                    val cardView = container.findViewById<MaterialCardView>(R.id.card_continue_reading)

                    container.findViewById<TextView>(R.id.tv_continue_story_title).text = story.title
                    container.findViewById<TextView>(R.id.tv_continue_chapter_title).text = chapterTitle

                    if (story.coverImageBase64.isNotEmpty()) {
                        try {
                            val imageBytes = Base64.decode(story.coverImageBase64, Base64.DEFAULT)
                            Glide.with(this@MainActivity)
                                .asBitmap()
                                .load(imageBytes)
                                .placeholder(R.drawable.ic_image_placeholder)
                                .error(R.drawable.ic_broken_image)
                                .into(coverImageView)
                        } catch (e: Exception) {
                            coverImageView.setImageResource(R.drawable.ic_broken_image)
                        }
                    } else {
                        coverImageView.setImageResource(R.drawable.ic_image_placeholder)
                    }

                    container.visibility = View.VISIBLE

                    cardView.setOnClickListener {
                        Log.d(DEBUG_TAG, "CardView 'Tiếp tục đọc' đã được nhấn!")
                        val intent = Intent(this@MainActivity, ReaderChapterContentActivity::class.java).apply {
                            putExtra(ReaderChapterContentActivity.EXTRA_STORY_ID, storyId)
                            putExtra(ReaderChapterContentActivity.EXTRA_CURRENT_CHAPTER_INDEX, chapterIndex)
                            putParcelableArrayListExtra(ReaderChapterContentActivity.EXTRA_ALL_CHAPTERS_METADATA, ArrayList(chaptersMetadata))
                        }
                        startActivity(intent)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.continueReadingContainer.visibility = View.GONE
                    Log.e(DEBUG_TAG, "Lỗi khi tải dữ liệu cho 'Tiếp tục đọc': ", e)
                }
            }
        }
    }

    private fun loadContentRealtime() {
        binding.progressBar.visibility = View.VISIBLE
        binding.textViewEmpty.visibility = View.GONE

        storiesListener = db.collection("stories")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("FIRESTORE_ERROR", "Lỗi lắng nghe stories: ", e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    currentStories.clear()
                    currentStories.addAll(snapshot.documents.mapNotNull { it.toObject(Story::class.java)?.copy(id = it.id) })
                    rebuildAndSubmitList()
                }
            }

        collectionsListener = db.collection("storyCollections")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w("FIRESTORE_ERROR", "Lỗi lắng nghe collections: ", e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    currentCollections.clear()
                    currentCollections.addAll(snapshot.documents.mapNotNull { it.toObject(StoryCollection::class.java)?.copy(id = it.id) })
                    rebuildAndSubmitList()
                }
            }
    }

// Trong file: MainActivity.kt

    private fun rebuildAndSubmitList() {
        val displayList = mutableListOf<DisplayableItem>()

        // === PHẦN 1: TẠO HÀNG TRUYỆN THỊNH HÀNH (ĐÃ KHÔI PHỤC) ===
        if (currentStories.isNotEmpty()) {
            // Sắp xếp tất cả truyện theo viewCount giảm dần và lấy 10 truyện đầu tiên
            val trendingStories = currentStories.sortedByDescending { it.viewCount }.take(10)

            // Chỉ thêm hàng "Thịnh Hành" nếu có ít nhất 1 truyện có viewCount > 0
            if (trendingStories.isNotEmpty() && trendingStories.first().viewCount > 0) {
                displayList.add(DisplayableItem.TrendingRow(trendingStories))
            }
        }

        // === PHẦN 2: TẠO HÀNG BỘ SƯU TẬP ===
        if (currentCollections.isNotEmpty()) {
            displayList.add(DisplayableItem.CollectionRow(currentCollections))
        }

        // === PHẦN 3: TẠO DANH SÁCH TẤT CẢ TRUYỆN ===
        if (currentStories.isNotEmpty()) {
            displayList.add(DisplayableItem.AllStoriesHeader)
            displayList.addAll(currentStories.map { DisplayableItem.StoryItem(it) })
        }

        // === PHẦN 4: CẬP NHẬT GIAO DIỆN ===
        binding.progressBar.visibility = View.GONE
        if (displayList.isEmpty()) {
            binding.textViewEmpty.visibility = View.VISIBLE
        } else {
            fullItemList.clear()
            fullItemList.addAll(displayList)
            mainAdapter.submitList(displayList)
            binding.textViewEmpty.visibility = View.GONE
        }
    }

    private fun filterContent(query: String?) {
        val filteredList = mutableListOf<DisplayableItem>()
        if (query.isNullOrBlank()) {
            filteredList.addAll(fullItemList)
        } else {
            val lowercaseQuery = query.trim().lowercase()
            fullItemList.forEach { item ->
                when(item) {
                    is DisplayableItem.CollectionRow -> filteredList.add(item)
                    is DisplayableItem.TrendingRow -> filteredList.add(item)
                    is DisplayableItem.AllStoriesHeader -> filteredList.add(item)
                    is DisplayableItem.StoryItem -> {
                        if (item.story.title.lowercase().contains(lowercaseQuery)) {
                            filteredList.add(item)
                        }
                    }
                }
            }
        }
        mainAdapter.submitList(filteredList)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        val searchItem = menu?.findItem(R.id.action_search_user)
        val searchView = searchItem?.actionView as? SearchView
        searchView?.queryHint = "Tìm kiếm truyện..."
        searchView?.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) = false
            override fun onQueryTextChange(newText: String?): Boolean {
                filterContent(newText)
                return true
            }
        })
        return true
    }

    private fun showGameLauncherDialog() {
        lifecycleScope.launch {
            val hasSave = withContext(Dispatchers.IO) {
                GameSaveManager.hasSaveFile(this@MainActivity)
            }

            if (hasSave) {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Truyện Ký Ảo")
                    .setMessage("Bạn muốn tiếp tục cuộc phiêu lưu cũ hay bắt đầu một hành trình mới?")
                    .setPositiveButton("Tiếp tục") { _, _ ->
                        launchInteractiveStory(LAUNCH_MODE_LOAD)
                    }
                    .setNeutralButton("Chơi mới") { _, _ ->
                        launchInteractiveStory(LAUNCH_MODE_NEW)
                    }
                    .setNegativeButton("Hủy", null)
                    .show()
            } else {
                launchInteractiveStory(LAUNCH_MODE_NEW)
            }
        }
    }

    private fun launchInteractiveStory(launchMode: String) {
        val intent = Intent(this, AdvancedInteractiveStoryActivity::class.java)
        intent.putExtra(EXTRA_LAUNCH_MODE, launchMode)
        startActivity(intent)
    }
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        // Chúng ta sẽ xử lý các lựa chọn trong menu ở đây
        return when (item.itemId) {

            // --- NÚT GAME (Đã có sẵn logic) ---
            R.id.action_interactive_story -> {
                showGameLauncherDialog()
                true // Đã xử lý sự kiện
            }

            // --- NÚT ĐĂNG NHẬP ADMIN (Khôi phục logic) ---
            R.id.action_admin_login -> {
                // Logic ở đây là tạo một Intent để mở màn hình LoginActivity
                val intent = Intent(this, LoginActivity::class.java)
                startActivity(intent)
                true // Đã xử lý sự kiện
            }

            // --- NÚT CÀI ĐẶT (Khôi phục logic) ---
            R.id.action_settings -> {
                // Tương tự, mở màn hình SettingsActivity
                val intent = Intent(this, SettingsActivity::class.java)
                startActivity(intent)
                true // Đã xử lý sự kiện
            }

            // Trường hợp mặc định, để hệ thống tự xử lý
            else -> super.onOptionsItemSelected(item)
        }
    }
    companion object {
        const val EXTRA_LAUNCH_MODE = "EXTRA_LAUNCH_MODE"
        const val LAUNCH_MODE_NEW = "LAUNCH_MODE_NEW"
        const val LAUNCH_MODE_LOAD = "LAUNCH_MODE_LOAD"
    }
}