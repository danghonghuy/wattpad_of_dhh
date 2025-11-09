package com.example.tinhhi.adapters

import android.content.Context
import android.util.Log // THÊM IMPORT NÀY
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tinhhi.R
import com.example.tinhhi.databinding.ItemAdminCollectionBinding
import com.example.tinhhi.models.StoryCollection
import android.util.Base64

class AdminCollectionAdapter(
    private var collections: MutableList<StoryCollection>,
    private val onCollectionClick: (StoryCollection) -> Unit,
    private val onEditClick: (StoryCollection) -> Unit,
    private val onDeleteClick: (StoryCollection) -> Unit
) : RecyclerView.Adapter<AdminCollectionAdapter.ViewHolder>() {

    private val TAG = "AdminCollectionAdapter_DEBUG"

    class ViewHolder(val binding: ItemAdminCollectionBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminCollectionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val collection = collections[position]
        holder.binding.textViewCollectionTitle.text = collection.title
        holder.binding.textViewStoryCount.text = "${collection.storyIds.size} truyện"

        Log.d(TAG, "Binding collection '${collection.title}'. coverImageBase64 length: ${collection.coverImageBase64.length}")

        if(collection.coverImageBase64.isNotEmpty()) {
            // ---- PHẦN SỬA LỖI QUAN TRỌNG ----
            try {
                val imageBytes = Base64.decode(collection.coverImageBase64, Base64.DEFAULT)
                Glide.with(holder.itemView.context)
                    .asBitmap()
                    .load(imageBytes) // Load mảng byte thay vì chuỗi
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_broken_image)
                    .into(holder.binding.imageViewCover)
            } catch (e: IllegalArgumentException) {
                // Nếu chuỗi base64 bị lỗi, hiển thị ảnh lỗi
                Log.e(TAG, "Error decoding Base64 string for '${collection.title}'", e)
                holder.binding.imageViewCover.setImageResource(R.drawable.ic_broken_image)
            }
            // ---- KẾT THÚC SỬA LỖI ----
        } else {
            holder.binding.imageViewCover.setImageResource(R.drawable.ic_image_placeholder)
        }

        holder.itemView.setOnClickListener {
            onCollectionClick(collection)
        }

        holder.binding.buttonMoreOptions.setOnClickListener { view ->
            showPopupMenu(holder.itemView.context, view, collection)
        }
    }

    private fun showPopupMenu(context: Context, view: View, collection: StoryCollection) {
        val popupMenu = PopupMenu(context, view)
        popupMenu.menuInflater.inflate(R.menu.admin_collection_item_menu, popupMenu.menu)
        popupMenu.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_edit_collection -> {
                    onEditClick(collection)
                    true
                }
                R.id.action_delete_collection -> {
                    onDeleteClick(collection)
                    true
                }
                else -> false
            }
        }
        popupMenu.show()
    }

    override fun getItemCount(): Int = collections.size

    fun updateCollections(newCollections: List<StoryCollection>) {
        this.collections.clear()
        this.collections.addAll(newCollections)
        notifyDataSetChanged()
    }

    fun addCollection(collection: StoryCollection) {
        collections.add(0, collection)
        notifyItemInserted(0)
    }

    fun updateCollection(updatedCollection: StoryCollection) {
        val index = collections.indexOfFirst { it.id == updatedCollection.id }
        if (index != -1) {
            collections[index] = updatedCollection
            notifyItemChanged(index)
        }
    }

    fun removeCollection(collectionId: String) {
        val index = collections.indexOfFirst { it.id == collectionId }
        if (index != -1) {
            collections.removeAt(index)
            notifyItemRemoved(index)
        }
    }
}