package com.example.tinhhi.adapters

import android.util.Base64
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tinhhi.R
import com.example.tinhhi.databinding.ItemTrendingStoryBinding
import com.example.tinhhi.models.Story

// Adapter này chỉ dành cho RecyclerView nằm ngang của hàng "Thịnh hành"
class TrendingStoryAdapter(
    private val stories: List<Story>,
    private val onStoryClick: (Story) -> Unit
) : RecyclerView.Adapter<TrendingStoryAdapter.TrendingViewHolder>() {

    // ViewHolder để giữ các view của một ô truyện nhỏ
    class TrendingViewHolder(val binding: ItemTrendingStoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrendingViewHolder {
        val binding = ItemTrendingStoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TrendingViewHolder(binding)
    }

    override fun getItemCount(): Int = stories.size

    override fun onBindViewHolder(holder: TrendingViewHolder, position: Int) {
        val story = stories[position]
        val context = holder.itemView.context

        // Gán dữ liệu vào view
        holder.binding.tvTrendingTitle.text = story.title

        // --- PHẦN MỚI THÊM VÀO ---
        // Gán rating, định dạng để chỉ hiển thị 1 chữ số sau dấu phẩy
        holder.binding.tvTrendingRating.text = String.format("%.1f", story.averageRating)

        // Gán lượt xem, sử dụng hàm định dạng cho đẹp
        holder.binding.tvTrendingViewCount.text = formatViewCount(story.viewCount)
        // --- KẾT THÚC PHẦN MỚI ---

        // Tải ảnh bìa bằng Glide (giữ nguyên như cũ)
        if (story.coverImageBase64.isNotEmpty()) {
            try {
                val imageBytes = Base64.decode(story.coverImageBase64, Base64.DEFAULT)
                Glide.with(context)
                    .asBitmap()
                    .load(imageBytes)
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_broken_image)
                    .into(holder.binding.ivTrendingCover)
            } catch (e: Exception) {
                holder.binding.ivTrendingCover.setImageResource(R.drawable.ic_broken_image)
            }
        } else {
            holder.binding.ivTrendingCover.setImageResource(R.drawable.ic_image_placeholder)
        }

        // Bắt sự kiện click (giữ nguyên như cũ)
        holder.itemView.setOnClickListener {
            onStoryClick(story)
        }
    }

    // --- THÊM HÀM TIỆN ÍCH NÀY VÀO CUỐI FILE ADAPTER ---
// Hàm này giúp chuyển số 1234567 thành "1.2M", 54321 thành "54.3K"
    private fun formatViewCount(count: Long): String {
        return when {
            count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
            count >= 100_000 -> String.format("%dK", count / 1_000) // 123K
            count >= 1_000 -> String.format("%.1fK", count / 1_000.0) // 1.2K, 12.3K
            else -> count.toString()
        }
    }
}