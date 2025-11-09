// File: MainAdapter.kt (Phiên bản cuối cùng, hiển thị cả 2 hàng)

package com.example.tinhhi.adapters

import android.content.Context
import android.util.Base64
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tinhhi.R
import com.example.tinhhi.databinding.ItemCollectionRowBinding
import com.example.tinhhi.databinding.ItemHeaderBinding
import com.example.tinhhi.databinding.ItemStoryPreviewBinding
import com.example.tinhhi.models.DisplayableItem
import com.example.tinhhi.models.Story
import com.example.tinhhi.models.StoryCollection
import java.text.SimpleDateFormat
import java.util.Locale
import com.example.tinhhi.databinding.ItemTrendingRowBinding

class MainAdapter(
    private val onStoryClick: (Story) -> Unit,
    private val onCollectionClick: (StoryCollection) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var items = mutableListOf<DisplayableItem>()

    companion object {
        private const val TYPE_COLLECTION_ROW = 0
        private const val TYPE_HEADER = 1
        private const val TYPE_STORY = 2
        private const val TYPE_TRENDING_ROW = 3
    }

    class CollectionRowViewHolder(val binding: ItemCollectionRowBinding) : RecyclerView.ViewHolder(binding.root)
    class HeaderViewHolder(val binding: ItemHeaderBinding) : RecyclerView.ViewHolder(binding.root)
    class StoryViewHolder(val binding: ItemStoryPreviewBinding) : RecyclerView.ViewHolder(binding.root)
    class TrendingRowViewHolder(val binding: ItemTrendingRowBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is DisplayableItem.CollectionRow -> TYPE_COLLECTION_ROW
            is DisplayableItem.TrendingRow -> TYPE_TRENDING_ROW
            is DisplayableItem.AllStoriesHeader -> TYPE_HEADER
            is DisplayableItem.StoryItem -> TYPE_STORY
            else -> throw IllegalStateException("Unknown view type at position $position")
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_COLLECTION_ROW -> CollectionRowViewHolder(ItemCollectionRowBinding.inflate(inflater, parent, false))
            TYPE_TRENDING_ROW -> TrendingRowViewHolder(ItemTrendingRowBinding.inflate(inflater, parent, false))
            TYPE_HEADER -> HeaderViewHolder(ItemHeaderBinding.inflate(inflater, parent, false))
            TYPE_STORY -> StoryViewHolder(ItemStoryPreviewBinding.inflate(inflater, parent, false))
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val currentItem = items[position]) {
            is DisplayableItem.CollectionRow -> bindCollectionRow(holder as CollectionRowViewHolder, currentItem)
            is DisplayableItem.TrendingRow -> bindTrendingRow(holder as TrendingRowViewHolder, currentItem)
            is DisplayableItem.AllStoriesHeader -> { /* Không cần làm gì */ }
            is DisplayableItem.StoryItem -> bindStoryItem(holder as StoryViewHolder, currentItem.story)
            else -> {}
        }
    }

    // HÀM NÀY ĐÃ ĐƯỢC SỬA LẠI ĐÚNG
    private fun bindTrendingRow(holder: TrendingRowViewHolder, item: DisplayableItem.TrendingRow) {
        Log.d("FINAL_DEBUG", "!!! MainAdapter ĐANG BIND cho TrendingRow với ${item.stories.size} truyện.")
        val context = holder.itemView.context

        holder.binding.trendingRecyclerViewHorizontal.layoutManager =
            LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)

        // Giả định bạn có adapter tên là "TrendingStoryAdapter"
        val trendingAdapter = TrendingStoryAdapter(item.stories, onStoryClick)
        holder.binding.trendingRecyclerViewHorizontal.adapter = trendingAdapter
    }

    // HÀM NÀY ĐÃ ĐƯỢC SỬA LẠI ĐÚNG
    private fun bindCollectionRow(holder: CollectionRowViewHolder, item: DisplayableItem.CollectionRow) {
        val context = holder.itemView.context

        holder.binding.collectionsRecyclerViewHorizontal.layoutManager =
            LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)

        val cardAdapter = CollectionCardAdapter(item.collections, onCollectionClick)
        holder.binding.collectionsRecyclerViewHorizontal.adapter = cardAdapter
    }

    private fun bindStoryItem(holder: StoryViewHolder, story: Story) {
        // ... (phần code này của bạn đã đúng, giữ nguyên)
        val context = holder.itemView.context
        holder.binding.textViewStoryTitle.text = story.title
        story.timestamp?.let { date ->
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            holder.binding.textViewTimestamp.text = "Cập nhật: ${sdf.format(date)}"
        } ?: run { holder.binding.textViewTimestamp.text = "" }

        holder.binding.textViewChapterCount.text = "${story.chapterCount} chương"
        holder.binding.textViewStoryRating.text = String.format("%.1f", story.averageRating)
        holder.binding.textViewViewCount.text = "Lượt xem: ${formatViewCount(story.viewCount)}"
        if (story.coverImageBase64.isNotEmpty()) {
            try {
                val imageBytes = Base64.decode(story.coverImageBase64, Base64.DEFAULT)
                Glide.with(context).asBitmap().load(imageBytes)
                    .placeholder(R.drawable.ic_image_placeholder).error(R.drawable.ic_broken_image)
                    .into(holder.binding.imageViewCover)
            } catch (e: Exception) {
                holder.binding.imageViewCover.setImageResource(R.drawable.ic_broken_image)
            }
        } else {
            holder.binding.imageViewCover.setImageResource(R.drawable.ic_image_placeholder)
        }

        val prefs = context.getSharedPreferences("StoryReader", Context.MODE_PRIVATE)
        val viewedCount = prefs.getInt("viewed_count_${story.id}", 0)
        val newChapters = (story.chapterCount - viewedCount).toInt()

        if (newChapters > 0) {
            holder.binding.badgeNewChapters.visibility = View.VISIBLE
            holder.binding.badgeNewChapters.text = if (newChapters > 99) "99+" else newChapters.toString()
        } else {
            holder.binding.badgeNewChapters.visibility = View.GONE
        }

        holder.binding.root.setOnClickListener {
            if (newChapters > 0) {
                with(prefs.edit()) {
                    putInt("viewed_count_${story.id}", story.chapterCount.toInt())
                    apply()
                }
                holder.binding.badgeNewChapters.visibility = View.GONE
            }
            onStoryClick(story)
        }
    }
    private fun formatViewCount(count: Long): String {
        return when {
            count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
            count >= 100_000 -> String.format("%dK", count / 1_000) // 123K
            count >= 1_000 -> String.format("%.1fK", count / 1_000.0) // 1.2K, 12.3K
            else -> count.toString()
        }
    }
    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<DisplayableItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}