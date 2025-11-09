package com.example.tinhhi.engine

import com.example.tinhhi.core.*
import com.example.tinhhi.database.CraftingDatabase
import com.example.tinhhi.database.ItemDatabase
import com.example.tinhhi.models.*
import kotlin.random.Random

class AdvancedGameEngine {

    fun resolveAction(gameState: AdvancedGameState, action: PlayerAction): ActionResult {
        if (gameState.isInCombat) {
            return resolveCombatAction(gameState, action)
        }
        return when (action.type) {
            ActionType.EXPLORE -> resolveExploration(gameState)
            ActionType.MEDITATE -> resolveMeditation(gameState, action.intensity)
            ActionType.REST -> resolveResting(gameState)
            ActionType.USE_ITEM -> resolveUseItem(gameState, action.target)
            ActionType.CRAFT -> resolveCrafting(gameState, action.target)
            ActionType.HUNT -> resolveHunting(gameState)
            ActionType.GATHER -> resolveGathering(gameState)
            ActionType.SOCIALIZE -> resolveSocialize(gameState, action.target)
            ActionType.STUDY -> resolveStudy(gameState, action.target)
            ActionType.INVESTIGATE -> resolveInvestigate(gameState, action.target)
            ActionType.CHALLENGE -> resolveChallenge(gameState, action.target)
            ActionType.EQUIP_ITEM -> resolveEquipItem(action.target)
            ActionType.TRADE -> ActionResult(true, "Bạn tìm một nơi để trao đổi hàng hóa.")
            ActionType.INVENTORY -> ActionResult(true, "Bạn kiểm tra lại hành trang của mình.")
            else -> ActionResult(false, "Hành động không xác định.")
        }
    }

    fun getAvailableActions(gameState: AdvancedGameState): List<PlayerAction> {
        if (gameState.isInCombat) {
            val actions = mutableListOf<PlayerAction>()
            actions.add(PlayerAction(ActionType.ATTACK, "Tấn công thường"))
            return actions
        }

        val actions = mutableListOf<PlayerAction>()
        actions.add(PlayerAction(ActionType.EXPLORE, "Khám phá xung quanh"))
        actions.add(PlayerAction(ActionType.MEDITATE, "Thiền định", intensity = "normal"))
        actions.add(PlayerAction(ActionType.INVENTORY, "Kiểm tra hành trang"))
        if (gameState.combatStats.currentHP < gameState.combatStats.maxHP) {
            actions.add(PlayerAction(ActionType.REST, "Nghỉ ngơi hồi phục"))
        }

        if (gameState.currentLocation == "Tân Thủ Thôn") {
            actions.add(PlayerAction(ActionType.SOCIALIZE, "Trò chuyện với dân làng", target = "dan_lang_chung"))
            actions.add(PlayerAction(ActionType.TRADE, "Đến tiệm tạp hóa", target = "tiem_tap_hoa_lao_trinh"))
            CraftingDatabase.getRecipe("recipe_hoi_nguyen_dan_ha_pham")?.let { recipe ->
                if (recipe.materials.all { (matId, qty) -> (gameState.inventory[matId] ?: 0) >= qty }) {
                    actions.add(PlayerAction(ActionType.CRAFT, "Luyện chế Hồi Nguyên Đan", target = recipe.id))
                }
            }
        }

        if (gameState.currentLocation == "Rừng Hắc Ám") {
            actions.add(PlayerAction(ActionType.HUNT, "Săn tìm yêu thú"))
            actions.add(PlayerAction(ActionType.GATHER, "Thu thập linh thảo"))
        }

        gameState.inventory.keys.forEach { itemId ->
            val item = ItemDatabase.getItem(itemId)
            if (item != null) {
                if (item.type.toString().startsWith("CONSUMABLE")) {
                    actions.add(PlayerAction(ActionType.USE_ITEM, "Sử dụng ${item.name}", target = item.id))
                }
                if (item.type.toString().contains("WEAPON") || item.type.toString().contains("ARMOR")) {
                    actions.add(PlayerAction(ActionType.EQUIP_ITEM, "Trang bị ${item.name}", target = item.id))
                }
            }
        }
        return actions.distinctBy { it.description }
    }

    private fun resolveEquipItem(itemId: String?): ActionResult {
        if (itemId == null) return ActionResult(false, "Cần chọn trang bị.")
        val item = ItemDatabase.getItem(itemId) ?: return ActionResult(false, "Trang bị không tồn tại.")
        val changes = listOf(StateChange.EquipItemChange(itemId))
        return ActionResult(true, "Bạn đã trang bị ${item.name}.", emptyList(), changes)
    }

