package com.example.tinhhi.core
import kotlinx.serialization.Serializable
@Serializable
enum class CultivationRealm(val level: Int, val title: String, val statMultiplier: Double) {
    MORTAL(0, "Phàm Nhân", 1.0),
    QI_CONDENSATION_1(1, "Luyện Khí Sơ Kỳ", 1.2),
    QI_CONDENSATION_2(2, "Luyện Khí Trung Kỳ", 1.5),
    QI_CONDENSATION_3(3, "Luyện Khí Hoàn Mỹ", 1.8),
    FOUNDATION_1(4, "Trúc Cơ Sơ Kỳ", 2.2),
    FOUNDATION_2(5, "Trúc Cơ Trung Kỳ", 2.7),
    FOUNDATION_3(6, "Trúc Cơ Đại Viên Mãn", 3.3),
    CORE_FORMATION_1(7, "Kết Đan Sơ Kỳ", 4.0),
    CORE_FORMATION_2(8, "Kết Đan Trung Kỳ", 4.8),
    CORE_FORMATION_3(9, "Kết Đan Hoàn Mỹ", 5.7),
    NASCENT_SOUL(10, "Nguyên Anh", 7.0)
}