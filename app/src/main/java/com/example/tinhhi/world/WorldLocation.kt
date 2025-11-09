package com.example.tinhhi.world

import kotlinx.serialization.Serializable

@Serializable
data class WorldLocation(
    val id: String,                         // ID duy nhất, vd: "lang_tieu_dao", "rung_hac_am"
    val name: String,                       // Tên hiển thị, vd: "Làng Tiêu Dao", "Rừng Hắc Ám"
    val description: String,                // Mô tả về địa điểm
    val accessibleLocations: List<String>,  // Danh sách ID các địa điểm có thể đi tới từ đây
    val availableActions: List<String>,     // Các hành động có thể làm ở đây, vd: "HUNT", "GATHER"
    val residentNpcs: List<String> = emptyList(), // Danh sách ID các NPC có mặt tại đây
    val requiredRealmLevel: Int = 0         // Cấp độ cảnh giới tối thiểu để vào
)