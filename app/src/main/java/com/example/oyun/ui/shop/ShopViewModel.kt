package com.example.oyun.ui.shop

import androidx.lifecycle.ViewModel
import com.example.oyun.ui.main.ProfileManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ShopViewModel @Inject constructor(
    private val profileManager: ProfileManager
) : ViewModel() {

    private val _coins = MutableStateFlow(profileManager.getCoins())
    val coins: StateFlow<Int> = _coins

    private val _purchaseEvent = MutableStateFlow<PurchaseResult?>(null)
    val purchaseEvent: StateFlow<PurchaseResult?> = _purchaseEvent

    fun buyJoker(name: String, price: Int, fifty: Int, skip: Int, life: Int) {
        if (profileManager.spendCoins(price)) {
            profileManager.addJokerRewards(fifty, skip, life)
            _coins.value = profileManager.getCoins()
            _purchaseEvent.value = PurchaseResult.Success(name)
        } else {
            _purchaseEvent.value = PurchaseResult.Error("Yetersiz altın!")
        }
    }

    fun buyMysteryBox() {
        val price = 300
        if (profileManager.spendCoins(price)) {
            // Şans faktörü: 1 ile 3 arasında rastgele ödüller
            val fifty = (1..2).random()
            val skip = (1..2).random()
            val life = (1..2).random()
            
            profileManager.addJokerRewards(fifty, skip, life)
            _coins.value = profileManager.getCoins()
            _purchaseEvent.value = PurchaseResult.Success("Gizemli Kutu! ($fifty 50/50, $skip Pas, $life Can)")
        } else {
            _purchaseEvent.value = PurchaseResult.Error("Gizemli Kutu için yetersiz altın!")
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
