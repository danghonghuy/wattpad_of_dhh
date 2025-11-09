package com.example.tinhhi

import LinedPaperDrawable
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.text.Spannable
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.util.Log
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RatingBar
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.tinhhi.adapters.CommentAdapter
import com.example.tinhhi.databinding.ActivityReaderChapterContentBinding
import com.example.tinhhi.databinding.BottomSheetCommentsRatingBinding
import com.example.tinhhi.databinding.BottomSheetDisplaySettingsBinding
import com.example.tinhhi.databinding.BottomSheetTtsSettingsBinding
import com.example.tinhhi.models.ChapterMetadata
import com.example.tinhhi.models.Comment
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.tabs.TabLayout
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import io.noties.markwon.Markwon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class ReaderChapterContentActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityReaderChapterContentBinding
    private lateinit var chaptersMetadata: List<ChapterMetadata>
    private var currentChapterIndex: Int = -1
    private var storyId: String? = null
    private val db = Firebase.firestore
    private lateinit var markwon: Markwon

    private lateinit var commentAdapter: CommentAdapter

    private var areControlsVisible = true
    private var appBarHeight = 0
    private var bottomNavHeight = 0
    private var lastScrollY = 0
    private var currentThemeMode = 0
    private var currentFontSize = 18f
    private var currentFontFamily = "default"

    private lateinit var tts: TextToSpeech
    private var isTtsInitialized = false
    private var isSpeaking = false
    private var sentences = listOf<String>()
    private var currentSentenceIndex = 0
    private var currentSpeechRate = 1.0f
    private var currentPitch = 1.0f

    companion object {
        private const val TAG = "ReaderChapterActivity"
        const val EXTRA_STORY_ID = "STORY_ID"
        const val EXTRA_ALL_CHAPTERS_METADATA = "ALL_CHAPTERS_METADATA"
        const val EXTRA_CURRENT_CHAPTER_INDEX = "CURRENT_CHAPTER_INDEX"
        const val PREFS_NAME = "StoryReaderPrefs"
        const val KEY_GLOBAL_LAST_READ_STORY_ID = "global_last_read_story_id"
        const val KEY_GLOBAL_LAST_READ_CHAPTER_INDEX = "global_last_read_chapter_index"
        const val KEY_LAST_READ_PREFIX = "last_read_index_"
        const val KEY_RATED_CHAPTER_PREFIX = "rated_chapter_"
        const val KEY_THEME_MODE = "reader_theme_mode"
        const val KEY_FONT_SIZE = "reader_font_size"
        const val KEY_FONT_FAMILY = "reader_font_family"
        const val KEY_SPEECH_RATE = "reader_speech_rate"
        const val KEY_PITCH = "reader_pitch"
        const val KEY_VOICE_NAME = "reader_voice_name"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storyId = intent.getStringExtra(EXTRA_STORY_ID)
        chaptersMetadata = intent.getParcelableArrayListExtra(EXTRA_ALL_CHAPTERS_METADATA) ?: emptyList()
        currentChapterIndex = intent.getIntExtra(EXTRA_CURRENT_CHAPTER_INDEX, -1)
        binding = ActivityReaderChapterContentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        markwon = Markwon.create(this)

        if (storyId == null || chaptersMetadata.isEmpty() || currentChapterIndex == -1) {
            Toast.makeText(this, "Lỗi dữ liệu truyện, không thể mở.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        incrementStoryViewCount()
        setupToolbar()
        setupNavigationButtons()
        loadPreferences()
        applyDisplaySettings()
        setupScrollListener()
        setupCustomSelectionMenu()
        loadAndDisplayChapterContent(chaptersMetadata[currentChapterIndex])
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale("vi", "VN"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("TTS", "Ngôn ngữ Tiếng Việt không được hỗ trợ.")
            } else {
                isTtsInitialized = true
                val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val savedVoiceName = prefs.getString(KEY_VOICE_NAME, null)
                if (savedVoiceName != null) {
                    val voiceToSet = tts.voices.find { it.name == savedVoiceName }
                    if (voiceToSet != null) {
                        tts.setVoice(voiceToSet)
                    }
                }
                setupTtsListener()
                invalidateOptionsMenu()
            }
        } else {
            Log.e("TTS", "Khởi tạo TextToSpeech thất bại!")
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }

    private fun incrementStoryViewCount() {
        storyId?.let { sId ->
            db.collection("stories").document(sId).update("viewCount", FieldValue.increment(1))
        }
    }

    private fun showDisplaySettingsSheet() {
        val dialog = BottomSheetDialog(this)
        val sheetBinding = BottomSheetDisplaySettingsBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)
        val minFontSize = 12f
        val maxFontSize = 30f

        fun updatePreview() {
            sheetBinding.tvPreviewText.textSize = currentFontSize
            val typeface = try {
                when (currentFontFamily) {
                    "serif" -> ResourcesCompat.getFont(this, R.font.merriweather_regular)
                    "noto_sans" -> ResourcesCompat.getFont(this, R.font.noto_sans_regular)
                    "silkscreen" -> ResourcesCompat.getFont(this, R.font.silkscreen_regular)
                    else -> null
                }
            } catch (e: Exception) { null }
            sheetBinding.tvPreviewText.typeface = typeface
        }

        sheetBinding.seekbarFontSize.max = (maxFontSize - minFontSize).toInt()
        sheetBinding.seekbarFontSize.progress = (currentFontSize - minFontSize).toInt()
        updatePreview()

        val initialChipId = when (currentFontFamily) {
            "serif" -> R.id.chip_font_serif
            "noto_sans" -> R.id.chip_font_noto_sans
            "silkscreen" -> R.id.chip_font_silkscreen
            else -> R.id.chip_font_default
        }
        sheetBinding.chipGroupFonts.check(initialChipId)

        sheetBinding.seekbarFontSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    currentFontSize = minFontSize + progress
                    updatePreview()
                    applyDisplaySettings()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        sheetBinding.chipGroupFonts.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                currentFontFamily = when (checkedIds[0]) {
                    R.id.chip_font_serif -> "serif"
                    R.id.chip_font_noto_sans -> "noto_sans"
                    R.id.chip_font_silkscreen -> "silkscreen"
                    else -> "default"
                }
                updatePreview()
                applyDisplaySettings()
            }
        }
        dialog.show()
    }

    private fun applyDisplaySettings() {
        // 0: Sepia, 1: Sáng, 2: Tối, 3: Bảo vệ mắt, 4: Trang sách, 5: Tương phản cao
        val (bgColorRes, textColorRes) = when (currentThemeMode) {
            1 -> R.color.reader_light_bg to R.color.reader_light_text
            2 -> R.color.reader_dark_bg to R.color.reader_dark_text
            3 -> R.color.reader_eye_care_bg to R.color.reader_eye_care_text
            4 -> R.color.reader_paper_bg to R.color.reader_paper_text // Chế độ trang sách
            5 -> R.color.reader_high_contrast_bg to R.color.reader_high_contrast_text
            else -> R.color.reader_sepia_bg to R.color.reader_sepia_text
        }
        val backgroundColor = ContextCompat.getColor(this, bgColorRes)
        val textColor = ContextCompat.getColor(this, textColorRes)

        // Áp dụng font chữ và kích thước chữ (logic này vẫn đúng)
        binding.tvChapterContent.textSize = currentFontSize
        if (currentThemeMode == 5) {
            // Chế độ tương phản cao dùng font đậm
            val currentTypeface = binding.tvChapterContent.typeface
            binding.tvChapterContent.setTypeface(currentTypeface, Typeface.BOLD)
        } else {
            val typeface = try {
                when (currentFontFamily) {
                    "serif" -> ResourcesCompat.getFont(this, R.font.merriweather_regular)
                    "noto_sans" -> ResourcesCompat.getFont(this, R.font.noto_sans_regular)
                    "silkscreen" -> ResourcesCompat.getFont(this, R.font.silkscreen_regular)
                    else -> Typeface.DEFAULT
                }
            } catch (e: Exception) {
                Log.e(TAG, "Lỗi khi tải font: ${e.message}")
                Typeface.DEFAULT
            }
            binding.tvChapterContent.setTypeface(typeface, Typeface.NORMAL)
        }


        // === LOGIC XỬ LÝ NỀN ĐÃ ĐƯỢC TỐI ƯU LẠI ===
        binding.tvChapterContent.setTextColor(textColor)
        // Luôn đặt màu nền cho container chính
        binding.readerContainer.setBackgroundColor(backgroundColor)

        if (currentThemeMode == 4) {
            // --- CHẾ ĐỘ TRANG SÁCH ---
            // 1. Đảm bảo ScrollView trong suốt để nền của TextView hiện ra
            binding.scrollView.background = null
            // 2. Gọi hàm chuyên dụng để vẽ đường kẻ LÊN TextView
            setupLinedPaperBackground()
        } else {
            // --- CÁC CHẾ ĐỘ KHÁC ---
            // Dọn dẹp: Xóa mọi background (đường kẻ) khỏi TextView
            binding.tvChapterContent.background = null
            // Đặt nền của ScrollView về màu của container (hoặc để trong suốt đều được)
            // Cách an toàn là để nó đồng bộ với màu của readerContainer.
            binding.scrollView.setBackgroundColor(backgroundColor)
        }
    }
    private fun setupLinedPaperBackground() {
        binding.tvChapterContent.post {
            val textView = binding.tvChapterContent
            // Sử dụng textView.layout thay vì tạo biến riêng để tránh nhầm lẫn
            if (textView.layout == null) return@post

            val lineHeight = textView.lineHeight

            // === THAY ĐỔI CỐT LÕI NẰM Ở ĐÂY ===
            // Bỏ qua tất cả các tính toán phức tạp về baseline và descent.
            // Chỉ cần lấy vị trí đáy của dòng đầu tiên là đủ!
            val startOffsetY = textView.layout.getLineBottom(0).toFloat() +24F

            // (Tùy chọn) Để dòng kẻ không bị "dính" vào chữ ở dòng trên của các ký tự cao
            // như 'h', 'l', 'đ', bạn có thể trừ đi một vài pixel.
            // val startOffsetY = textView.layout.getLineBottom(0).toFloat() - 2f

            val lineColor = ContextCompat.getColor(this, R.color.reader_paper_line)
            val strokeWidth = 1.5f

            val linedPaperDrawable = LinedPaperDrawable(
                lineColor = lineColor,
                strokeWidth = strokeWidth,
                lineHeight = lineHeight
            ).apply {
                this.startOffsetY = startOffsetY
            }

            textView.background = linedPaperDrawable
        }
    }
    private fun loadPreferences() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentThemeMode = prefs.getInt(KEY_THEME_MODE, 0)
        currentFontSize = prefs.getFloat(KEY_FONT_SIZE, 18f)
        currentFontFamily = prefs.getString(KEY_FONT_FAMILY, "noto_sans") ?: "noto_sans"
        currentSpeechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f)
        currentPitch = prefs.getFloat(KEY_PITCH, 1.0f)
    }

    private fun savePreferences() {
        with(getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()) {
            storyId?.let { putInt("$KEY_LAST_READ_PREFIX$it", currentChapterIndex) }
            storyId?.let {
                putString(KEY_GLOBAL_LAST_READ_STORY_ID, it)
                putInt(KEY_GLOBAL_LAST_READ_CHAPTER_INDEX, currentChapterIndex)
            }
            putInt(KEY_THEME_MODE, currentThemeMode)
            putFloat(KEY_FONT_SIZE, currentFontSize)
            putString(KEY_FONT_FAMILY, currentFontFamily)
            putFloat(KEY_SPEECH_RATE, currentSpeechRate)
            putFloat(KEY_PITCH, currentPitch)
            apply()
        }
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        val ttsMenuItem = menu?.findItem(R.id.action_text_to_speech)
        ttsMenuItem?.isVisible = isTtsInitialized
        if (isSpeaking) {
            ttsMenuItem?.icon = ContextCompat.getDrawable(this, R.drawable.ic_speaker_off)
        } else {
            ttsMenuItem?.icon = ContextCompat.getDrawable(this, R.drawable.ic_speaker_on)
        }
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { finish(); true }
            R.id.action_display_settings -> { showDisplaySettingsSheet(); true }
            R.id.action_comments_and_rating -> { showCommentsAndRatingSheet(); true }
            R.id.action_text_to_speech -> {
                if (isSpeaking) {
                    pauseSpeaking()
                } else {
                    startSpeaking()
                }
                true
            }
            R.id.action_tts_settings -> {
                showTtsSettingsSheet()
                true
            }
            R.id.action_select_theme -> {
                showThemeSelectionDialog()
                true
            }
            R.id.action_export_content -> { exportChapterContent(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showThemeSelectionDialog() {
        val themes = arrayOf("Sepia (Mặc định)", "Sáng", "Tối", "Bảo vệ mắt", "Trang sách", "Tương phản cao")
        AlertDialog.Builder(this)
            .setTitle("Chọn giao diện đọc")
            .setSingleChoiceItems(themes, currentThemeMode) { dialog, which ->
                currentThemeMode = which
                applyDisplaySettings()
                dialog.dismiss()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun loadComments(chapterId: String) {
        db.collection("stories").document(storyId!!).collection("chapters").document(chapterId)
            .collection("comments").orderBy("timestamp", Query.Direction.DESCENDING).limit(50).get()
            .addOnSuccessListener { querySnapshot ->
                val allComments = querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(Comment::class.java)?.copy(id = doc.id)
                }
                val sortedComments = mutableListOf<Comment>()
                val rootComments = allComments.filter { it.parentCommentId == null }.sortedByDescending { it.timestamp }
                rootComments.forEach { root ->
                    sortedComments.add(root)
                    val replies = allComments.filter { it.parentCommentId == root.id }.sortedBy { it.timestamp }
                    sortedComments.addAll(replies)
                }
                if (::commentAdapter.isInitialized) {
                    commentAdapter.submitList(sortedComments)
                }
            }
    }

    private fun handleEditComment(comment: Comment, onFinished: () -> Unit) {
        val editText = EditText(this)
        editText.setText(comment.text)
        AlertDialog.Builder(this)
            .setTitle("Sửa bình luận")
            .setView(editText)
            .setPositiveButton("Lưu") { _, _ ->
                val newText = editText.text.toString().trim()
                if (newText.isNotEmpty() && newText != comment.text) {
                    val chapterId = chaptersMetadata.getOrNull(currentChapterIndex)?.id
                    if (storyId != null && chapterId != null) {
                        db.collection("stories").document(storyId!!).collection("chapters").document(chapterId)
                            .collection("comments").document(comment.id)
                            .update("text", newText)
                            .addOnSuccessListener { onFinished() }
                    }
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun handleDeleteComment(comment: Comment, onFinished: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle("Xóa bình luận")
            .setMessage("Bạn có chắc muốn xóa bình luận này không?")
            .setPositiveButton("Xóa") { _, _ ->
                val chapterId = chaptersMetadata.getOrNull(currentChapterIndex)?.id
                if (storyId != null && chapterId != null) {
                    db.collection("stories").document(storyId!!).collection("chapters").document(chapterId)
                        .collection("comments").document(comment.id)
                        .delete()
                        .addOnSuccessListener { onFinished() }
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun showCommentsAndRatingSheet() {
        val chapterId = chaptersMetadata.getOrNull(currentChapterIndex)?.id ?: return
        val dialog = BottomSheetDialog(this, R.style.CustomBottomSheetDialog)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        val sheetBinding = BottomSheetCommentsRatingBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)

        dialog.setOnShowListener {
            val bottomSheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet) as? FrameLayout
            if (bottomSheet != null) {
                val behavior = BottomSheetBehavior.from(bottomSheet)
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                val windowHeight = resources.displayMetrics.heightPixels
                bottomSheet.layoutParams.height = (windowHeight * 0.85).toInt()
                bottomSheet.requestLayout()
            }
        }

        sheetBinding.tabLayout.addTab(sheetBinding.tabLayout.newTab().setText("Bình luận"))
        sheetBinding.tabLayout.addTab(sheetBinding.tabLayout.newTab().setText("Đánh giá"))
        val currentUserId = UserIdManager.getUserId(this)
        var parentCommentToReply: Comment? = null
        setupRatingTab(sheetBinding)
        commentAdapter = CommentAdapter(
            context = this,
            currentUserId = currentUserId,
            onLikeClick = { comment -> handleLikeComment(comment) },
            onReplyClick = { comment ->
                parentCommentToReply = comment
                sheetBinding.dialogEtCommentInput.hint = "Trả lời ${comment.userName}..."
                sheetBinding.dialogEtCommentInput.requestFocus()
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(sheetBinding.dialogEtCommentInput, InputMethodManager.SHOW_IMPLICIT)
            },
            onEditClick = { comment -> handleEditComment(comment) { loadComments(chapterId) } },
            onDeleteClick = { comment -> handleDeleteComment(comment) { loadComments(chapterId) } }
        )
        sheetBinding.dialogRecyclerViewComments.layoutManager = LinearLayoutManager(this)
        sheetBinding.dialogRecyclerViewComments.adapter = commentAdapter

        fun sendComment() {
            val commentText = sheetBinding.dialogEtCommentInput.text.toString().trim()
            if (commentText.isNotEmpty()) {
                val newComment = Comment(
                    userId = UserIdManager.getUserId(this@ReaderChapterContentActivity),
                    userName = "Người đọc #${UserIdManager.getUserId(this@ReaderChapterContentActivity).takeLast(4)}",
                    text = commentText,
                    parentCommentId = parentCommentToReply?.id
                )
                db.collection("stories").document(storyId!!).collection("chapters").document(chapterId)
                    .collection("comments").add(newComment)
                    .addOnSuccessListener {
                        sheetBinding.dialogEtCommentInput.text.clear()
                        sheetBinding.dialogEtCommentInput.hint = "Viết bình luận..."
                        hideKeyboard(sheetBinding.root)
                        parentCommentToReply = null
                        loadComments(chapterId)
                    }
            }
        }
        sheetBinding.btnSendComment.setOnClickListener { sendComment() }
        sheetBinding.dialogEtCommentInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) { sendComment(); true } else false
        }
        sheetBinding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> { sheetBinding.commentsContainer.visibility = View.VISIBLE; sheetBinding.ratingContainer.visibility = View.GONE }
                    1 -> { sheetBinding.commentsContainer.visibility = View.GONE; sheetBinding.ratingContainer.visibility = View.VISIBLE }
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
        loadComments(chapterId)
        dialog.show()
    }

    private fun handleLikeComment(comment: Comment) {
        val chapterId = chaptersMetadata.getOrNull(currentChapterIndex)?.id ?: return
        val currentUserId = UserIdManager.getUserId(this)
        val commentRef = db.collection("stories").document(storyId!!).collection("chapters").document(chapterId).collection("comments").document(comment.id)

        val hasLiked = comment.likedBy.contains(currentUserId)
        val newLikedBy = comment.likedBy.toMutableList()
        val newLikeCount = if (hasLiked) { newLikedBy.remove(currentUserId); comment.likeCount - 1 } else { newLikedBy.add(currentUserId); comment.likeCount + 1 }

        if (::commentAdapter.isInitialized) commentAdapter.updateLikeStatus(comment.id, newLikeCount, newLikedBy)

        commentRef.update(mapOf("likedBy" to newLikedBy, "likeCount" to newLikeCount))
            .addOnFailureListener {
                if (::commentAdapter.isInitialized) commentAdapter.updateLikeStatus(comment.id, comment.likeCount, comment.likedBy)
            }
    }

    private fun setupRatingTab(sheetBinding: BottomSheetCommentsRatingBinding) {
        val chapterId = chaptersMetadata.getOrNull(currentChapterIndex)?.id ?: return
        val ratingBar = sheetBinding.dialogRatingBar
        val tvPrompt = sheetBinding.tvRatingPrompt

        fun enableRatingEditing() {
            ratingBar.setIsIndicator(false)
            tvPrompt.text = "Chọn lại số sao bạn muốn"
            tvPrompt.setOnClickListener(null)
        }
        val onRatingSuccess: (Double, Long, Map<String, Long>) -> Unit = { newAvg, newCount, newDistribution ->
            ratingBar.setIsIndicator(true)
            tvPrompt.text = "Cảm ơn! (Nhấn vào đây để sửa)"
            updateRatingUI(sheetBinding, newAvg, newCount, newDistribution)
            tvPrompt.setOnClickListener { enableRatingEditing() }
        }
        ratingBar.onRatingBarChangeListener = RatingBar.OnRatingBarChangeListener { bar, rating, fromUser ->
            if (fromUser) { bar.setIsIndicator(true); submitRating(rating, onRatingSuccess) }
        }
        db.collection("stories").document(storyId!!).collection("chapters").document(chapterId).get()
            .addOnSuccessListener { doc ->
                val avgRating = doc.getDouble("averageRating") ?: 0.0
                val ratingCount = doc.getLong("ratingCount") ?: 0L
                val distribution = doc.get("ratingDistribution") as? Map<String, Long> ?: emptyMap()
                updateRatingUI(sheetBinding, avgRating, ratingCount, distribution)
                if (hasUserRatedThisChapter(chapterId)) {
                    ratingBar.rating = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getFloat("${KEY_RATED_CHAPTER_PREFIX}${chapterId}_rating", 0f)
                    ratingBar.setIsIndicator(true)
                    tvPrompt.text = "Bạn đã đánh giá. (Nhấn để sửa)"
                    tvPrompt.setOnClickListener { enableRatingEditing() }
                } else {
                    ratingBar.setIsIndicator(false)
                    tvPrompt.text = "Để lại đánh giá của bạn"
                }
            }
    }

    private fun updateRatingUI(sheetBinding: BottomSheetCommentsRatingBinding, avg: Double, count: Long, distribution: Map<String, Long>) {
        sheetBinding.tvDialogAverageRating.text = String.format("%.1f", avg)
        sheetBinding.tvDialogRatingCount.text = "$count ratings"
        listOf(sheetBinding.progress1Star, sheetBinding.progress2Star, sheetBinding.progress3Star, sheetBinding.progress4Star, sheetBinding.progress5Star)
            .forEachIndexed { index, progressBar ->
                val starCount = distribution["${index + 1}_star"] ?: 0L
                progressBar.progress = if (count > 0) (starCount * 100 / count).toInt() else 0
            }
    }

    private fun loadAndDisplayChapterContent(chapterMeta: ChapterMetadata) {
        binding.toolbarChapterTitle.text = chapterMeta.title
        updateNavigationButtonsState()
        binding.tvChapterContent.text = "Đang tải nội dung..."
        val chapterId = chapterMeta.id
        if (storyId.isNullOrEmpty() || chapterId.isNullOrEmpty()) {
            binding.tvChapterContent.text = "Lỗi: Không tìm thấy ID truyện hoặc chương."
            return
        }
        db.collection("stories").document(storyId!!).collection("chapters").document(chapterId)
            .get().addOnSuccessListener { document ->
                val contentMarkdown = document?.getString("content") ?: "Nội dung trống."
                markwon.setMarkdown(binding.tvChapterContent, contentMarkdown)
                binding.scrollView.post {
                    binding.scrollView.fullScroll(View.FOCUS_UP)
                    lastScrollY = 0
                    showControls()
                }
            }.addOnFailureListener { exception ->
                binding.tvChapterContent.text = "Lỗi khi tải chương: ${exception.message}"
            }
    }

    private fun saveUserRatingState(chapterId: String, rating: Float) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
            putBoolean("$KEY_RATED_CHAPTER_PREFIX$chapterId", true)
            putFloat("${KEY_RATED_CHAPTER_PREFIX}${chapterId}_rating", rating)
            apply()
        }
    }

    private fun hasUserRatedThisChapter(chapterId: String): Boolean {
        return getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean("$KEY_RATED_CHAPTER_PREFIX$chapterId", false)
    }

    private fun submitRating(newRating: Float, onSuccessCallback: (Double, Long, Map<String, Long>) -> Unit) {
        val chapterId = chaptersMetadata.getOrNull(currentChapterIndex)?.id ?: return
        val chapterRef = db.collection("stories").document(storyId!!).collection("chapters").document(chapterId)
        val ratingRef = chapterRef.collection("ratings").document(UserIdManager.getUserId(this))
        db.runTransaction { transaction ->
            val chapterSnapshot = transaction.get(chapterRef)
            val ratingSnapshot = transaction.get(ratingRef)
            val oldDistribution = (chapterSnapshot.get("ratingDistribution") as? Map<String, Any>)?.mapValues { it.value as Long } ?: emptyMap()
            val newDistribution = oldDistribution.toMutableMap()
            if (ratingSnapshot.exists()) {
                val oldUserRating = ratingSnapshot.getDouble("ratingValue")?.toInt()
                if (oldUserRating != null) newDistribution["${oldUserRating}_star"] = (newDistribution["${oldUserRating}_star"] ?: 1L) - 1
            }
            val newKey = "${newRating.toInt()}_star"
            newDistribution[newKey] = (newDistribution[newKey] ?: 0L) + 1
            var totalWeightedSum = 0.0
            var totalCount = 0L
            newDistribution.forEach { (key, count) ->
                if (count > 0) {
                    totalWeightedSum += key.substring(0, 1).toInt() * count
                    totalCount += count
                }
            }
            val newAverageRating = if (totalCount > 0) totalWeightedSum / totalCount else 0.0
            transaction.set(ratingRef, mapOf("ratingValue" to newRating.toDouble()))
            transaction.update(chapterRef, mapOf("averageRating" to newAverageRating, "ratingCount" to totalCount, "ratingDistribution" to newDistribution))
            Triple(newAverageRating, totalCount, newDistribution)
        }.addOnSuccessListener { (newAvg, newCount, newDistribution) ->
            saveUserRatingState(chapterId, newRating)
            onSuccessCallback(newAvg, newCount, newDistribution)
            updateStoryAverageRating()
        }
    }

    private fun hideKeyboard(view: View) {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private fun exportChapterContent() {
        val fullContent = "Chương: ${binding.toolbarChapterTitle.text}\n\n${binding.tvChapterContent.text}"
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, fullContent)
            type = "text/plain"
        }
        startActivity(Intent.createChooser(sendIntent, "Lưu vào ứng dụng..."))
    }

    private fun switchToChapter(index: Int) {
        if (isSpeaking) pauseSpeaking()
        sentences = listOf()
        currentSentenceIndex = 0
        currentChapterIndex = index
        loadAndDisplayChapterContent(chaptersMetadata[currentChapterIndex])
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && appBarHeight == 0) {
            val bottomNav = binding.btnNext.parent as LinearLayout
            appBarHeight = binding.appBarLayout.height
            bottomNavHeight = bottomNav.height
        }
    }

    private fun setupScrollListener() {
        binding.scrollView.setOnScrollChangeListener(NestedScrollView.OnScrollChangeListener { _, _, scrollY, _, _ ->
            val scrollDiff = scrollY - lastScrollY
            if (kotlin.math.abs(scrollDiff) > 50) {
                if (scrollDiff > 0) hideControls() else showControls()
                lastScrollY = scrollY
            }
            if (scrollY == 0) showControls()
        })
    }

    private fun setupCustomSelectionMenu() {
        binding.tvChapterContent.customSelectionActionModeCallback = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean { return true }
            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean { return false }
            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean { return false }
            override fun onDestroyActionMode(mode: ActionMode?) {}
        }
    }

    private fun showControls() {
        if (!areControlsVisible) {
            areControlsVisible = true
            val bottomNav = binding.btnNext.parent as LinearLayout
            binding.appBarLayout.animate().translationY(0f).setDuration(300).start()
            bottomNav.animate().translationY(0f).setDuration(300).start()
        }
    }

    private fun hideControls() {
        if (areControlsVisible && appBarHeight > 0 && bottomNavHeight > 0) {
            areControlsVisible = false
            val bottomNav = binding.btnNext.parent as LinearLayout
            binding.appBarLayout.animate().translationY(-appBarHeight.toFloat()).setDuration(300).start()
            bottomNav.animate().translationY(bottomNavHeight.toFloat()).setDuration(300).start()
        }
    }

    override fun onPause() {
        super.onPause()
        if (isSpeaking) pauseSpeaking()
        savePreferences()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = ""
        binding.chapterSelectorContainer.setOnClickListener { showChapterSelectionDialog() }
    }

    private fun showChapterSelectionDialog() {
        AlertDialog.Builder(this)
            .setTitle("Chọn chương")
            .setSingleChoiceItems(chaptersMetadata.map { it.title }.toTypedArray(), currentChapterIndex) { dialog, which ->
                if (which != currentChapterIndex) switchToChapter(which)
                dialog.dismiss()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun setupNavigationButtons() {
        binding.btnPrevious.setOnClickListener { navigateToChapter(-1) }
        binding.btnNext.setOnClickListener { navigateToChapter(1) }
    }

    private fun navigateToChapter(direction: Int) {
        val nextIndex = currentChapterIndex + direction
        if (nextIndex in chaptersMetadata.indices) {
            switchToChapter(nextIndex)
        }
    }

    private fun updateNavigationButtonsState() {
        binding.btnPrevious.isEnabled = currentChapterIndex > 0
        binding.btnNext.isEnabled = currentChapterIndex < chaptersMetadata.size - 1
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.reader_menu, menu)
        return true
    }

    private fun updateStoryAverageRating() {
        storyId?.let { sId ->
            db.collection("stories").document(sId).collection("chapters").get().addOnSuccessListener { chaptersSnapshot ->
                if (chaptersSnapshot.isEmpty) return@addOnSuccessListener
                var totalWeightedRatingSum = 0.0
                var totalRatingCount = 0L
                for (doc in chaptersSnapshot.documents) {
                    val chapterRatingCount = doc.getLong("ratingCount") ?: 0L
                    if (chapterRatingCount > 0) {
                        totalWeightedRatingSum += (doc.getDouble("averageRating") ?: 0.0) * chapterRatingCount
                        totalRatingCount += chapterRatingCount
                    }
                }
                val newStoryAverage = if (totalRatingCount > 0) totalWeightedRatingSum / totalRatingCount else 0.0
                db.collection("stories").document(sId).update("averageRating", newStoryAverage, "totalRatingCount", totalRatingCount)
            }
        }
    }

    private fun pauseSpeaking() {
        if (::tts.isInitialized) tts.stop()
        isSpeaking = false
        clearAllHighlights()
        invalidateOptionsMenu()
    }

    private fun startSpeaking() {
        if (isSpeaking) return
        if (binding.tvChapterContent.hasSelection()) {
            startReadingFromCharacterIndex(binding.tvChapterContent.selectionStart)
            binding.tvChapterContent.clearFocus()
            return
        }
        if (sentences.isNotEmpty() && currentSentenceIndex > 0 && currentSentenceIndex < sentences.size) {
            resumeSpeakingFromCurrentIndex()
            return
        }
        val textToRead = binding.tvChapterContent.text.toString()
        if (textToRead.isBlank() || !isTtsInitialized || textToRead.contains("Đang tải")) return
        currentSentenceIndex = 0
        lifecycleScope.launch {
            sentences = withContext(Dispatchers.Default) { textToRead.split(Regex("(?<=[.?!])\\s+")) }
            if (sentences.isNotEmpty()) resumeSpeakingFromCurrentIndex()
        }
    }

    private fun startReadingFromCharacterIndex(charIndex: Int) {
        if (isSpeaking) pauseSpeaking()
        lifecycleScope.launch {
            if (sentences.isEmpty()) {
                sentences = withContext(Dispatchers.Default) {
                    binding.tvChapterContent.text.toString().split(Regex("(?<=[.?!])\\s+"))
                }
            }
            val sentenceIndex = findSentenceIndexFromCharacterIndex(charIndex)
            if (sentenceIndex != -1) {
                currentSentenceIndex = sentenceIndex
                resumeSpeakingFromCurrentIndex()
            }
        }
    }

    private fun findSentenceIndexFromCharacterIndex(charIndex: Int): Int {
        if (sentences.isEmpty()) return -1
        var cumulativeLength = 0
        for ((index, sentence) in sentences.withIndex()) {
            val sentenceEnd = cumulativeLength + sentence.length
            if (charIndex in cumulativeLength..sentenceEnd) return index
            cumulativeLength += sentence.length + 1
        }
        return -1
    }

    private fun resumeSpeakingFromCurrentIndex() {
        isSpeaking = true
        invalidateOptionsMenu()
        val ttsParams = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        for (i in currentSentenceIndex until sentences.size) {
            if (sentences[i].isNotBlank()) tts.speak(sentences[i], TextToSpeech.QUEUE_ADD, ttsParams, i.toString())
        }
    }

    private fun setupTtsListener() {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener(
        ) {
            override fun onStart(utteranceId: String?) {
                utteranceId?.toIntOrNull()?.let { currentSentenceIndex = it }
                runOnUiThread { highlightSentence(currentSentenceIndex, true) }
            }
            override fun onDone(utteranceId: String?) {
                val doneIndex = utteranceId?.toIntOrNull() ?: -1
                runOnUiThread { highlightSentence(doneIndex, false) }
                if (doneIndex + 1 >= sentences.size) {
                    runOnUiThread {
                        currentSentenceIndex = 0
                        pauseSpeaking()
                    }
                }
            }
            override fun onError(utteranceId: String?) {}
        })
    }

    private fun getAvailableVietnameseVoices(): List<Voice> {
        if (!isTtsInitialized) return emptyList()
        return tts.voices.filter { it.locale.language == "vi" }
    }

    private fun showVoiceSelectionDialog() {
        val availableVoices = getAvailableVietnameseVoices()
        if (availableVoices.isEmpty()) {
            Toast.makeText(this, "Không tìm thấy giọng đọc Tiếng Việt nào.", Toast.LENGTH_SHORT).show()
            return
        }
        val voiceDisplayNames = availableVoices.map { it.name }.toTypedArray()
        val checkedItem = availableVoices.indexOfFirst { it.name == tts.voice?.name }
        AlertDialog.Builder(this)
            .setTitle("Chọn giọng đọc")
            .setSingleChoiceItems(voiceDisplayNames, checkedItem) { dialog, which ->
                val selectedVoice = availableVoices[which]
                if (tts.setVoice(selectedVoice) == TextToSpeech.SUCCESS) {
                    saveVoicePreference(selectedVoice.name)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun saveVoicePreference(voiceName: String) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_VOICE_NAME, voiceName)
            .apply()
    }

    private fun showTtsSettingsSheet() {
        val dialog = BottomSheetDialog(this)
        val sheetBinding = BottomSheetTtsSettingsBinding.inflate(layoutInflater)
        dialog.setContentView(sheetBinding.root)
        sheetBinding.seekbarSpeechRate.progress = ((currentSpeechRate - 0.5f) / 1.5f * 150).toInt()
        sheetBinding.seekbarPitch.progress = ((currentPitch - 0.5f) / 1.5f * 150).toInt()
        val seekBarListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val value = 0.5f + (progress / 150f) * 1.5f
                    if (seekBar?.id == R.id.seekbar_speech_rate) {
                        currentSpeechRate = value
                        tts.setSpeechRate(currentSpeechRate)
                    } else {
                        currentPitch = value
                        tts.setPitch(currentPitch)
                    }
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        sheetBinding.seekbarSpeechRate.setOnSeekBarChangeListener(seekBarListener)
        sheetBinding.seekbarPitch.setOnSeekBarChangeListener(seekBarListener)
        sheetBinding.btnSelectVoice.setOnClickListener { showVoiceSelectionDialog() }
        dialog.show()
    }

    private fun highlightSentence(index: Int, shouldHighlight: Boolean) {
        if (index < 0 || index >= sentences.size) return
        val fullText = binding.tvChapterContent.text
        if (fullText !is Spannable) binding.tvChapterContent.text = SpannableString(fullText)
        val spannable = binding.tvChapterContent.text as SpannableString
        var startIndex = 0
        for (i in 0 until index) startIndex += sentences[i].length + 1
        val endIndex = (startIndex + sentences[index].length).coerceAtMost(spannable.length)
        if (startIndex >= endIndex) return
        if (shouldHighlight) {
            spannable.setSpan(BackgroundColorSpan(ContextCompat.getColor(this, R.color.highlight_color)), startIndex, endIndex, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            val layout = binding.tvChapterContent.layout
            if (layout != null) binding.scrollView.smoothScrollTo(0, layout.getLineTop(layout.getLineForOffset(startIndex)))
        } else {
            spannable.getSpans(startIndex, endIndex, BackgroundColorSpan::class.java).forEach { spannable.removeSpan(it) }
        }
    }

    private fun clearAllHighlights() {
        val fullText = binding.tvChapterContent.text
        if (fullText is Spannable) {
            fullText.getSpans(0, fullText.length, BackgroundColorSpan::class.java).forEach { fullText.removeSpan(it) }
        }
    }
}