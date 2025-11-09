package com.example.tinhhi.models

import kotlinx.serialization.Serializable

/**
 * Đại diện cho một hành động mà người chơi thực hiện.
 * Nó chứa đủ thông tin để GameEngine có thể xử lý.
 */
@Serializable // Thêm vào để có thể serialize nếu cần
data class PlayerAction(
    val type: ActionType,
    val description: String,      // Mô tả gốc của hành động, vd: "Tấn công con sói hoang"
    val target: String? = null,   // Mục tiêu của hành động, vd: "wolf_01"
    val intensity: String = "normal", // Cường độ (cho các hành động như thiền định)
    val extraParam: String? = null    // Tham số phụ nếu cần, vd: id của vật phẩm sử dụng
)

