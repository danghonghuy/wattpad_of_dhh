package com.example.tinhhi.models

import com.example.tinhhi.core.ItemEffect
import com.example.tinhhi.core.ItemType
import com.example.tinhhi.core.Rarity

data class Item(
    val id: String,
    val name: String,
    val description: String,
    val type: ItemType,
    // --- Các tham số có giá trị mặc định ---
    val rarity: Rarity = Rarity.COMMON,
    val level: Int = 1,
    val statBonuses: Map<String, Int> = emptyMap(),
    val specialEffects: List<ItemEffect> = emptyList(),
    val value: Int = 1,
    val durability: Int = 100,
    val maxDurability: Int = 100
) {
    // Các hàm cũ (nếu có) giữ nguyên
}