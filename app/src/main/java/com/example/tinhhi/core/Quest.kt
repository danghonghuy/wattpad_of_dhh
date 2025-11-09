package com.example.tinhhi.core
import kotlinx.serialization.Serializable

// Thêm các định nghĩa placeholder để sửa lỗi 'Unresolved reference'
interface QuestReward
interface QuestPrerequisite
@Serializable
data class Quest(
    val id: String,
    val title: String,
    val description: String,
    val type: QuestType,
    val difficulty: QuestDifficulty,
    val objectives: List<QuestObjective>,
    val rewards: List<QuestReward>,
    val timeLimit: Int = 0,
    val prerequisites: List<QuestPrerequisite> = emptyList()
) {
    fun isCompleted(): Boolean = objectives.all { it.isCompleted() }
    fun getCompletionPercentage(): Double {
        if (objectives.isEmpty()) return 0.0
        return objectives.count { it.isCompleted() }.toDouble() / objectives.size
    }
}
@Serializable
enum class QuestType {
    MAIN_STORY, SIDE_QUEST, DAILY, CULTIVATION, EXPLORATION, COMBAT
}
@Serializable
enum class QuestDifficulty(val multiplier: Double) {
    TRIVIAL(0.5), EASY(0.8), NORMAL(1.0), HARD(1.5), NIGHTMARE(2.0), LEGENDARY(3.0)
}

interface QuestObjective {
    val description: String
    val currentProgress: Int
    val targetProgress: Int

    fun isCompleted(): Boolean = currentProgress >= targetProgress
    fun getProgressText(): String = "$currentProgress/$targetProgress"
}
@Serializable
data class KillObjective(
    override val description: String,
    val enemyType: String,
    override var currentProgress: Int = 0,
    override val targetProgress: Int
) : QuestObjective
@Serializable
data class CollectObjective(
    override val description: String,
    val itemId: String,
    override var currentProgress: Int = 0,
    override val targetProgress: Int
) : QuestObjective
@Serializable
data class CultivationObjective(
    override val description: String,
    val targetRealm: CultivationRealm,
    override var currentProgress: Int = 0,
    override val targetProgress: Int = 1
) : QuestObjective