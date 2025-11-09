package com.example.tinhhi.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.tinhhi.databinding.ItemAdminCommentBinding
import com.example.tinhhi.models.Comment
import java.text.SimpleDateFormat
import java.util.*

class AdminCommentAdapter(
    private var comments: MutableList<Comment>,
    private val onDeleteClick: (Comment) -> Unit // Lambda để xử lý sự kiện click xóa
) : RecyclerView.Adapter<AdminCommentAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemAdminCommentBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminCommentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val comment = comments[position]
        holder.binding.textViewCommentText.text = comment.text

        // Định dạng thời gian cho dễ đọc
        val sdf = SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.getDefault())
        holder.binding.textViewCommentTimestamp.text = sdf.format(comment.timestamp)

        // Thiết lập sự kiện click cho nút xóa
        holder.binding.buttonDeleteComment.setOnClickListener {
            onDeleteClick(comment)
        }
    }

    override fun getItemCount(): Int {
        return comments.size
    }

    fun updateComments(newComments: List<Comment>) {
        comments.clear()
        comments.addAll(newComments)
        notifyDataSetChanged()
    }
}