    private fun resolveHunting(gameState: AdvancedGameState): ActionResult {
        val changes = mutableListOf<StateChange>()
        val enemy = Enemy("wild_wolf_1", "Sói Rừng Hung Dữ", 1, EnemyType.WILD_BEAST,
            CombatStats(50, 50, 10, 10, 15, 0, 5, 2, 12, 0.1, 0.1),
            emptyList(), listOf(LootEntry("da_thu_bi", 0.5)), AIPattern.AGGRESSIVE)
        val session = CombatSession("combat_${System.currentTimeMillis()}", mutableListOf(enemy))
        changes.add(StateChange.StartCombat(session))
        return ActionResult(true, "Bạn gặp phải một con ${enemy.name}!", emptyList(), changes)
    }

    private fun resolveCombatAction(gameState: AdvancedGameState, action: PlayerAction): ActionResult {
        val changes = mutableListOf<StateChange>()
        val messages = mutableListOf<String>()
        val enemy = gameState.currentCombatSession?.enemies?.firstOrNull() ?: return ActionResult(false, "Lỗi: Không tìm thấy kẻ địch.")

        if (action.type == ActionType.ATTACK) {
            val damageResult = CombatCalculator.calculateDamage(gameState.combatStats, enemy.combatStats, AttackType.PHYSICAL)
            changes.add(StateChange.DamageEnemy(enemy.id, damageResult.damage))
            messages.add("Bạn tấn công ${enemy.name}, gây ${damageResult.damage} sát thương.")
            if (enemy.combatStats.currentHP - damageResult.damage <= 0) {
                messages.add("${enemy.name} đã bị đánh bại!")
                changes.add(StateChange.EndCombat(didPlayerWin = true))
                changes.add(StateChange.StatChange(Stat.COMBAT_EXPERIENCE, 50)) // Thưởng EXP
                if (Random.nextDouble() < (enemy.lootTable.firstOrNull()?.dropRate ?: 0.0)) {
                    changes.add(StateChange.ItemChange(enemy.lootTable.first().itemId, 1)) // Thưởng loot
                }
                return ActionResult(true, messages.joinToString("\n"), emptyList(), changes)
            }
        }

        val enemyDamageResult = CombatCalculator.calculateDamage(enemy.combatStats, gameState.combatStats, AttackType.PHYSICAL)
        changes.add(StateChange.StatChange(Stat.HP, -enemyDamageResult.damage))
        messages.add("${enemy.name} tấn công lại, gây ${enemyDamageResult.damage} sát thương cho bạn.")

        if (gameState.combatStats.currentHP - enemyDamageResult.damage <= 0) {
            messages.add("Bạn đã bị đánh bại!")
            changes.add(StateChange.EndCombat(didPlayerWin = false))
            return ActionResult(false, messages.joinToString("\n"), emptyList(), changes)
        }
        return ActionResult(true, messages.joinToString("\n"), emptyList(), changes)
    }

    private fun resolveResting(gameState: AdvancedGameState): ActionResult {
        val changes = mutableListOf<StateChange>()
        changes.add(StateChange.TimeChange(8))
        changes.add(StateChange.StatChange(Stat.HP, (gameState.combatStats.maxHP * 0.75).toInt()))
        changes.add(StateChange.StatChange(Stat.QI, (gameState.combatStats.maxQi * 0.50).toInt()))
        return ActionResult(true, "Một giấc ngủ sâu giúp bạn phục hồi.", emptyList(), changes)
    }

    private fun resolveMeditation(gameState: AdvancedGameState, intensity: String): ActionResult {
        val changes = mutableListOf<StateChange>()
        val hours = when (intensity) { "light" -> 2; "deep" -> 8; else -> 4 }
        val pointsGained = (hours * 15 * (1.0 + (gameState.baseStats.spirituality - 10) * 0.1)).toInt()
        val qiRecovered = (gameState.combatStats.maxQi * (0.1 * hours)).toInt()
        changes.add(StateChange.TimeChange(hours))
        changes.add(StateChange.StatChange(Stat.CULTIVATION_POINTS, pointsGained))
        changes.add(StateChange.StatChange(Stat.QI, qiRecovered))
        return ActionResult(true, "Thiền định giúp tu vi tăng tiến.", emptyList(), changes)
    }

