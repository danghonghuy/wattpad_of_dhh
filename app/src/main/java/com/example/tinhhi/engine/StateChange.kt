package com.example.tinhhi.engine

import com.example.tinhhi.models.AdvancedGameState
import com.example.tinhhi.models.CombatSession

sealed interface StateChange {
    fun apply(gameState: AdvancedGameState)

    data class StatChange(val stat: Stat, val delta: Int) : StateChange {
        override fun apply(gameState: AdvancedGameState) {
            when (stat) {
                Stat.HP -> gameState.combatStats = gameState.combatStats.copy(currentHP = (gameState.combatStats.currentHP + delta).coerceIn(0, gameState.combatStats.maxHP))
                Stat.QI -> gameState.combatStats = gameState.combatStats.copy(currentQi = (gameState.combatStats.currentQi + delta).coerceIn(0, gameState.combatStats.maxQi))
                Stat.STRENGTH -> gameState.baseStats.strength += delta
                Stat.AGILITY -> gameState.baseStats.agility += delta
                Stat.CONSTITUTION -> gameState.baseStats.constitution += delta
                Stat.INTELLIGENCE -> gameState.baseStats.intelligence += delta
                Stat.PERCEPTION -> gameState.baseStats.perception += delta
                Stat.LUCK -> gameState.baseStats.luck += delta
                Stat.SPIRITUALITY -> gameState.baseStats.spirituality += delta
                Stat.WILLPOWER -> gameState.baseStats.willpower += delta
                Stat.CULTIVATION_POINTS -> gameState.cultivationPoints += delta
                Stat.COMBAT_EXPERIENCE -> gameState.combatExperience += delta
                Stat.COINS -> gameState.coins += delta
            }
        }
    }
    data class EquipItemChange(val itemId: String) : StateChange {
        override fun apply(gameState: AdvancedGameState) {
            ItemDatabase.getItem(itemId)?.let { item ->
                // Cởi trang bị cũ ở vị trí tương ứng (nếu có)
                val oldItemId = gameState.equipment[item.type]
                if (oldItemId != null) {
                    gameState.addItem(oldItemId, 1) // Trả trang bị cũ vào túi
                }

                // Mặc trang bị mới
                gameState.equipment[item.type] = item.id
                gameState.removeItem(item.id, 1) // Xóa khỏi túi đồ
            }
        }
    }
    data class ItemChange(val itemId: String, val quantity: Int) : StateChange {
        override fun apply(gameState: AdvancedGameState) {
            if (quantity > 0) gameState.addItem(itemId, quantity) else gameState.removeItem(itemId, -quantity)
        }
    }

    data class LocationChange(val newLocationId: String) : StateChange {
        override fun apply(gameState: AdvancedGameState) {
            gameState.currentLocation = newLocationId
            gameState.visitedLocations.add(newLocationId)
        }
    }

    data class TimeChange(val hours: Int) : StateChange {
        override fun apply(gameState: AdvancedGameState) {
            gameState.advanceTime(hours)
        }
    }

    data class FlagChange(val flag: String, val value: Boolean) : StateChange {
        override fun apply(gameState: AdvancedGameState) {
            gameState.worldFlags[flag] = value
        }
    }

    data class CombatTrigger(val triggered: Boolean) : StateChange {
        override fun apply(gameState: AdvancedGameState) {
            gameState.isInCombat = triggered
            if (!triggered) gameState.currentCombatSession = null
        }
    }
    data class StartCombat(val session: CombatSession) : StateChange {
        override fun apply(gameState: AdvancedGameState) {
            gameState.isInCombat = true
            gameState.currentCombatSession = session
        }
    }

    data class EndCombat(val didPlayerWin: Boolean) : StateChange {
        override fun apply(gameState: AdvancedGameState) {
            gameState.isInCombat = false
            gameState.currentCombatSession = null
        }
    }

    data class DamageEnemy(val enemyId: String, val damage: Int) : StateChange {
        override fun apply(gameState: AdvancedGameState) {
            gameState.currentCombatSession?.enemies?.find { it.id == enemyId }?.let {
                it.combatStats.currentHP -= damage
            }
        }
    }
}

enum class Stat { HP, QI, STRENGTH, AGILITY, CONSTITUTION, INTELLIGENCE, PERCEPTION, LUCK, SPIRITUALITY, WILLPOWER, CULTIVATION_POINTS, COMBAT_EXPERIENCE, COINS }