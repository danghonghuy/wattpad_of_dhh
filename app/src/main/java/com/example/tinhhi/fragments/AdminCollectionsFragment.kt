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
import com.example.tinhhi.CollectionDetailActivity
import com.example.tinhhi.R
import com.example.tinhhi.adapters.AdminCollectionAdapter
import com.example.tinhhi.adapters.SelectableStory
import com.example.tinhhi.adapters.SelectableStoryAdapter
import com.example.tinhhi.databinding.BottomSheetAddCollectionBinding
import com.example.tinhhi.databinding.FragmentAdminCollectionsBinding
import com.example.tinhhi.models.Story
import com.example.tinhhi.models.StoryCollection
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

class AdminCollectionsFragment : Fragment() {

    private var _binding: FragmentAdminCollectionsBinding? = null
    private val binding get() = _binding!!
    private lateinit var collectionAdapter: AdminCollectionAdapter
    private val db = Firebase.firestore

    private val fullCollectionList = mutableListOf<StoryCollection>()

    private var selectedImageUri: Uri? = null
    private var tempDialogBinding: BottomSheetAddCollectionBinding? = null
    private var isImagePickerOpen = false

    private val selectImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { selectedImageUri = it }
        isImagePickerOpen = false
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminCollectionsBinding.inflate(inflater, container, false)
        setHasOptionsMenu(true)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        loadCollections()
        binding.fabAddNewCollection.setOnClickListener { showAddOrEditCollectionDialog(null) }
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        menu.clear()
        inflater.inflate(R.menu.admin_dashboard_menu, menu)
        val searchItem = menu.findItem(R.id.action_search)
        val searchView = searchItem.actionView as? SearchView

