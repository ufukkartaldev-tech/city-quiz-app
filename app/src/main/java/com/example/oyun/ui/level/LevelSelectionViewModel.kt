package com.example.oyun.ui.level

import androidx.lifecycle.ViewModel
import com.example.oyun.ui.main.ProfileManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class LevelSelectionViewModel @Inject constructor(
    private val profileManager: ProfileManager
) : ViewModel() {

    companion object {
        const val TOTAL_LEVELS = 10
    }

    private val _levels = MutableStateFlow<List<LevelItem>>(emptyList())
    val levels: StateFlow<List<LevelItem>> = _levels.asStateFlow()

    init {
        loadLevels()
    }

    fun loadLevels() {
        val currentLevel = profileManager.getCurrentLevel()
        val list = (1..TOTAL_LEVELS).map { level ->
            val isUnlocked = profileManager.isLevelUnlocked(level)
            val isCurrent = level == currentLevel
            val stars = when {
                !isUnlocked -> 0
                level < currentLevel -> 3
                level == currentLevel -> 1
                else -> 1
            }
            LevelItem(
                levelNumber = level,
                isUnlocked = isUnlocked,
                isCurrentLevel = isCurrent,
                stars = stars
            )
        }
        _levels.value = list
    }
}
