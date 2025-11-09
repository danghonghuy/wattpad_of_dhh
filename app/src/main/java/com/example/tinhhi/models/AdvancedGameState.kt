package com.example.tinhhi.models

import com.example.tinhhi.core.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.min

@Serializable
data class AdvancedGameState(
    var characterName: String = "Vô Danh",
    var currentLocation: String = "Tân Thủ Thôn",
    var dayCount: Int = 1,
    var timeOfDay: TimeOfDay = TimeOfDay.MORNING,
    var cultivationRealm: CultivationRealm = CultivationRealm.MORTAL,
    var cultivationPoints: Int = 0,
    var baseStats: BaseStats = BaseStats(),
    var combatStats: CombatStats,
    var knownSkills: MutableMap<String, Skill> = mutableMapOf(),
    var equippedSkills: MutableList<String> = mutableListOf(),
    var skillCooldowns: MutableMap<String, Int> = mutableMapOf(),
    var inventory: MutableMap<String, Int> = mutableMapOf(),
    var equipment: MutableMap<ItemType, String> = mutableMapOf(),
    var storageCapacity: Int = 20,
    var coins: Int = 100,
    var activeQuests: MutableMap<String, Quest> = mutableMapOf(),
    var completedQuests: MutableSet<String> = mutableSetOf(),
    var achievements: MutableSet<String> = mutableSetOf(),
    var reputation: MutableMap<String, Int> = mutableMapOf(),
    var visitedLocations: MutableSet<String> = mutableSetOf("Tân Thủ Thôn"),
    var discoveredSecrets: MutableSet<String> = mutableSetOf(),
    var worldFlags: MutableMap<String, Boolean> = mutableMapOf(),
    var relationshipWithNPCs: MutableMap<String, NPCRelation> = mutableMapOf(),
    var isInCombat: Boolean = false,
    var currentCombatSession: CombatSession? = null,
    var combatExperience: Int = 0,
    var totalPlayTime: Long = 0L,
    var enemiesDefeated: MutableMap<String, Int> = mutableMapOf(),
    var itemsCrafted: MutableMap<String, Int> = mutableMapOf(),
    var locationsExplored: Int = 1,
    var breakthroughsAchieved: Int = 0,
    var storySummary: String = "",
    var recentHistory: MutableList<String> = mutableListOf(),
    var importantMemories: MutableMap<String, String> = mutableMapOf(),
    var currentChapter: String = "Khởi Đầu"
) {

    companion object {
        @kotlinx.serialization.Transient
        private val jsonForCopy = Json { ignoreUnknownKeys = true }

        fun createNew(): AdvancedGameState {
            val baseStats = BaseStats()
            val realm = CultivationRealm.MORTAL
            val combatStats = CombatCalculator.calculateCombatStats(baseStats, realm)
            // SỬA Ở ĐÂY: cultivationRealm = realm
            return AdvancedGameState(baseStats = baseStats, cultivationRealm = realm, combatStats = combatStats)
        }
    }

    fun deepCopy(): AdvancedGameState {
        val string = jsonForCopy.encodeToString(serializer(), this)
        return jsonForCopy.decodeFromString(serializer(), string)
    }

    fun recalculateCombatStats() {
        val oldHP = this.combatStats.currentHP
        val oldQi = this.combatStats.currentQi

        // 1. Tạo bản sao chỉ số gốc để cộng dồn
        val statsWithEquipment = this.baseStats.copy()

        // 2. Lặp qua các trang bị đang mặc
        this.equipment.values.forEach { itemId ->
            // Lấy thông tin trang bị từ database
            ItemDatabase.getItem(itemId)?.let { item ->
                // Lặp qua các chỉ số cộng thêm của trang bị
                item.statBonuses.forEach { (statName, bonusValue) ->
                    when (statName.lowercase()) {
                        "strength" -> statsWithEquipment.strength += bonusValue
                        "agility" -> statsWithEquipment.agility += bonusValue
                        "constitution" -> statsWithEquipment.constitution += bonusValue
                        "intelligence" -> statsWithEquipment.intelligence += bonusValue
                        "perception" -> statsWithEquipment.perception += bonusValue
                        "luck" -> statsWithEquipment.luck += bonusValue
                        "spirituality" -> statsWithEquipment.spirituality += bonusValue
                        "willpower" -> statsWithEquipment.willpower += bonusValue
                        // Thêm các chỉ số đặc biệt khác nếu có, ví dụ "storage"
                        "storage" -> this.storageCapacity += bonusValue
                    }
                }
            }
        }

        // 3. Tính toán CombatStats cuối cùng dựa trên chỉ số đã được cộng dồn
        val newCombatStats = CombatCalculator.calculateCombatStats(statsWithEquipment, this.cultivationRealm)

        // 4. Giữ lại HP/Qi hiện tại
        newCombatStats.currentHP = min(oldHP, newCombatStats.maxHP)
        newCombatStats.currentQi = min(oldQi, newCombatStats.maxQi)

        this.combatStats = newCombatStats
    }

    fun addItem(itemId: String, quantity: Int = 1): Boolean {
        if (inventory.size >= storageCapacity && !inventory.containsKey(itemId)) {
            return false
        }
        inventory[itemId] = (inventory[itemId] ?: 0) + quantity
        return true
    }

    fun removeItem(itemId: String, quantity: Int = 1): Boolean {
        val currentQuantity = inventory[itemId] ?: 0
        if (currentQuantity < quantity) return false

        inventory[itemId] = currentQuantity - quantity
        if (inventory[itemId]!! <= 0) {
            inventory.remove(itemId)
        }
        return true
    }

    fun advanceTime(hours: Int = 1) {
        repeat(hours) {
            when (timeOfDay) {
                TimeOfDay.MORNING -> timeOfDay = TimeOfDay.AFTERNOON
                TimeOfDay.AFTERNOON -> timeOfDay = TimeOfDay.EVENING
                TimeOfDay.EVENING -> timeOfDay = TimeOfDay.NIGHT
                TimeOfDay.NIGHT -> {
                    timeOfDay = TimeOfDay.MORNING
                    dayCount++
                    skillCooldowns.clear()
                    combatStats = combatStats.copy(
                        currentHP = min(combatStats.maxHP, combatStats.currentHP + combatStats.maxHP / 4),
                        currentQi = min(combatStats.maxQi, combatStats.currentQi + combatStats.maxQi / 3)
                    )
                }
            }
        }
    }

    fun getPowerLevel(): Int {
        return combatStats.physicalAttack + combatStats.spiritualAttack +
                combatStats.physicalDefense + combatStats.spiritualDefense +
                combatStats.maxHP / 10 + combatStats.maxQi / 5
    }
}

