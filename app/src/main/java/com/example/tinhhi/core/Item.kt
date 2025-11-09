package com.example.tinhhi.core
import kotlinx.serialization.Serializable
@Serializable
data class Item(
    val id: String,
    val name: String,
    val description: String,
    val type: ItemType,
    val rarity: Rarity,
    val level: Int,
    val statBonuses: Map<String, Int>,
    val specialEffects: List<ItemEffect>,
    val value: Int,
    val durability: Int,
    val maxDurability: Int
) {
    fun canEquip(baseStats: BaseStats, realm: CultivationRealm): Boolean {
        return realm.level >= level / 10
    }
}

@Serializable
enum class ItemType {
    WEAPON_SWORD, WEAPON_SPEAR, WEAPON_BOW,
    ARMOR_HEAD, ARMOR_CHEST, ARMOR_LEGS, ARMOR_FEET,
    ACCESSORY_RING, ACCESSORY_AMULET,
    CONSUMABLE_PILL, CONSUMABLE_ELIXIR,
    MATERIAL_ORE, MATERIAL_HERB,
    TECHNIQUE_MANUAL, CULTIVATION_RESOURCE
}

@Serializable
enum class Rarity(val color: String, val dropRate: Double) {
    COMMON("Gray", 0.6),
    UNCOMMON("Green", 0.25),
    RARE("Blue", 0.1),
    EPIC("Purple", 0.04),
    LEGENDARY("Orange", 0.009),
    MYTHICAL("Red", 0.001)
}

@Serializable
data class ItemEffect(
    val type: EffectType,
    val value: Double,
    val duration: Int = 0
)

@Serializable
enum class EffectType {
    STAT_BONUS,
    DAMAGE_BOOST,
    DEFENSE_BOOST,
    CRITICAL_CHANCE,
    DODGE_CHANCE,
    CULTIVATION_SPEED,
    EXPERIENCE_BOOST,
    SPECIAL_ABILITY,
    HEAL_HP,
    HEAL_QI
}