    private fun resolveExploration(gameState: AdvancedGameState): ActionResult {
        val changes = mutableListOf<StateChange>()
        changes.add(StateChange.TimeChange(2))
        changes.add(StateChange.StatChange(Stat.QI, -15))
        if (Random.nextDouble() < (0.7 + (gameState.baseStats.perception - 10) * 0.02 + (gameState.baseStats.luck - 10) * 0.01)) {
            when (Random.nextDouble()) {
                in 0.0..0.5 -> changes.add(StateChange.ItemChange("linh_thao_ha_pham", Random.nextInt(1, 4)))
                in 0.5..0.75 -> changes.add(StateChange.ItemChange("thiet_khoang_tho", Random.nextInt(1, 3)))
                in 0.75..0.9 -> changes.add(StateChange.StatChange(Stat.COMBAT_EXPERIENCE, 25))
            }
            return ActionResult(true, "Cuộc khám phá có kết quả!", emptyList(), changes)
        } else {
            changes.add(StateChange.StatChange(Stat.HP, -Random.nextInt(5, 15)))
            return ActionResult(false, "Khám phá thất bại, bạn bị thương nhẹ.", emptyList(), changes)
        }
    }

    private fun resolveUseItem(gameState: AdvancedGameState, itemId: String?): ActionResult {
        if (itemId == null) return ActionResult(false, "Cần chọn vật phẩm.")
        if ((gameState.inventory[itemId] ?: 0) < 1) return ActionResult(false, "Không có vật phẩm này.")
        val item = ItemDatabase.getItem(itemId) ?: return ActionResult(false, "Vật phẩm không tồn tại.")
        if (!item.type.toString().startsWith("CONSUMABLE")) return ActionResult(false, "Không thể dùng trực tiếp.")
        val changes = mutableListOf<StateChange>()
        item.specialEffects.forEach { effect ->
            when (effect.type) {
                EffectType.HEAL_HP -> changes.add(StateChange.StatChange(Stat.HP, effect.value.toInt()))
                EffectType.HEAL_QI -> changes.add(StateChange.StatChange(Stat.QI, effect.value.toInt()))
                else -> {}
            }
        }
        if (changes.isEmpty()) return ActionResult(false, "Vật phẩm không có hiệu ứng tức thời.")
        changes.add(StateChange.ItemChange(itemId, -1))
        changes.add(StateChange.TimeChange(1))
        return ActionResult(true, "Bạn đã sử dụng ${item.name}.", emptyList(), changes)
    }

    private fun resolveCrafting(gameState: AdvancedGameState, recipeId: String?): ActionResult {
        if (recipeId.isNullOrBlank()) return ActionResult(false, "Chưa chọn công thức.")
        val recipe = CraftingDatabase.getRecipe(recipeId) ?: return ActionResult(false, "Công thức không tồn tại.")
        recipe.materials.forEach { (id, qty) -> if ((gameState.inventory[id] ?: 0) < qty) return ActionResult(false, "Không đủ ${ItemDatabase.getItem(id)?.name}.") }
        val changes = mutableListOf<StateChange>()
        changes.add(StateChange.TimeChange(recipe.craftingTime))
        recipe.materials.forEach { (id, qty) -> changes.add(StateChange.ItemChange(id, -qty)) }
        if (Random.nextDouble() < (0.7 + (gameState.baseStats.intelligence - 10) * 0.015)) {
            changes.add(StateChange.ItemChange(recipe.resultItemId, recipe.resultQuantity))
            return ActionResult(true, "Luyện chế thành công!", emptyList(), changes)
        } else {
            return ActionResult(false, "Luyện chế thất bại!", emptyList(), changes)
        }
    }

    private fun resolveGathering(g: AdvancedGameState) = ActionResult(true, "Bạn bắt đầu thu thập.")
    private fun resolveSocialize(g: AdvancedGameState, t: String?) = ActionResult(true, "Bạn bắt chuyện.")
    private fun resolveStudy(g: AdvancedGameState, t: String?) = ActionResult(true, "Bạn ngồi xuống nghiên cứu.")
    private fun resolveInvestigate(g: AdvancedGameState, t: String?) = ActionResult(true, "Bạn tỉ mỉ quan sát.")
    private fun resolveChallenge(g: AdvancedGameState, t: String?) = ActionResult(true, "Bạn đưa ra lời thách đấu.")
}