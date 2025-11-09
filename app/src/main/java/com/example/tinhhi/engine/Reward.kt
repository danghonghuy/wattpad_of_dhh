package com.example.tinhhi.engine

import com.example.tinhhi.core.Item

sealed interface Reward {
    val description: String
}

data class ItemReward(
    val item: Item,
    val quantity: Int
) : Reward {
    override val description: String
        get() = "Bạn nhận được $quantity x ${item.name}"
}

data class ExperienceReward(
    val amount: Int,
    val type: String
) : Reward {
    override val description: String
        get() = "Bạn nhận được $amount điểm kinh nghiệm $type."
}

data class StatReward(
    val stat: Stat,
    val amount: Int
) : Reward {
    override val description: String
        get() = "Chỉ số ${stat.name} của bạn được tăng $amount điểm."
}

data class NoReward(
    override val description: String = ""
) : Reward