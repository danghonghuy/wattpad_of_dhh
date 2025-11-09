package com.example.tinhhi.adapters // Đảm bảo package của bạn đúng

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.tinhhi.R
import com.example.tinhhi.models.ChatMessage

class AiChatAdapter : RecyclerView.Adapter<AiChatAdapter.MessageViewHolder>() {

    private val messages = mutableListOf<ChatMessage>()

    // Định nghĩa các loại view
    companion object {
        private const val VIEW_TYPE_USER = 1
        private const val VIEW_TYPE_AI = 2
    }

    // Lớp ViewHolder chung, chỉ cần giữ một TextView
    class MessageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val messageText: TextView = view.findViewById(R.id.tv_chat_message)
    }

    fun addMessage(message: ChatMessage) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }

    // === HÀM QUAN TRỌNG NHẤT ===
    override fun getItemViewType(position: Int): Int {
        val message = messages[position]
        return if (message.isFromUser) {
            VIEW_TYPE_USER
        } else {
            VIEW_TYPE_AI
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        val view = if (viewType == VIEW_TYPE_USER) {
            layoutInflater.inflate(R.layout.item_chat_message_user, parent, false)
        } else { // VIEW_TYPE_AI
            layoutInflater.inflate(R.layout.item_chat_message_ai, parent, false)
        }
        return MessageViewHolder(view)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val message = messages[position]
        holder.messageText.text = message.text
    }

    override fun getItemCount() = messages.size
}