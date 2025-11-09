package com.example.tinhhi.core

import kotlinx.serialization.Serializable

@Serializable
data class BaseStats(
    var strength: Int = 10,
    var agility: Int = 10,
    var constitution: Int = 10,
    var intelligence: Int = 10,
    var perception: Int = 10,
    var luck: Int = 10,
    var spirituality: Int = 10,
    var willpower: Int = 10
) {
    // Các hàm tính toán giữ nguyên...
    fun getTotal() = strength + agility + constitution + intelligence + perception + luck + spirituality + willpower

    fun applyRealmBonus(realm: CultivationRealm): BaseStats {
        val multiplier = realm.statMultiplier
        return BaseStats(
            (strength * multiplier).toInt(),
            (agility * multiplier).toInt(),
            (constitution * multiplier).toInt(),
            (intelligence * multiplier).toInt(),
            (perception * multiplier).toInt(),
            (luck * multiplier).toInt(),
            (spirituality * multiplier).toInt(),
            (willpower * multiplier).toInt()
        )
    }
}