        searchView?.queryHint = "Tìm tên bộ truyện..."
        searchView?.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                filterCollections(newText)
                return true
            }
        })
        searchView?.setOnCloseListener {
            collectionAdapter.updateCollections(fullCollectionList)
            false
        }
        super.onCreateOptionsMenu(menu, inflater)
    }

    override fun onResume() {
        super.onResume()
        if (!isImagePickerOpen && selectedImageUri != null && tempDialogBinding != null) {
            tempDialogBinding?.imageViewCoverPreview?.setImageURI(selectedImageUri)
        }
        (activity as? AppCompatActivity)?.supportActionBar?.title = "Quản Lý Bộ Truyện"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        tempDialogBinding = null
    }

    private fun setupRecyclerView() {
        collectionAdapter = AdminCollectionAdapter(mutableListOf(),
            onCollectionClick = { collection ->
                val intent = Intent(requireContext(), CollectionDetailActivity::class.java).apply {
                    putExtra(CollectionDetailActivity.EXTRA_COLLECTION_ID, collection.id)
                    putExtra(CollectionDetailActivity.EXTRA_COLLECTION_TITLE, collection.title)
                }
                startActivity(intent)
            },
            onEditClick = { collection -> showAddOrEditCollectionDialog(collection) },
            onDeleteClick = { collection -> showDeleteConfirmationDialog(collection) }
        )
        binding.collectionsRecyclerView.adapter = collectionAdapter
        binding.collectionsRecyclerView.layoutManager = LinearLayoutManager(requireContext())
    }

    private fun loadCollections() {
        binding.progressBar.visibility = View.VISIBLE
        db.collection("storyCollections").orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (_binding == null) return@addSnapshotListener
                binding.progressBar.visibility = View.GONE
                if (error != null) {
                    Toast.makeText(requireContext(), "Lỗi tải: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                snapshots?.let {
                    val collections = it.documents.mapNotNull { doc -> doc.toObject(StoryCollection::class.java)?.copy(id = doc.id) }
                    fullCollectionList.clear()
                    fullCollectionList.addAll(collections)
                    collectionAdapter.updateCollections(collections)
                }
            }
    }

    private fun filterCollections(query: String?) {
        val filteredList = if (query.isNullOrBlank()) {
            fullCollectionList
        } else {
            val lowercaseQuery = query.trim().lowercase()
            fullCollectionList.filter { it.title.lowercase().contains(lowercaseQuery) }
        }
        collectionAdapter.updateCollections(filteredList)
    }

    private fun showAddOrEditCollectionDialog(collectionToEdit: StoryCollection?) {
        val isEditMode = collectionToEdit != null
        val dialog = BottomSheetDialog(requireContext()).apply {
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        val sheetBinding = BottomSheetAddCollectionBinding.inflate(layoutInflater)
        tempDialogBinding = sheetBinding
        dialog.setContentView(sheetBinding.root)

        val selectableAdapter = SelectableStoryAdapter(mutableListOf())
        sheetBinding.storiesToSelectRecyclerViewDialog.adapter = selectableAdapter
        sheetBinding.storiesToSelectRecyclerViewDialog.layoutManager = LinearLayoutManager(requireContext())

        sheetBinding.progressBarStories.visibility = View.VISIBLE
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val storyDocs = db.collection("stories").orderBy("title").get().await()
                val allStories = storyDocs.mapNotNull { it.toObject(Story::class.java)?.copy(id = it.id) }
                withContext(Dispatchers.Main) {
                    val existingIds = collectionToEdit?.storyIds?.toSet() ?: emptySet()
                    val selectableList = allStories.map { SelectableStory(it, existingIds.contains(it.id)) }
                    selectableAdapter.updateData(selectableList)
                    sheetBinding.progressBarStories.visibility = View.GONE
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    sheetBinding.progressBarStories.visibility = View.GONE
                    Toast.makeText(requireContext(), "Lỗi tải truyện: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        if (isEditMode) {
            sheetBinding.dialogTitle.text = "Sửa bộ truyện"
            sheetBinding.buttonSaveCollection.text = "Lưu thay đổi"
            sheetBinding.editTextCollectionTitle.setText(collectionToEdit?.title)
            Glide.with(this).load(collectionToEdit?.coverImageBase64).placeholder(R.drawable.ic_image_placeholder).into(sheetBinding.imageViewCoverPreview)
        } else {
            sheetBinding.dialogTitle.text = "Thêm Bộ Truyện Mới"
            sheetBinding.buttonSaveCollection.text = "Lưu Bộ Truyện"
        }
        selectedImageUri = null

        sheetBinding.imageViewCoverPreview.setOnClickListener {
            isImagePickerOpen = true
            selectImageLauncher.launch("image/*")
        }

        sheetBinding.buttonSaveCollection.setOnClickListener {
            val title = sheetBinding.editTextCollectionTitle.text.toString().trim()
            if (title.isEmpty()) {
                sheetBinding.textFieldLayoutTitle.error = "Tên không được trống"
                return@setOnClickListener
            }
            sheetBinding.textFieldLayoutTitle.error = null

            val imageUri = selectedImageUri
            if (!isEditMode && imageUri == null) {
                Toast.makeText(requireContext(), "Vui lòng chọn ảnh bìa", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedStoryIds = selectableAdapter.getSelectedStoryIds()
            sheetBinding.progressBarSave.visibility = View.VISIBLE
            sheetBinding.buttonSaveCollection.visibility = View.INVISIBLE

            lifecycleScope.launch {
                try {
                    val base64Image = if (imageUri != null) encodeImage(imageUri) else null
                    if (isEditMode) {
                        updateCollection(collectionToEdit!!, title, base64Image, selectedStoryIds, dialog, sheetBinding)
                    } else {
                        createNewCollection(title, base64Image!!, selectedStoryIds, dialog, sheetBinding)
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { showSaveError(sheetBinding, "Lỗi: ${e.message}") }
                }
            }
        }
        dialog.setOnDismissListener { tempDialogBinding = null }
        dialog.show()
    }

    private suspend fun createNewCollection(title: String, base64Image: String, selectedStoryIds: List<String>, dialog: BottomSheetDialog, sheetBinding: BottomSheetAddCollectionBinding) {
        val newCollectionData = hashMapOf(
            "title" to title,
            "coverImageBase64" to base64Image,
            "storyIds" to selectedStoryIds,
            "timestamp" to FieldValue.serverTimestamp()
        )
        try {
            val documentRef = db.collection("storyCollections").add(newCollectionData).await()
            val collectionId = documentRef.id
            db.collection("storyCollections").document(collectionId).update("id", collectionId).await()
            withContext(Dispatchers.Main) {
                Toast.makeText(requireContext(), "Tạo bộ truyện thành công!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { showSaveError(sheetBinding, "Lỗi tạo bộ truyện: ${e.message}") }
        }
    }

    private suspend fun updateCollection(collectionToEdit: StoryCollection, newTitle: String, newBase64Image: String?, newSelectedStoryIds: List<String>, dialog: BottomSheetDialog, sheetBinding: BottomSheetAddCollectionBinding) {
        val updates = hashMapOf<String, Any>(
            "title" to newTitle,
            "storyIds" to newSelectedStoryIds
        )
        if (newBase64Image != null) {
            updates["coverImageBase64"] = newBase64Image
        }
        try {
            db.collection("storyCollections").document(collectionToEdit.id).update(updates).await()
            withContext(Dispatchers.Main) {
                Toast.makeText(requireContext(), "Cập nhật thành công!", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { showSaveError(sheetBinding, "Lỗi cập nhật: ${e.message}") }
        }
    }

    private fun showDeleteConfirmationDialog(collection: StoryCollection) {
        if (collection.id.isEmpty()) {
            Toast.makeText(requireContext(), "Lỗi: ID bộ truyện không hợp lệ.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(requireContext()).setTitle("Xác nhận xóa").setMessage("Anh có chắc muốn xóa bộ truyện '${collection.title}' không? Thao tác này KHÔNG xóa các truyện bên trong nó.").setIcon(android.R.drawable.ic_dialog_alert).setPositiveButton("Xóa") { _, _ -> deleteCollection(collection) }.setNegativeButton("Hủy", null).show()
    }

    private fun deleteCollection(collection: StoryCollection) {
        binding.progressBar.visibility = View.VISIBLE
        db.collection("storyCollections").document(collection.id).delete()
            .addOnCompleteListener { if (_binding != null) { binding.progressBar.visibility = View.GONE } }
            .addOnFailureListener { e -> Toast.makeText(requireContext(), "Lỗi khi xóa: ${e.message}", Toast.LENGTH_LONG).show() }
    }

    private fun showSaveError(binding: BottomSheetAddCollectionBinding, message: String) {
        binding.progressBarSave.visibility = View.GONE
        binding.buttonSaveCollection.visibility = View.VISIBLE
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