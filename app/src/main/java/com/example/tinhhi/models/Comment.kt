package com.example.tinhhi.models

import com.google.firebase.Timestamp // <<< SỬA ĐỔI 1: Đổi import
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class Comment(
    @DocumentId
    val id: String = "",

    val userId: String = "",
    val userName: String = "Người đọc ẩn danh",
    val text: String = "",

    @ServerTimestamp
    val timestamp: Timestamp? = null, // <<< SỬA ĐỔI 2: Đổi từ Date? sang Timestamp?

    val parentCommentId: String? = null,
    val likeCount: Int = 0,
    val likedBy: List<String> = emptyList()
) {
    // Constructor rỗng này vẫn đúng và cần thiết cho Firestore
    constructor() : this("", "", "Người đọc ẩn danh", "", null)
}