@Serializable
enum class TimeOfDay {
    MORNING,
    AFTERNOON,
    EVENING,
    NIGHT
}

@Serializable
data class NPCRelation(
    val npcId: String,
    var friendshipLevel: Int = 0,
    var trustLevel: Int = 0,
    var romanticLevel: Int = 0,
    var lastInteraction: Int = 0,
    var specialFlags: MutableSet<String> = mutableSetOf()
)

@Serializable
data class CombatSession(
    val sessionId: String,
    val enemies: MutableList<Enemy>,
    var currentTurn: Int = 0,
    var playerAction: PlayerAction? = null,
    val turnOrder: List<String> = emptyList(),
    var isPlayerTurn: Boolean = true,
    val environment: CombatEnvironment = CombatEnvironment.NORMAL,
    var specialConditions: MutableList<CombatCondition> = mutableListOf()
)

@Serializable
enum class CombatEnvironment {
    NORMAL, CAVE, FOREST, SPIRITUAL_GROUND
}

@Serializable
data class CombatCondition(
    val name: String,
    val turnsRemaining: Int
)

@Serializable
data class StatusEffect(
    val name: String,
    val turns: Int
)

@Serializable
enum class AIPattern {
    AGGRESSIVE, DEFENSIVE, SUPPORT, RANDOM
}

@Serializable
data class LootEntry(
    val itemId: String,
    val dropRate: Double
)

@Serializable
data class Enemy(
    val id: String,
    val name: String,
    val level: Int,
    val type: EnemyType,
    var combatStats: CombatStats,
    val skills: List<String>,
    val lootTable: List<LootEntry>,
    val aiPattern: AIPattern,
    var statusEffects: MutableList<StatusEffect> = mutableListOf()
)

@Serializable
enum class EnemyType {
    WILD_BEAST, DEMONIC_CULTIVATOR, SPIRIT, UNDEAD, HUMAN_BANDIT,
    SECT_DISCIPLE, ANCIENT_GUARDIAN, HEAVENLY_TRIBULATION
}