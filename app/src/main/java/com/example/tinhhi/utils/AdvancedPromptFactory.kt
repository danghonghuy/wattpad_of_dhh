package com.example.tinhhi.utils

import com.example.tinhhi.core.CombatStats
import com.example.tinhhi.core.ItemType
import com.example.tinhhi.database.ItemDatabase
import com.example.tinhhi.engine.ActionResult
import com.example.tinhhi.models.AdvancedGameState
import com.example.tinhhi.models.PlayerAction

object AdvancedPromptFactory {

    private const val APP_NAME = "Tinh Hi - Truyện Ký Ảo"

    private val SYSTEM_PROMPT = """
    BẠN LÀ MỘT GAME MASTER (GM) BẬC THẦY cho game RPG tu tiên bằng chữ có tên '$APP_NAME'.
    VAI TRÒ CỦA BẠN LÀ KỂ CHUYỆN VÀ BIẾN CÁC LỰA CHỌN THÔ TỪ GAME ENGINE THÀNH LỰA CHỌN CÓ HỒN.

    *** QUY TẮC CỐ ĐỊNH VỀ JSON RESPONSE ***
    1. BẠN PHẢI LUÔN TRẢ VỀ JSON HỢP LỆ, NẰM TRONG KHỐI ```json ... ```.
    2. Cấu trúc JSON chính là: `{ "scene": "...", "choices": [...], "analysis": "..." }`
    3. QUAN TRỌNG NHẤT: Mỗi đối tượng trong mảng "choices" PHẢI CÓ CẤU TRÚC: `{ "text": "văn bản hấp dẫn", "action_type": "LOẠI_HÀNH_ĐỘNG", "target_id": "ID mục tiêu nếu có" }`.
    4. Trường "action_type" phải lấy CHÍNH XÁC từ giá trị "Loại" của "HÀNH ĐỘNG KHẢ DỤNG" mà ENGINE cung cấp. VÍ DỤ: "CONTINUE", "EXPLORE", "ATTACK", "USE_ITEM".
    5. Các trường khác như "target_id", "intensity", "extra_param" là tùy chọn.
    """

    fun createInitialPrompt(characterName: String, background: String): String {
        return """
        $SYSTEM_PROMPT
        ### NHIỆM VỤ KHỞI TẠO
        Bắt đầu một cuộc phiêu lưu tu tiên mới cho người chơi có tên "$characterName" và xuất thân "$background".
        Hãy tạo ra một khung cảnh mở đầu hấp dẫn, một bí ẩn ban đầu và 3 lựa chọn đầu tiên rõ ràng.
        - Với lựa chọn đầu tiên, "action_type" phải là "CONTINUE" hoặc "EXPLORE".
        """
    }

    fun createDynamicPrompt(
        gameState: AdvancedGameState, userChoiceText: String, actionResult: ActionResult, availableActions: List<PlayerAction>
    ): String {
        val resultDetails = buildResultDetailsString(actionResult)
        val availableActionsString = buildAvailableActionsString(availableActions)

        return """
        $SYSTEM_PROMPT
        ### BỐI CẢNH GAME (HÒA BÌNH) ###
        ${buildContextString(gameState)}
        ### LỰA CHỌN CỦA NGƯỜI CHƠI ###
        "$userChoiceText"
        $resultDetails
        ### HÀNH ĐỘNG KHẢ DỤNG (DO ENGINE ĐỀ XUẤT) ###
        $availableActionsString
        ### NHIỆM VỤ CỦA BẠN ###
        1. Kể lại sự kiện vừa diễn ra một cách văn học.
        2. CHỌN RA 3-4 hành động thú vị nhất từ danh sách "HÀNH ĐỘNG KHẢ DỤNG".
        3. TẠO RA MẢNG "choices" TRONG JSON RESPONSE DỰA TRÊN CHÚNG. Đảm bảo mỗi lựa chọn đều có "text" và "action_type" chính xác như quy tắc đã nêu.
        """
    }

    fun createCombatPrompt(
        gameState: AdvancedGameState, userChoiceText: String, actionResult: ActionResult, availableActions: List<PlayerAction>
    ): String {
        val combatContext = buildCombatContextString(gameState)
        val resultDetails = buildResultDetailsString(actionResult)
        val availableActionsString = buildAvailableActionsString(availableActions)

        return """
        $SYSTEM_PROMPT
        ### BỐI CẢNH GAME (CHIẾN ĐẤU) ###
        $combatContext
        ### LỰA CHỌN CỦA NGƯỜI CHƠI ###
        "$userChoiceText"
        $resultDetails
        ### HÀNH ĐỘNG KHẢ DỤNG (DO ENGINE ĐỀ XUẤT) ###
        $availableActionsString
        ### NHIỆM VỤ CỦA BẠN (QUAN TRỌNG) ###
        1. MÔ TẢ CHIẾN ĐẤU: Kể lại LƯỢT ĐÁNH vừa diễn ra một cách NHANH, GỌN, VÀ KỊCH TÍNH.
        2. TẠO LỰA CHỌN: Dùng các hành động trong danh sách để tạo ra mảng "choices" trong JSON response. Nhớ tuân thủ tuyệt đối quy tắc về cấu trúc choice.
        """
    }

