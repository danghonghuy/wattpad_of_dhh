package com.example.tinhhi.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.tinhhi.R
import com.example.tinhhi.databinding.ItemCommentBinding
import com.example.tinhhi.models.Comment
import com.google.firebase.Timestamp
import java.util.concurrent.TimeUnit

class CommentAdapter(
    private val context: Context,
    private val currentUserId: String,
    private val onLikeClick: (comment: Comment) -> Unit,
    private val onReplyClick: (comment: Comment) -> Unit,
    private val onEditClick: (comment: Comment) -> Unit,
    private val onDeleteClick: (comment: Comment) -> Unit
) : ListAdapter<Comment, CommentAdapter.CommentViewHolder>(CommentDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommentViewHolder {
        val binding = ItemCommentBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CommentViewHolder(binding)
    }

    // Trong CommentAdapter.kt
// Trong CommentAdapter.kt
    override fun onBindViewHolder(holder: CommentViewHolder, position: Int) {
        val comment = getItem(position)
        holder.bind(comment, currentList) // << SỬA Ở ĐÂY: Truyền cả danh sách vào
    }

    inner class CommentViewHolder(private val binding: ItemCommentBinding) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.btnLike.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    onLikeClick(getItem(adapterPosition))
                }
            }
            binding.tvLikeCount.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    onLikeClick(getItem(adapterPosition))
                }
            }
            binding.btnReply.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    onReplyClick(getItem(adapterPosition))
                }
            }
            binding.btnMoreOptions.setOnClickListener { view ->
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    showPopupMenu(view, getItem(adapterPosition))
                }
            }
        }

        fun bind(comment: Comment, allComments: List<Comment>) {
            binding.apply {
                tvUserName.text = comment.userName
                tvCommentText.text = comment.text
                // ... các binding khác giữ nguyên
                tvTimestamp.text = formatTimestamp(comment.timestamp)
                tvLikeCount.text = if (comment.likeCount > 0) comment.likeCount.toString() else ""
                val hasLiked = comment.likedBy.contains(currentUserId)
                val likeIconRes = if (hasLiked) R.drawable.ic_like_filled else R.drawable.ic_like_outline
                val likeColorRes = if (hasLiked) R.color.md_theme_primary else R.color.md_theme_onSurfaceVariant
                btnLike.setImageResource(likeIconRes)
                btnLike.setColorFilter(ContextCompat.getColor(context, likeColorRes))
                tvLikeCount.setTextColor(ContextCompat.getColor(context, likeColorRes))
                btnMoreOptions.visibility = if (comment.userId == currentUserId) View.VISIBLE else View.GONE

                // <<< BẮT ĐẦU LOGIC MỚI >>>
                if (comment.parentCommentId != null) {
                    // Đây là một bình luận trả lời
                    val parentComment = allComments.find { it.id == comment.parentCommentId }
                    if (parentComment != null) {
                        // Nếu tìm thấy bình luận cha, hiển thị text
                        tvReplyingTo.visibility = View.VISIBLE
                        tvReplyingTo.text = "Trả lời ${parentComment.userName}"
                    } else {
                        // Nếu không tìm thấy (ví dụ: bị xóa), ẩn đi cho an toàn
                        tvReplyingTo.visibility = View.GONE
                    }

                    // Thụt lề
                    val layoutParams = commentRootLayout.layoutParams as ViewGroup.MarginLayoutParams
                    layoutParams.marginStart = (48 * context.resources.displayMetrics.density).toInt()
                    commentRootLayout.layoutParams = layoutParams

                } else {
                    // Đây là bình luận gốc
                    tvReplyingTo.visibility = View.GONE

                    // Không thụt lề
                    val layoutParams = commentRootLayout.layoutParams as ViewGroup.MarginLayoutParams
                    layoutParams.marginStart = 0
                    commentRootLayout.layoutParams = layoutParams
                }
            }
        }
    }

    private fun showPopupMenu(view: View, comment: Comment) {
        val popup = PopupMenu(context, view)
        popup.inflate(R.menu.comment_options_menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_edit_comment -> { onEditClick(comment); true }
                R.id.action_delete_comment -> { onDeleteClick(comment); true }
                else -> false
            }
        }
        popup.show()
    }
    // <<< THÊM HÀM NÀY VÀO TRONG CLASS CommentAdapter >>>
    fun updateLikeStatus(commentId: String, newLikeCount: Int, newLikedBy: List<String>) {
        val currentList = currentList.toMutableList()
        val index = currentList.indexOfFirst { it.id == commentId }
        if (index != -1) {
            val updatedComment = currentList[index].copy(
                likeCount = newLikeCount,
                likedBy = newLikedBy
            )
            currentList[index] = updatedComment
            submitList(currentList)
        }
    }
    // <<< SỬA ĐỔI QUAN TRỌNG NHẤT NẰM Ở ĐÂY >>>
    private fun formatTimestamp(timestamp: Timestamp?): String {
        // Nếu timestamp là null (chưa được server ghi nhận), hiển thị một giá trị mặc định
        if (timestamp == null) {
            return "vừa xong"
        }

        // Nếu không null, tiếp tục xử lý như cũ
        val seconds = TimeUnit.MILLISECONDS.toSeconds(System.currentTimeMillis() - timestamp.toDate().time)
        return when {
            seconds < 60 -> "vừa xong"
            seconds < 3600 -> "${seconds / 60} phút trước"
            seconds < 86400 -> "${seconds / 3600} giờ trước"
            seconds < 604800 -> "${seconds / 86400} ngày trước"
            else -> {
                val date = timestamp.toDate()
                android.text.format.DateFormat.getDateFormat(context).format(date)
            }
        }
    }
}

class CommentDiffCallback : DiffUtil.ItemCallback<Comment>() {
    override fun areItemsTheSame(oldItem: Comment, newItem: Comment): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: Comment, newItem: Comment): Boolean {
        return oldItem == newItem
    }
}