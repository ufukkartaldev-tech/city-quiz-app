package com.example.oyun.managers

import com.example.oyun.ui.main.JokerType
import com.example.oyun.ui.main.ProfileManager
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles in-game shop purchases for jokers, city packs, and ad removal.
 */
@Singleton
class ShopManager @Inject constructor(
    private val profileManager: ProfileManager
) {

    companion object {
        const val PRICE_FIFTY_FIFTY = 150
        const val PRICE_SKIP = 250
        const val PRICE_GAIN_LIFE = 400
        const val PACK_PRICE = 1000

        fun getPrice(type: JokerType): Int {
            return when (type) {
                JokerType.FIFTY_FIFTY -> PRICE_FIFTY_FIFTY
                JokerType.SKIP -> PRICE_SKIP
                JokerType.GAIN_LIFE -> PRICE_GAIN_LIFE
            }
        }
    }

    /**
     * Joker satın al 🃏
     */
    fun buyJoker(type: JokerType): Boolean {
        val price = getPrice(type)
        if (profileManager.getCoins() < price) return false

        // SpendCoins atomik mi? ProfileManager içinde check yapılıyor.
        if (profileManager.spendCoins(price)) {
            profileManager.addJoker(type, 1)
            return true
        }
        return false
    }

    /**
     * Şehir Paketi satın al 🔓🏙️
     */
    fun buyCityPack(packId: String): Boolean {
        if (packId.isBlank()) return false
        
        // Return early if the pack is already unlocked.
        if (profileManager.isPackUnlocked(packId)) return true

        if (profileManager.getCoins() < PACK_PRICE) return false

        if (profileManager.spendCoins(PACK_PRICE)) {
            profileManager.unlockPack(packId)
            return true
        }
        return false
    }

    /**
     * Reklamları Kaldır 🚫📺
     */
    fun buyRemoveAds(): Boolean {
        val price = 2500
        if (profileManager.isAdsRemoved()) return true
        if (profileManager.getCoins() < price) return false

        if (profileManager.spendCoins(price)) {
            profileManager.removeAds()
            return true
        }
        return false
    }
}