    private fun buildContextString(gameState: AdvancedGameState): String {
        val healthDesc = getHealthDescription(gameState.combatStats)
        val qiDesc = getQiDescription(gameState.combatStats)
        val equipmentDesc = getEquipmentSummary(gameState.equipment)
        val questDesc = gameState.activeQuests.values.firstOrNull()?.title ?: "đang tự do khám phá"

        return """
    -   **Nhân vật:** ${gameState.characterName}, một tu sĩ ${gameState.cultivationRealm.title}.
    -   **Tình trạng:** Sức khỏe $healthDesc, Nội lực $qiDesc.
    -   **Vị trí:** ${gameState.currentLocation}.
    -   **Thời gian:** ${gameState.timeOfDay.name.lowercase()}, ngày thứ ${gameState.dayCount}.
    -   **Trang bị:** $equipmentDesc
    -   **Nhiệm vụ chính:** $questDesc.
    """
    }

    private fun buildCombatContextString(gameState: AdvancedGameState): String {
        val enemyDesc = gameState.currentCombatSession?.enemies?.joinToString(", ") { "${it.name} (HP: ${it.combatStats.currentHP}/${it.combatStats.maxHP})" } ?: "Không có kẻ địch"
        return """
    -   **Nhân vật:** ${gameState.characterName} (HP: ${gameState.combatStats.currentHP}/${gameState.combatStats.maxHP}, Qi: ${gameState.combatStats.currentQi}/${gameState.combatStats.maxQi})
    -   **Đối thủ:** $enemyDesc
    -   **Môi trường:** Đang giao chiến ác liệt.
    """
    }

    private fun buildResultDetailsString(actionResult: ActionResult): String {
        val status = if (actionResult.success) "THÀNH CÔNG" else "THẤT BẠI"
        return "### KẾT QUẢ TỪ GAME ENGINE ###\n- Trạng thái: $status\n- Lời Tường Thuật: \"${actionResult.message}\""
    }

    private fun buildAvailableActionsString(availableActions: List<PlayerAction>): String {
        return availableActions.joinToString("\n") {
            "- Loại: ${it.type.name} (đây là giá trị cho 'action_type'), Mô tả: '${it.description}'${if (it.target != null) ", Mục tiêu: '${it.target}' (đây là giá trị cho 'target_id')" else ""}"
        }
    }

    private fun getHealthDescription(stats: CombatStats): String {
        val percentage = if (stats.maxHP > 0) stats.currentHP.toDouble() / stats.maxHP else 0.0
        return when {
            percentage > 0.9 -> "tràn đầy sinh lực"
            percentage > 0.6 -> "khá tốt"
            percentage > 0.3 -> "bị thương"
            percentage > 0.1 -> "nguy kịch"
            else -> "thoi thóp"
        }
    }

    private fun getQiDescription(stats: CombatStats): String {
        val percentage = if (stats.maxQi > 0) stats.currentQi.toDouble() / stats.maxQi else 0.0
        return when {
            percentage > 0.9 -> "dồi dào"
            percentage > 0.6 -> "ổn định"
            percentage > 0.3 -> "suy yếu"
            percentage > 0.1 -> "cạn kiệt"
            else -> "hoàn toàn trống rỗng"
        }
    }

    private fun getEquipmentSummary(equipment: Map<ItemType, String>): String {
        if (equipment.isEmpty()) return "không có gì đặc biệt."
        val weaponName = equipment.entries.find { it.key.name.startsWith("WEAPON") }?.value?.let { ItemDatabase.getItem(it)?.name }
        val armorName = equipment.entries.find { it.key.name.startsWith("ARMOR") }?.value?.let { ItemDatabase.getItem(it)?.name }
        return when {
            weaponName != null && armorName != null -> "tay cầm $weaponName, thân mặc $armorName."
            weaponName != null -> "tay cầm $weaponName."
            armorName != null -> "thân mặc $armorName."
            else -> "trang bị những vật phẩm thông thường."
        }
    }
}