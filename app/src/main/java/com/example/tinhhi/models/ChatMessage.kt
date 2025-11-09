package com.example.tinhhi.models // Đảm bảo package của bạn đúng

/**
 * Đại diện cho một tin nhắn đơn trong cuộc hội thoại chat với AI.
 * @param text Nội dung của tin nhắn.
 * @param isFromUser true nếu tin nhắn này là của người dùng, false nếu là của AI.
 */
data class ChatMessage(
    val text: String,
    val isFromUser: Boolean
)