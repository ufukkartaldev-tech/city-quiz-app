package com.example.oyun.managers

import android.content.Context
import android.content.SharedPreferences
import android.widget.Toast
import com.example.oyun.data.AchievementData
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AchievementManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: SharedPreferences
) {

    private var activeUser = "Misafir"

    init {
        activeUser = prefs.getString("last_active_user", "Misafir") ?: "Misafir"
    }

    private fun keyAchievement(user: String, id: String) = "profile_${user}_achievement_${id}"
    private fun keyLevel(user: String) = "profile_${user}_current_level"
    private fun keyTotalQuestions(user: String) = "profile_${user}_lifetime_questions"
    private fun keyTotalCorrect(user: String) = "profile_${user}_lifetime_correct"
    private fun keyWins(user: String) = "profile_${user}_mp_wins"

    // Başarım kontrol ve unlock fonksiyonu
    private fun checkAndUnlockAchievement(achievementId: String) {
        val key = keyAchievement(activeUser, achievementId)
        if (!prefs.getBoolean(key, false)) {
            prefs.edit().putBoolean(key, true).apply()

            // Başarım adını bul ve toast göster
            val achievement = AchievementData.achievements.find { it.id == achievementId }
            achievement?.let {
                Toast.makeText(context, "🏆 Başarım Kazanıldı: ${it.title}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Çeşitli game event'leri için kontrol fonksiyonları
    fun checkFirstGame() {
        val totalQuestions = prefs.getInt(keyTotalQuestions(activeUser), 0)
        if (totalQuestions > 0) {
            checkAndUnlockAchievement("first_game")
        }
    }

    fun checkFirstLevel() {
        val highestLevel = prefs.getInt(keyLevel(activeUser), 1)
        if (highestLevel >= 2) {
            checkAndUnlockAchievement("first_level")
        }
        if (highestLevel >= 5) {
            checkAndUnlockAchievement("reach_level_5")
        }
        if (highestLevel >= 8) {
            checkAndUnlockAchievement("reach_level_8")
        }
    }

    fun checkQuestionsMilestone() {
        val totalCorrect = prefs.getInt(keyTotalCorrect(activeUser), 0)
        if (totalCorrect >= 25) {
            checkAndUnlockAchievement("questions_25")
        }
        if (totalCorrect >= 100) {
            checkAndUnlockAchievement("questions_100")
        }
    }

    fun checkStreakAchievement(currentStreak: Int) {
        if (currentStreak >= 5) {
            checkAndUnlockAchievement("streak_5")
        }
    }

    fun checkLevelCompletedNoJokers(usedJokerInLevel: Boolean) {
        if (!usedJokerInLevel) {
            checkAndUnlockAchievement("level_no_joker")
        }
    }

    fun checkPerfectGame(usedJokerInEntireGame: Boolean, completedAllLevels: Boolean) {
        if (!usedJokerInEntireGame && completedAllLevels) {
            checkAndUnlockAchievement("perfect_game")
        }
    }

    fun checkMultiplayerAchievements() {
        val wins = prefs.getInt(keyWins(activeUser), 0)
        if (wins >= 1) {
            checkAndUnlockAchievement("mp_first_win")
        }
        if (wins >= 10) {
            checkAndUnlockAchievement("mp_wins_10")
        }
    }

    fun updateGameStats() {
        // İstatistik güncellemesi sonrası kontroller
        checkFirstGame()
        checkFirstLevel()
        checkQuestionsMilestone()
        checkMultiplayerAchievements()
    }
}