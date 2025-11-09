package com.example.tinhhi.fragments

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.view.*
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.tinhhi.R
import com.example.tinhhi.StoryDetailActivity
import com.example.tinhhi.adapters.AdminStoryAdapter
import com.example.tinhhi.databinding.BottomSheetAddStoryBinding
import com.example.tinhhi.databinding.FragmentAdminStoriesBinding
import com.example.tinhhi.models.Story
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

class AdminStoriesFragment : Fragment() {

    private var _binding: FragmentAdminStoriesBinding? = null
    private val binding get() = _binding!!
    private lateinit var storyAdapter: AdminStoryAdapter
    private val db = Firebase.firestore
    private val fullStoryList = mutableListOf<Story>()
    private var selectedImageUri: Uri? = null
    private var tempDialogBinding: BottomSheetAddStoryBinding? = null
    private var isImagePickerOpen = false

    private val selectImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { selectedImageUri = it }
        isImagePickerOpen = false
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminStoriesBinding.inflate(inflater, container, false)
        setHasOptionsMenu(true)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        loadStories()
        binding.fabAddNewStory.setOnClickListener { showAddOrEditStoryDialog(null) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        tempDialogBinding = null
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        // XÓA SẠCH MENU CŨ CỦA ACTIVITY TRƯỚC KHI TẠO MENU MỚI
        menu.clear()
        inflater.inflate(R.menu.admin_dashboard_menu, menu)

        val searchItem = menu.findItem(R.id.action_search)
        val searchView = searchItem.actionView as? SearchView

        searchView?.queryHint = "Tìm tên truyện..."
        searchView?.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                filterStories(newText)
                return true
            }
        })
        searchView?.setOnCloseListener {
            storyAdapter.updateStories(fullStoryList)
            false
        }
        super.onCreateOptionsMenu(menu, inflater)
    }

    override fun onResume() {
        super.onResume()
        if (!isImagePickerOpen && selectedImageUri != null && tempDialogBinding != null) {
            tempDialogBinding?.imageViewCoverPreview?.setImageURI(selectedImageUri)
        }
        (activity as? AppCompatActivity)?.supportActionBar?.title = "Quản Lý Truyện Lẻ"
    }

    private fun setupRecyclerView() {
        storyAdapter = AdminStoryAdapter(mutableListOf(),
            onStoryClick = { story ->
                val intent = Intent(requireContext(), StoryDetailActivity::class.java).apply {
                    putExtra("STORY_ID", story.id)
                    putExtra("STORY_TITLE", story.title)
                }
                startActivity(intent)
            },
            onEditClick = { story -> showAddOrEditStoryDialog(story) },
            onDeleteClick = { story -> showDeleteConfirmationDialog(story) }
        )
        binding.storiesRecyclerView.adapter = storyAdapter
        binding.storiesRecyclerView.layoutManager = LinearLayoutManager(requireContext())
    }

    private fun loadStories() {
        binding.progressBar.visibility = View.VISIBLE
        db.collection("stories").orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (_binding == null) return@addSnapshotListener
                binding.progressBar.visibility = View.GONE
                if (error != null) {
                    Toast.makeText(requireContext(), "Lỗi tải truyện: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                snapshots?.let {
                    val stories = it.documents.mapNotNull { doc -> doc.toObject(Story::class.java)?.copy(id = doc.id) }
                    fullStoryList.clear()
                    fullStoryList.addAll(stories)
                    storyAdapter.updateStories(stories)
                }
            }
    }

    private fun filterStories(query: String?) {
        val filteredList = if (query.isNullOrBlank()) {
            fullStoryList
        } else {
            val lowercaseQuery = query.trim().lowercase()
            fullStoryList.filter { it.title.lowercase().contains(lowercaseQuery) }
        }
        storyAdapter.updateStories(filteredList)
    }

    private fun showAddOrEditStoryDialog(storyToEdit: Story?) {
        val isEditMode = storyToEdit != null
        val dialog = BottomSheetDialog(requireContext()).apply {
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        val sheetBinding = BottomSheetAddStoryBinding.inflate(layoutInflater)
        tempDialogBinding = sheetBinding
        dialog.setContentView(sheetBinding.root)

        if (isEditMode) {
            sheetBinding.dialogTitle.text = "Sửa thông tin truyện"
            sheetBinding.buttonSaveStory.text = "Lưu thay đổi"
            sheetBinding.editTextStoryTitle.setText(storyToEdit?.title)
            Glide.with(this).load(storyToEdit?.coverImageBase64).placeholder(R.drawable.ic_image_placeholder).error(R.drawable.ic_broken_image).into(sheetBinding.imageViewCoverPreview)
        } else {
            sheetBinding.dialogTitle.text = "Thêm Truyện Mới"
            sheetBinding.buttonSaveStory.text = "Lưu Truyện"
            sheetBinding.imageViewCoverPreview.setImageResource(R.drawable.ic_image_placeholder)
        }
        selectedImageUri = null

        sheetBinding.imageViewCoverPreview.setOnClickListener {
            isImagePickerOpen = true
            selectImageLauncher.launch("image/*")
        }

        sheetBinding.buttonSaveStory.setOnClickListener {
            val title = sheetBinding.editTextStoryTitle.text.toString().trim()
            if (title.isEmpty()) {
                sheetBinding.textFieldLayoutTitle.error = "Tên không được để trống"
                return@setOnClickListener
            }
            sheetBinding.textFieldLayoutTitle.error = null

            val imageUri = selectedImageUri
            if (!isEditMode && imageUri == null) {
                Toast.makeText(requireContext(), "Vui lòng chọn ảnh bìa", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            sheetBinding.progressBarSave.visibility = View.VISIBLE
            sheetBinding.buttonSaveStory.visibility = View.INVISIBLE

            lifecycleScope.launch {
                try {
                    val base64Image = if (imageUri != null) encodeImage(imageUri) else null
                    if (isEditMode) {
                        updateStory(storyToEdit!!, title, base64Image, dialog, sheetBinding)
                    } else {
                        createNewStory(title, base64Image!!, dialog, sheetBinding)
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { showSaveError(sheetBinding, "Lỗi: ${e.message}") }
                }
            }
        }
        dialog.setOnDismissListener { tempDialogBinding = null }
        dialog.show()
    }

    private suspend fun createNewStory(title: String, base64Image: String, dialog: BottomSheetDialog, sheetBinding: BottomSheetAddStoryBinding) {
        val newStoryData = hashMapOf(
            "title" to title,
            "coverImageBase64" to base64Image,
            "timestamp" to FieldValue.serverTimestamp(),
            "chapterCount" to 0L,
            "averageRating" to 0.0
        )
        try {
            val documentRef = db.collection("stories").add(newStoryData).await()
            val storyId = documentRef.id
            db.collection("stories").document(storyId).update("id", storyId).await()
            withContext(Dispatchers.Main) {
                Toast.makeText(requireContext(), "Thêm truyện thành công!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { showSaveError(sheetBinding, "Lỗi tạo truyện: ${e.message}") }
        }
    }

    private suspend fun updateStory(storyToEdit: Story, newTitle: String, newBase64Image: String?, dialog: BottomSheetDialog, sheetBinding: BottomSheetAddStoryBinding) {
        val updates = hashMapOf<String, Any>("title" to newTitle)
        if (newBase64Image != null) {
            updates["coverImageBase64"] = newBase64Image
        }
        try {
            db.collection("stories").document(storyToEdit.id).update(updates).await()
            withContext(Dispatchers.Main) {
                Toast.makeText(requireContext(), "Cập nhật thành công!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { showSaveError(sheetBinding, "Lỗi cập nhật: ${e.message}") }
        }
    }

    private fun showDeleteConfirmationDialog(story: Story) {
        if (story.id.isEmpty()) {
            Toast.makeText(requireContext(), "Lỗi: ID truyện không hợp lệ.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(requireContext()).setTitle("Xác nhận xóa").setMessage("Anh có chắc muốn xóa vĩnh viễn truyện '${story.title}' không?").setIcon(android.R.drawable.ic_dialog_alert).setPositiveButton("Xóa") { _, _ -> deleteStory(story) }.setNegativeButton("Hủy", null).show()
    }

    private fun deleteStory(story: Story) {
        binding.progressBar.visibility = View.VISIBLE
        db.collection("stories").document(story.id).delete()
            .addOnCompleteListener { if (_binding != null) { binding.progressBar.visibility = View.GONE } }
            .addOnFailureListener { e -> Toast.makeText(requireContext(), "Lỗi khi xóa truyện: ${e.message}", Toast.LENGTH_LONG).show() }
    }

    private fun showSaveError(sheetBinding: BottomSheetAddStoryBinding, message: String) {
        sheetBinding.progressBarSave.visibility = View.GONE
        sheetBinding.buttonSaveStory.visibility = View.VISIBLE
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }

    private suspend fun encodeImage(imageUri: Uri): String {
        return withContext(Dispatchers.IO) {
            val contentResolver = requireActivity().contentResolver
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, imageUri))
            else @Suppress("DEPRECATION") MediaStore.Images.Media.getBitmap(contentResolver, imageUri)
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
            Base64.encodeToString(outputStream.toByteArray(), Base64.DEFAULT)
        }
    }
}