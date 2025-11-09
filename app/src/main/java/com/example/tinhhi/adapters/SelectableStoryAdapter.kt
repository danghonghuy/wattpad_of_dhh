package com.example.tinhhi.adapters

import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tinhhi.R
import com.example.tinhhi.databinding.ItemStorySelectableBinding
import com.example.tinhhi.models.Story
import java.lang.IllegalArgumentException

// Data class này không thay đổi
data class SelectableStory(val story: Story, var isSelected: Boolean)

class SelectableStoryAdapter(
    private var selectableStories: MutableList<SelectableStory>
) : RecyclerView.Adapter<SelectableStoryAdapter.ViewHolder>() {

    private val TAG = "SelectableStoryAdapter_DEBUG"

    class ViewHolder(val binding: ItemStorySelectableBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStorySelectableBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val selectableStory = selectableStories[position]
        holder.binding.textViewStoryTitle.text = selectableStory.story.title

        // ---- PHẦN SỬA LỖI QUAN TRỌNG NHẤT ----
        if (selectableStory.story.coverImageBase64.isNotEmpty()) {
            try {
                // Giải mã chuỗi Base64 thành mảng byte
                val imageBytes = Base64.decode(selectableStory.story.coverImageBase64, Base64.DEFAULT)

                // Đưa mảng byte cho Glide để hiển thị
                Glide.with(holder.itemView.context)
                    .asBitmap()
                    .load(imageBytes) // Load mảng byte
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_broken_image)
                    .into(holder.binding.imageViewCover)

            } catch (e: IllegalArgumentException) {
                Log.e(TAG, "Lỗi giải mã Base64 cho truyện: '${selectableStory.story.title}'", e)
                holder.binding.imageViewCover.setImageResource(R.drawable.ic_broken_image)
            }
        } else {
            // Nếu không có ảnh, hiển thị placeholder
            holder.binding.imageViewCover.setImageResource(R.drawable.ic_image_placeholder)
        }
        // ---- KẾT THÚC SỬA LỖI ----

        // Cập nhật trạng thái của checkbox mà không kích hoạt listener
        holder.binding.checkboxSelect.setOnCheckedChangeListener(null)
        holder.binding.checkboxSelect.isChecked = selectableStory.isSelected

        // Xử lý sự kiện click trên toàn bộ item
        holder.itemView.setOnClickListener {
            holder.binding.checkboxSelect.toggle()
        }

        // Sau khi gán xong, đặt lại listener
        holder.binding.checkboxSelect.setOnCheckedChangeListener { _, isChecked ->
            selectableStory.isSelected = isChecked
        }
    }

    override fun getItemCount(): Int = selectableStories.size

    fun getSelectedStoryIds(): List<String> {
        return selectableStories.filter { it.isSelected }.map { it.story.id }
    }

    fun updateData(newSelectableStories: List<SelectableStory>) {
        this.selectableStories.clear()
        this.selectableStories.addAll(newSelectableStories)
        notifyDataSetChanged()
    }
}