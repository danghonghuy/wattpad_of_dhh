package com.example.tinhhi.adapters

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.recyclerview.widget.RecyclerView
import com.example.tinhhi.R
import com.example.tinhhi.StoryDetailActivity
import com.example.tinhhi.models.Chapter
import com.google.android.material.R as MaterialR

class ChapterAdapter(
    private var chapters: MutableList<Chapter>,
    private val onItemClick: (Chapter, Int) -> Unit
) : RecyclerView.Adapter<ChapterAdapter.ChapterViewHolder>() {

    private var lastReadIndex = -1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChapterViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_chapter, parent, false)
        return ChapterViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChapterViewHolder, position: Int) {
        val chapter = chapters[position]
        holder.bind(chapter, position == lastReadIndex)
    }

    override fun getItemCount(): Int = chapters.size

    fun getChapters(): List<Chapter> {
        return chapters
    }

    fun updateChapters(newChapters: List<Chapter>) {
        chapters.clear()
        chapters.addAll(newChapters)
        notifyDataSetChanged()
    }

    fun setLastReadIndex(index: Int) {
        val oldIndex = lastReadIndex
        lastReadIndex = index
        if (oldIndex >= 0 && oldIndex < itemCount) {
            notifyItemChanged(oldIndex)
        }
        if (lastReadIndex >= 0 && lastReadIndex < itemCount) {
            notifyItemChanged(lastReadIndex)
        }
    }

    inner class ChapterViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.tv_chapter_title)
        private val ratingTextView: TextView = itemView.findViewById(R.id.tv_chapter_rating)

        // --- SỬA LỖI 1: Lưu lại màu chữ mặc định của TextView ---
        private val defaultTextColor: ColorStateList = titleTextView.textColors

        init {
            itemView.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    onItemClick(chapters[adapterPosition], adapterPosition)
                }
            }

            itemView.setOnLongClickListener {
                val context = itemView.context
                if (adapterPosition != RecyclerView.NO_POSITION && context is StoryDetailActivity) {
                    val chapter = chapters[adapterPosition]
                    context.showChapterOptionsDialog(chapter)
                    return@setOnLongClickListener true
                }
                false
            }
        }

        fun bind(chapter: Chapter, isLastRead: Boolean) {
            titleTextView.text = chapter.title

            if (chapter.averageRating > 0) {
                ratingTextView.visibility = View.VISIBLE
                ratingTextView.text = String.format("⭐ %.1f", chapter.averageRating)
            } else {
                ratingTextView.visibility = View.GONE
            }

            // --- SỬA LỖI 2: Áp dụng màu một cách chính xác ---
            if (isLastRead) {
                // Khi là chương đang đọc dở -> Highlight bằng màu chính của app
                titleTextView.setTextColor(itemView.context.themeColor(MaterialR.attr.colorPrimary))
                titleTextView.setTypeface(null, Typeface.BOLD)
            } else {
                // Khi là chương bình thường -> Trả về đúng màu mặc định đã lưu
                titleTextView.setTextColor(defaultTextColor)
                titleTextView.setTypeface(null, Typeface.NORMAL)
            }
        }
    }

    @ColorInt
    fun Context.themeColor(@AttrRes themeAttrId: Int): Int {
        val typedValue = TypedValue()
        theme.resolveAttribute(themeAttrId, typedValue, true)
        return typedValue.data
    }
}