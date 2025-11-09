package com.example.tinhhi.models
import kotlinx.serialization.Serializable
@Serializable
enum class ActionType {
    EXPLORE,
    HUNT,
    GATHER, EQUIP_ITEM,
    MEDITATE,
    TRADE,
    SOCIALIZE,
    CRAFT,
    STUDY,
    REST,
    INVESTIGATE,
    CHALLENGE,
    INVENTORY,
    ATTACK,
    USE_ITEM,     // Sử dụng một vật phẩm từ túi đồ

    // Các loại hành động đặc biệt
    RETRY_LAST,
    UNKNOWN
}