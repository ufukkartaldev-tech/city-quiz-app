package com.example.oyun.managers

import android.content.SharedPreferences
import com.example.oyun.data.remote.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

data class MilestoneReward(
    val coins: Int,
    val jokers: Int,
    val message: String
)

@Singleton
class LevelRewardManager @Inject constructor(
    private val prefs: SharedPreferences,
    private val authRepository: AuthRepository
) {
    private val activeUser: String get() = authRepository.getActiveUser()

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
