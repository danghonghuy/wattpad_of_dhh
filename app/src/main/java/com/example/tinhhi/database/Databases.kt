package com.example.tinhhi.database

import com.example.tinhhi.core.*
import com.example.tinhhi.models.CraftingRecipe
import com.example.tinhhi.world.WorldLocation

object ItemDatabase {
    private val items = mapOf(
        "thiet_kiem" to Item("thiet_kiem", "Thiết Kiếm", "Một thanh kiếm sắt.", ItemType.WEAPON_SWORD, Rarity.COMMON, 1, mapOf("strength" to 5), emptyList(), 10, 100, 100),
        "vai_bo" to Item("vai_bo", "Áo Vải Bố", "Một chiếc áo đơn sơ.", ItemType.ARMOR_CHEST, Rarity.COMMON, 1, mapOf("constitution" to 2), emptyList(), 5, 50, 50),

        "linh_thao_ha_pham" to Item("linh_thao_ha_pham", "Linh Thảo Hạ Phẩm", "Thảo dược thông thường, chứa một chút linh khí.", ItemType.MATERIAL_HERB, Rarity.COMMON, 1, emptyMap(), emptyList(), 3, 0, 0),
        "thiet_khoang_tho" to Item("thiet_khoang_tho", "Thiết Khoáng Thô", "Khoáng thạch sắt chưa qua tinh luyện.", ItemType.MATERIAL_ORE, Rarity.COMMON, 1, emptyMap(), emptyList(), 5, 0, 0),
        "da_thu_bi" to Item("da_thu_bi", "Da Thú Rừng", "Tấm da của một loài dã thú bình thường.", ItemType.MATERIAL_HERB, Rarity.UNCOMMON, 1, emptyMap(), emptyList(), 8, 0, 0),

        "dan_hoi_nguyen_ha_pham" to Item("dan_hoi_nguyen_ha_pham", "Hồi Nguyên Đan (Hạ Phẩm)", "Đan dược sơ cấp giúp phục hồi nội lực.", ItemType.CONSUMABLE_PILL, Rarity.UNCOMMON, 1, emptyMap(), listOf(ItemEffect(EffectType.HEAL_QI, 50.0)), 20, 0, 0),
        "dan_hoi_huyet_ha_pham" to Item("dan_hoi_huyet_ha_pham", "Hồi Huyết Tán (Hạ Phẩm)", "Thuốc bột sơ cấp giúp cầm máu và hồi phục sinh lực.", ItemType.CONSUMABLE_PILL, Rarity.UNCOMMON, 1, emptyMap(), listOf(ItemEffect(EffectType.HEAL_HP, 75.0)), 25, 0, 0),

        "truong_kiem_bach_luyen" to Item("truong_kiem_bach_luyen", "Trường Kiếm Bách Luyện", "Kiếm dài được rèn từ sắt tinh luyện trăm lần.", ItemType.WEAPON_SWORD, Rarity.UNCOMMON, 5, mapOf("strength" to 12, "agility" to 3), emptyList(), 150, 120, 120),
        "da_thu_giap" to Item("da_thu_giap", "Da Thú Giáp", "Áo giáp làm từ da thú, tăng cường khả năng phòng ngự.", ItemType.ARMOR_CHEST, Rarity.UNCOMMON, 5, mapOf("constitution" to 8), emptyList(), 120, 80, 80),

        "cong_phap_luyen_khi" to Item("cong_phap_luyen_khi", "Luyện Khí Quyết", "Sách công pháp nhập môn cho Luyện Khí Kỳ, giúp tăng tốc độ tu luyện.", ItemType.TECHNIQUE_MANUAL, Rarity.RARE, 1, emptyMap(), listOf(ItemEffect(EffectType.CULTIVATION_SPEED, 1.1)), 300, 0, 0),
        "ngu_kiem_thuat_quyen_1" to Item("ngu_kiem_thuat_quyen_1", "Ngự Kiếm Thuật (Quyển 1)", "Sách dạy kiếm pháp cơ bản của tu tiên giả.", ItemType.TECHNIQUE_MANUAL, Rarity.UNCOMMON, 1, emptyMap(), emptyList(), 100, 0, 0),
        "tinh_thach_ha_pham" to Item("tinh_thach_ha_pham", "Linh Thạch Hạ Phẩm", "Đá chứa đựng linh khí trời đất, đơn vị tiền tệ chính.", ItemType.CULTIVATION_RESOURCE, Rarity.COMMON, 1, emptyMap(), emptyList(), 1, 0, 0),

        "nhan_khong_gian_so_cap" to Item("nhan_khong_gian_so_cap", "Nhẫn Không Gian Sơ Cấp", "Trang sức chứa một không gian nhỏ, tăng sức chứa túi đồ.", ItemType.ACCESSORY_RING, Rarity.RARE, 10, mapOf("storage" to 20), emptyList(), 500, 0, 0),
        "phong_hanh_phu" to Item("phong_hanh_phu", "Phong Hành Phù", "Lá bùa giúp tăng tốc độ di chuyển trong một thời gian ngắn.", ItemType.CONSUMABLE_PILL, Rarity.RARE, 3, emptyMap(), listOf(ItemEffect(EffectType.STAT_BONUS, 20.0, 1)), 50, 0, 0),

        "manh_vo_bi_an" to Item("manh_vo_bi_an", "Mảnh Vỡ Bí Ẩn", "Một mảnh kim loại cổ xưa, khắc những hoa văn khó hiểu.", ItemType.MATERIAL_ORE, Rarity.EPIC, 0, emptyMap(), emptyList(), 0, 0, 0),
        "hoa_van_tuyet" to Item("hoa_van_tuyet", "Hóa Văn Tuyết", "Linh dược hiếm có, mọc ở nơi cực hàn.", ItemType.MATERIAL_HERB, Rarity.EPIC, 15, emptyMap(), emptyList(), 800, 0, 0),
        "dan_truc_co" to Item("dan_truc_co", "Trúc Cơ Đan", "Đan dược quý giá, tăng mạnh tỉ lệ đột phá Trúc Cơ Kỳ.", ItemType.CONSUMABLE_PILL, Rarity.LEGENDARY, 1, emptyMap(), emptyList(), 5000, 0, 0)
    )

    fun getItem(id: String): Item? {
        return items[id]
    }
}

object CraftingDatabase {
    private val recipes = mapOf(
        "recipe_hoi_nguyen_dan_ha_pham" to CraftingRecipe("recipe_hoi_nguyen_dan_ha_pham", mapOf("linh_thao_ha_pham" to 3), "dan_hoi_nguyen_ha_pham", 1, 2),
        "recipe_hoi_huyet_tan_ha_pham" to CraftingRecipe("recipe_hoi_huyet_tan_ha_pham", mapOf("linh_thao_ha_pham" to 2), "dan_hoi_huyet_ha_pham", 2, 1),
        "recipe_truong_kiem_bach_luyen" to CraftingRecipe("recipe_truong_kiem_bach_luyen", mapOf("thiet_khoang_tho" to 10), "truong_kiem_bach_luyen", 1, 8),
        "recipe_da_thu_giap" to CraftingRecipe("recipe_da_thu_giap", mapOf("da_thu_bi" to 5), "da_thu_giap", 1, 6)
    )

    fun getRecipe(id: String): CraftingRecipe? {
        return recipes[id]
    }
}

object WorldDatabase {
    fun getLocation(id: String): WorldLocation? {
        return null
    }
}