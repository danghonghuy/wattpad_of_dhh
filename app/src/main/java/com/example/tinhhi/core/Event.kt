package com.example.tinhhi.core

import kotlin.random.Random
import kotlinx.serialization.Serializable
@Serializable
class RandomEventSystem {
    private val events = mutableListOf<RandomEvent>()

    fun checkForRandomEvent(
        location: String,
        playerStats: BaseStats,
        realm: CultivationRealm,
        luck: Int
    ): RandomEvent? {
        val eligibleEvents = events.filter { it.canTrigger(location, playerStats, realm) }
        if (eligibleEvents.isEmpty()) return null

        val luckModifier = 1.0 + (luck - 10) * 0.1
        val triggerChance = 0.1 * luckModifier

        return if (Random.nextDouble() < triggerChance) {
            eligibleEvents.randomOrNull()
        } else null
    }
}

@Serializable
data class RandomEvent(
    val id: String,
    val title: String,
    val description: String,
    val type: EventType,
    val triggerConditions: List<EventCondition>,
    val outcomes: List<EventOutcome>
) {
    fun canTrigger(location: String, stats: BaseStats, realm: CultivationRealm): Boolean {
        return triggerConditions.all { it.isMet(location, stats, realm) }
    }
}

@Serializable
enum class EventType {
    TREASURE_DISCOVERY, ENEMY_ENCOUNTER, NPC_MEETING,
    CULTIVATION_OPPORTUNITY, MERCHANT, NATURAL_DISASTER
}

interface EventCondition {
    fun isMet(location: String, stats: BaseStats, realm: CultivationRealm): Boolean
}

@Serializable
data class EventOutcome(
    val description: String,
    val statChanges: Map<String, Int> = emptyMap(),
    val itemRewards: List<String> = emptyList(),
    val experienceGain: Int = 0,
    val consequences: List<String> = emptyList()
)