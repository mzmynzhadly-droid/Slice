package com.example.data

data class PlayerProgress(
    val bestScore: Int = 0,
    val maxCombo: Int = 0,
    val totalSlices: Int = 0,
    val perfectSlices: Int = 0,
    val gamesPlayed: Int = 0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val highContrastEnabled: Boolean = false,
)
