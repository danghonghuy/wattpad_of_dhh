package com.example.tinhhi.core

import kotlinx.serialization.Serializable

@Serializable
enum class TimeOfDay(val displayName: String) {
    MORNING("Buổi sáng"),
    AFTERNOON("Buổi trưa"),
    EVENING("Buổi chiều"),
    NIGHT("Buổi tối")
}