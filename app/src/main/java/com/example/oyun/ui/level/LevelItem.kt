package com.example.oyun.ui.level

data class LevelItem(
    val levelNumber: Int,
    val isUnlocked: Boolean,
    val isCurrentLevel: Boolean = false,
    val stars: Int = 0
)
