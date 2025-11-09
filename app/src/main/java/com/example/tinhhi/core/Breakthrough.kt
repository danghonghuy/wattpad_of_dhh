package com.example.tinhhi.core
import kotlinx.serialization.Serializable
@Serializable
class CultivationSystem {
    companion object {
        fun canBreakthrough(
            currentRealm: CultivationRealm,
            baseStats: BaseStats,
            cultivationPoints: Int,
            requirements: BreakthroughRequirements
        ): BreakthroughResult {
            val nextRealm = getNextRealm(currentRealm)
                ?: return BreakthroughResult(false, "Đã đạt đỉnh cao tu luyện!")

            val requiredPoints = calculateBreakthroughCost(nextRealm)
            val requiredStats = calculateStatRequirements(nextRealm)

            val failures = mutableListOf<String>()

            if (cultivationPoints < requiredPoints) {
                failures.add("Không đủ tu vi (cần $requiredPoints, có $cultivationPoints)")
            }

            if (baseStats.getTotal() < requiredStats) {
                failures.add("Chỉ số cơ bản chưa đạt yêu cầu (cần tổng $requiredStats)")
            }

            requirements.specialRequirements.forEach { req ->
                if (!req.isSatisfied()) {
                    failures.add(req.description)
                }
            }

            return if (failures.isEmpty()) {
                BreakthroughResult(true, "Có thể đột phá lên ${nextRealm.title}!")
            } else {
                BreakthroughResult(false, failures.joinToString("\n"))
            }
        }

        private fun getNextRealm(current: CultivationRealm): CultivationRealm? {
            val values = CultivationRealm.values()
            val currentIndex = values.indexOf(current)
            return if (currentIndex < values.size - 1) values[currentIndex + 1] else null
        }

        private fun calculateBreakthroughCost(realm: CultivationRealm): Int {
            return 100 * (realm.level * realm.level) + 500
        }

        private fun calculateStatRequirements(realm: CultivationRealm): Int {
            return 80 + realm.level * 20
        }
    }
}

@Serializable
data class BreakthroughResult(
    val canBreakthrough: Boolean,
    val message: String
)

@Serializable
data class BreakthroughRequirements(
    val specialRequirements: List<SpecialRequirement>
)

interface SpecialRequirement {
    val description: String
    fun isSatisfied(): Boolean
}