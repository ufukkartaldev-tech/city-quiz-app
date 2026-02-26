package com.example.oyun.managers

import android.content.SharedPreferences

data class MilestoneReward(
    val coins: Int,
    val jokers: Int,
    val message: String
)

class LevelRewardManager(
    private val prefs: SharedPreferences,
    private val activeUser: String
) {

    /**
     * Seviyenin bir ödül kilometre taşı olup olmadığını ve 
     * daha önce alınıp alınmadığını kontrol eder.
     */
    fun isRewardAvailable(level: Int): Boolean {
        if (level % 5 != 0) return false
        
        val claimKey = "reward_claimed_${activeUser}_level_$level"
        return !prefs.getBoolean(claimKey, false)
    }

    /**
     * Belirli bir seviye için ödül detaylarını döner.
     */
    fun getRewardDetails(level: Int): MilestoneReward? {
        if (level % 5 != 0) return null
        
        return when (level) {
            5 -> MilestoneReward(500, 1, "Tebrikler 5. Seviye Hediyesi!")
            10 -> MilestoneReward(1000, 2, "Harikasın! 10. Seviye Ustalık Paketi!")
            else -> MilestoneReward(200 * (level / 5), 1, "$level. Seviye Başarı Ödülü!")
        }
    }

    /**
     * Ödülü "alındı" olarak işaretler.
     */
    fun claimReward(level: Int) {
        val claimKey = "reward_claimed_${activeUser}_level_$level"
        prefs.edit().putBoolean(claimKey, true).apply()
    }
}
