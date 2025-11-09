package com.example.tinhhi.core

import kotlinx.serialization.Serializable
import kotlin.math.*
import kotlin.random.Random

@Serializable
data class CombatStats(
    val maxHP: Int,
    var currentHP: Int,
    val maxQi: Int,
    var currentQi: Int,
    val physicalAttack: Int,
    val spiritualAttack: Int,
    val physicalDefense: Int,
    val spiritualDefense: Int,
    val speed: Int,
    val criticalChance: Double,
    val dodgeChance: Double
)

class CombatCalculator {
    companion object {
        fun calculateCombatStats(baseStats: BaseStats, realm: CultivationRealm): CombatStats {
            val effective = baseStats.applyRealmBonus(realm)
            val newMaxHP = 100 + effective.constitution * 5 + realm.level * 20
            val newMaxQi = 50 + effective.intelligence * 3 + realm.level * 15

            return CombatStats(
                maxHP = newMaxHP,
                currentHP = newMaxHP,
                maxQi = newMaxQi,
                currentQi = newMaxQi,
                physicalAttack = effective.strength * 2 + realm.level * 5,
                spiritualAttack = effective.intelligence * 2 + realm.level * 5,
                physicalDefense = effective.constitution + realm.level * 2,
                spiritualDefense = effective.willpower + realm.level * 2,
                speed = effective.agility + realm.level,
                criticalChance = min(0.5, (effective.perception * 0.02 + realm.level * 0.01)),
                dodgeChance = min(0.4, (effective.agility * 0.015 + realm.level * 0.008))
            )
        }

        fun calculateDamage(
            attacker: CombatStats,
            defender: CombatStats,
            attackType: AttackType,
            skillMultiplier: Double = 1.0
        ): DamageResult {
            val random = Random.Default

            val baseAttack = when(attackType) {
                AttackType.PHYSICAL -> attacker.physicalAttack
                AttackType.SPIRITUAL -> attacker.spiritualAttack
                AttackType.MIXED -> (attacker.physicalAttack + attacker.spiritualAttack) / 2
            }

            val defense = when(attackType) {
                AttackType.PHYSICAL -> defender.physicalDefense
                AttackType.SPIRITUAL -> defender.spiritualDefense
                AttackType.MIXED -> (defender.physicalDefense + defender.spiritualDefense) / 2
            }

            if (random.nextDouble() < defender.dodgeChance) {
                return DamageResult(0, false, true, false)
            }

            var damage = (baseAttack * skillMultiplier - defense).coerceAtLeast(1.0)

            val isCritical = random.nextDouble() < attacker.criticalChance
            if (isCritical) {
                damage *= 2.0
            }

            val variance = 0.9 + random.nextDouble() * 0.2
            damage = (damage * variance)

            return DamageResult(damage.toInt(), isCritical, false, false)
        }
    }
}

@Serializable
enum class AttackType {
    PHYSICAL, SPIRITUAL, MIXED
}

@Serializable
data class DamageResult(
    val damage: Int,
    val isCritical: Boolean,
    val isDodged: Boolean,
    val isBlocked: Boolean
)