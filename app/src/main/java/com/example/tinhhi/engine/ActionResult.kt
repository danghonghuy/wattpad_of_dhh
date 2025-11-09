package com.example.tinhhi.engine

data class ActionResult(
    val success: Boolean,
    val message: String,
    val rewards: List<Reward> = emptyList(),
    val stateChanges: List<StateChange> = emptyList()
)