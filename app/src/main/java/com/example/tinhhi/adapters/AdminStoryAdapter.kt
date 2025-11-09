package com.example.tinhhi.adapters

import android.content.Context
import android.util.Base64 // Import thư viện Base64
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tinhhi.R
import com.example.tinhhi.databinding.ItemAdminStoryBinding
import com.example.tinhhi.models.Story
import java.text.SimpleDateFormat
import java.util.Locale

class AdminStoryAdapter(
    private var stories: MutableList<Story>,
    private val onStoryClick: (Story) -> Unit,
    private val onEditClick: (Story) -> Unit,
    private val onDeleteClick: (Story) -> Unit
) : RecyclerView.Adapter<AdminStoryAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemAdminStoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminStoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val story = stories[position]
        val context = holder.itemView.context

        holder.binding.textViewStoryTitle.text = story.title
        holder.binding.textViewChapterCount.text = "${story.chapterCount} chương"

        story.timestamp?.let {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            holder.binding.textViewLastUpdated.text = "Cập nhật: ${sdf.format(it)}"
        }

        // --- PHẦN SỬA LỖI HIỂN THỊ ẢNH ---
        if (story.coverImageBase64.isNotEmpty()) {
            try {
                // 1. Giải mã chuỗi Base64 thành mảng byte
                val imageBytes = Base64.decode(story.coverImageBase64, Base64.DEFAULT)

                // 2. Đưa mảng byte cho Glide
                Glide.with(context)
                    .asBitmap()
                    .load(imageBytes)
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_broken_image)
                    .into(holder.binding.imageViewCover)
            } catch (e: IllegalArgumentException) {
                holder.binding.imageViewCover.setImageResource(R.drawable.ic_broken_image)
            }
        } else {
            holder.binding.imageViewCover.setImageResource(R.drawable.ic_image_placeholder)
        }
        // --- KẾT THÚC SỬA LỖI ---

        holder.itemView.setOnClickListener {
            onStoryClick(story)
        }

        holder.binding.buttonMoreOptions.setOnClickListener { view ->
            showPopupMenu(context, view, story)
        }
    }

    private fun showPopupMenu(context: Context, view: android.view.View, story: Story) {
        val popupMenu = PopupMenu(context, view)
        popupMenu.menuInflater.inflate(R.menu.admin_story_item_menu, popupMenu.menu)
        popupMenu.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_edit_story -> {
                    onEditClick(story)
                    true
                }
                R.id.action_delete_story -> {
                    onDeleteClick(story)
                    true
                }
                else -> false
            }
        }
        popupMenu.show()
    }

    override fun getItemCount(): Int = stories.size

    fun updateStories(newStories: List<Story>) {
        stories.clear()
        stories.addAll(newStories)
        notifyDataSetChanged()
    }
}