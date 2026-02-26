package com.example.oyun.managers

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ComboManager @Inject constructor() {

    companion object {
        // Hız Sınırları (ms değil saniye)
        const val FAST_ANSWER_THRESHOLD = 5
        const val MEDIUM_ANSWER_THRESHOLD = 10

        // Puan Bonusları
        const val FAST_SPEED_BONUS = 50
        const val MEDIUM_SPEED_BONUS = 20

        // Kombo Eşikleri
        const val STREAK_TIER_1 = 3
        const val STREAK_TIER_2 = 5
        const val STREAK_TIER_3 = 10

        // Çarpanlar
        const val MULTIPLIER_TIER_1 = 1.2
        const val MULTIPLIER_TIER_2 = 1.5
        const val MULTIPLIER_TIER_3 = 2.0
    }

    /**
     * Kombo çarpanı ve hız bonusuna göre final puanı hesaplar.
     * Formül: (Taban Puan + Hız Bonusu) * Kombo Çarpanı
     */
    fun calculateScore(baseScore: Int, streak: Int, timeSpentSec: Int): Int {
        val safeBaseScore = baseScore.coerceAtLeast(0)
        val safeStreak = streak.coerceAtLeast(0)
        val safeTime = timeSpentSec.coerceAtLeast(0)

        // 1. Hız Bonusunu Belirle 
        val speedBonus = when {
            safeTime <= FAST_ANSWER_THRESHOLD -> FAST_SPEED_BONUS
            safeTime <= MEDIUM_ANSWER_THRESHOLD -> MEDIUM_SPEED_BONUS
            else -> 0
        }

        // 2. Kombo Çarpanını Belirle
        val multiplier = when {
            safeStreak >= STREAK_TIER_3 -> MULTIPLIER_TIER_3
            safeStreak >= STREAK_TIER_2 -> MULTIPLIER_TIER_2
            safeStreak >= STREAK_TIER_1 -> MULTIPLIER_TIER_1
            else -> 1.0
        }

        // 3. Hesapla: (Taban + Bonus) * Çarpan -> Oyuncuyu daha çok ödüllendirir!
        return ((safeBaseScore + speedBonus) * multiplier).toInt()
    }

    /**
     * Puanın dışında kazanılacak altın miktarını da komboya göre artırır.
     */
    fun calculateCoinBonus(streak: Int): Int {
        val safeStreak = streak.coerceAtLeast(0)
        return if (safeStreak >= STREAK_TIER_2) (safeStreak / STREAK_TIER_2) * 5 else 0
    }
}
