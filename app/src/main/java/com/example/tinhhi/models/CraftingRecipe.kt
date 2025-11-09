package com.example.tinhhi.models

import kotlinx.serialization.Serializable

/**
 * Đại diện cho một công thức chế tạo trong game.
 * @param id ID duy nhất của công thức.
 * @param materials Một Map chứa các vật phẩm cần thiết và số lượng. Key là ItemID, Value là số lượng.
 * @param resultItemId ID của vật phẩm thành phẩm.
 * @param resultQuantity Số lượng vật phẩm thành phẩm nhận được.
 * @param craftingTime Số giờ (hoặc lượt) cần để chế tạo.
 */
@Serializable
data class CraftingRecipe(
    val id: String,
    val materials: Map<String, Int>,
    val resultItemId: String,
    val resultQuantity: Int,
    val craftingTime: Int
)