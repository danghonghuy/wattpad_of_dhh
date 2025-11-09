package com.example.tinhhi.adapters

import android.content.Context
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tinhhi.R
// THAY ĐỔI Ở ĐÂY
import com.example.tinhhi.databinding.ItemStoryPreviewBinding
import com.example.tinhhi.models.Story
import java.text.SimpleDateFormat
import java.util.Locale

class StoryAdapter(
    private var stories: MutableList<Story>,
    private val onItemClick: (Story) -> Unit
) : RecyclerView.Adapter<StoryAdapter.ViewHolder>() {

    // THAY ĐỔI Ở ĐÂY
    class ViewHolder(val binding: ItemStoryPreviewBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // THAY ĐỔI Ở ĐÂY
        val binding = ItemStoryPreviewBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val story = stories[position]
        val context = holder.itemView.context

        // Bind dữ liệu text (title, timestamp)
        holder.binding.textViewStoryTitle.text = story.title
        story.timestamp?.let { date ->
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            holder.binding.textViewTimestamp.text = "Cập nhật: ${sdf.format(date)}"
        } ?: run {
            holder.binding.textViewTimestamp.text = ""
        }

        holder.binding.textViewChapterCount.text = "${story.chapterCount} chương"
        holder.binding.textViewStoryRating.text = String.format("%.1f", story.averageRating)

        // Kiểm tra xem chuỗi Base64 có tồn tại không
        if (story.coverImageBase64.isNotEmpty()) {
            try {
                // 1. Giải mã chuỗi Base64 thành một mảng các byte
                val imageBytes = Base64.decode(story.coverImageBase64, Base64.DEFAULT)

                // 2. Yêu cầu Glide tải ảnh từ mảng byte đó
                Glide.with(context)
                    .asBitmap() // Nói cho Glide biết chúng ta đang làm việc với dữ liệu ảnh thô
                    .load(imageBytes) // Tải từ dữ liệu byte
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_broken_image)
                    .into(holder.binding.imageViewCover)

            } catch (e: IllegalArgumentException) {
                // Trường hợp chuỗi Base64 bị lỗi hoặc không hợp lệ, hiển thị ảnh lỗi
                holder.binding.imageViewCover.setImageResource(R.drawable.ic_broken_image)
            }
        } else {
            // Nếu không có dữ liệu ảnh Base64, hiển thị ảnh placeholder
            holder.binding.imageViewCover.setImageResource(R.drawable.ic_image_placeholder)
        }

        // <<< KẾT THÚC PHẦN SỬA LỖI >>>


        // Logic hiển thị Badge báo chương mới (giữ nguyên)
        val prefs = context.getSharedPreferences("StoryReader", Context.MODE_PRIVATE)
        val viewedCount = prefs.getInt("viewed_count_${story.id}", 0)
        val newChapters = (story.chapterCount - viewedCount).toInt()

        if (newChapters > 0) {
            holder.binding.badgeNewChapters.visibility = View.VISIBLE
            holder.binding.badgeNewChapters.text = if (newChapters > 99) "99+" else newChapters.toString()
        } else {
            holder.binding.badgeNewChapters.visibility = View.GONE
        }

        // Logic xử lý sự kiện click (giữ nguyên)
        holder.binding.root.setOnClickListener {
            if (newChapters > 0) {
                with(prefs.edit()) {
                    putInt("viewed_count_${story.id}", story.chapterCount.toInt())
                    apply()
                }
                holder.binding.badgeNewChapters.visibility = View.GONE
            }
            onItemClick(story)
        }
    }

    override fun getItemCount(): Int = stories.size

    fun updateStories(newStories: List<Story>) {
        stories.clear()
        stories.addAll(newStories)
        notifyDataSetChanged()
    }
}