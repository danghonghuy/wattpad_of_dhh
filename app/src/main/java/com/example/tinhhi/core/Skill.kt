package com.example.tinhhi.core

import kotlinx.serialization.Serializable
@Serializable
data class Skill(
    val id: String,
    val name: String,
    val description: String,
    val type: SkillType,
    val level: Int,
    val maxLevel: Int,
    val experience: Int,
    val experienceToNext: Int,
    val qiCost: Int,
    val damage: Double,
    val cooldown: Int,
    val requirements: List<SkillRequirement>
) {
    fun canUse(combatStats: CombatStats, currentCooldowns: Map<String, Int>): Boolean {
        return combatStats.currentQi >= qiCost &&
                (currentCooldowns[id] ?: 0) <= 0
    }

    fun getEffectiveDamage(): Double = damage * (1.0 + level * 0.2)
}
@Serializable
enum class SkillType {
    PHYSICAL_ATTACK, SPIRITUAL_ATTACK, DEFENSIVE, UTILITY, PASSIVE, CULTIVATION
}
@Serializable
data class SkillRequirement(
    val type: RequirementType,
    val value: String
)
@Serializable
enum class RequirementType {
    CULTIVATION_REALM, STAT_MINIMUM, PREVIOUS_SKILL, ITEM_EQUIPPED
}