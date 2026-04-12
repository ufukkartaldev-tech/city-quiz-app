package com.example.oyun.ui.shop

import androidx.lifecycle.ViewModel
import com.example.oyun.managers.ShopManager
import com.example.oyun.ui.main.JokerType
import com.example.oyun.ui.main.ProfileManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Market/Shop ekranı için ViewModel.
 * Gümüşhane esnafı gibi net ve şeffaf! 🦾🛒
 */
@HiltViewModel
class ShopViewModel @Inject constructor(
    private val shopManager: ShopManager,
    private val profileManager: ProfileManager
) : ViewModel() {

    private val _coins = MutableStateFlow(profileManager.getCoins())
    val coins: StateFlow<Int> = _coins.asStateFlow()

    private val _purchaseEvent = MutableStateFlow<PurchaseResult?>(null)
    val purchaseEvent: StateFlow<PurchaseResult?> = _purchaseEvent.asStateFlow()

    /**
     * Joker satın al - ShopManager üzerinden güvenli ticaret 🃏
     */
    fun buyJoker(type: JokerType) {
        val itemName = when(type) {
            JokerType.FIFTY_FIFTY -> "50/50 Jokeri"
            JokerType.SKIP -> "Pas Geç Jokeri"
            JokerType.GAIN_LIFE -> "Ekstra Can"
        }

        if (shopManager.buyJoker(type)) {
            _coins.value = profileManager.getCoins()
            _purchaseEvent.value = PurchaseResult.Success(itemName)
        } else {
            _purchaseEvent.value = PurchaseResult.Error("Yetersiz altın yeğenim! Biraz daha oyun kazan.")
        }
    }

    /**
     * Şehir Paketi / Kilitli Seviye satın al 🏙️🔓
     */
    fun buyCityPack(packId: String) {
        if (shopManager.buyCityPack(packId)) {
            _coins.value = profileManager.getCoins()
            _purchaseEvent.value = PurchaseResult.Success("Yeni Şehir: $packId")
        } else {
            _purchaseEvent.value = PurchaseResult.Error("Bu şehre girmek için paran yetmiyor!")
        }
    }

    /**
     * Gizemli Kutu (Gamble/Risk) 🎲
     * Gümüşhane Dayı uyarısı: "Kumarın sonu pişmanlıktır ama bazen talih yüzüne güler!"
     */
    fun buyMysteryBox() {
        val price = 300
        if (profileManager.spendCoins(price)) {
            val fifty = (1..2).random()
            val skip = (1..2).random()
            val life = (1..2).random()
            
            profileManager.addJokerRewards(fifty, skip, life)
            _coins.value = profileManager.getCoins()
            _purchaseEvent.value = PurchaseResult.Success("Gizemli Kutu açıldı! Ganimet bol!")
        } else {
            _purchaseEvent.value = PurchaseResult.Error("Gizemli Kutu için altın biriktir.")
        }
    }

    /**
     * Reklamları Kaldır (Premium) 🚫📺
     */
    fun buyRemoveAds() {
        if (shopManager.buyRemoveAds()) {
            _coins.value = profileManager.getCoins()
            _purchaseEvent.value = PurchaseResult.Success("Premium Üyelik: Reklamlar Kaldırıldı!")
        } else {
            _purchaseEvent.value = PurchaseResult.Error("Premium olmak için daha fazla çalışman lazım yeğen!")
        }
    }

    fun clearEvent() {
        _purchaseEvent.value = null
    }

    sealed class PurchaseResult {
        data class Success(val itemName: String) : PurchaseResult()
        data class Error(val message: String) : PurchaseResult()
    }
}
