package com.example.oyun.ui

import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.oyun.R
import com.example.oyun.databinding.ActivityShopBinding
import com.example.oyun.ui.main.JokerType
import com.example.oyun.ui.shop.ShopViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * In-game shop screen where players spend coins on jokers, packs, and ad removal.
 */
@AndroidEntryPoint
class ShopActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShopBinding
    private val viewModel: ShopViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShopBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        observeViewModel()
        playEntryAnimations()
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }

        // Lottie kontrolü (Dosya yoksa gizle)
        try {
            binding.lottieShopDecoration.setAnimation(R.raw.shop_anim)
        } catch (e: Exception) {
            binding.lottieShopDecoration.visibility = android.view.View.GONE
        }

        // 1. Joker Paketlerini Ayarla 🃏
        setupJokerCards()

        // 2. Şehir Paketlerini Ayarla 🏙️
        setupCityCards()

        // 3. Premium Özellikler 💎
        binding.btnBuyRemoveAds.setOnClickListener {
            viewModel.buyRemoveAds()
        }
    }

    private fun setupJokerCards() {
        // Fifty Fifty 🃏
        binding.cardBuyFifty.apply {
            icon.text = "🃏"
            title.text = "50/50 Jokeri"
            description.text = "2 yanlış şıkkı eler"
            btnBuy.text = "150 💰"
            btnBuy.setOnClickListener { viewModel.buyJoker(JokerType.FIFTY_FIFTY) }
        }

        // Skip ⏭️
        binding.cardBuySkip.apply {
            icon.text = "⏭️"
            title.text = "Pas Geç Jokeri"
            description.text = "Soruyu yanıtlamadan atlar"
            btnBuy.text = "250 💰"
            btnBuy.setOnClickListener { viewModel.buyJoker(JokerType.SKIP) }
        }

        // Life ❤️
        binding.cardBuyLife.apply {
            icon.text = "❤️"
            title.text = "Ekstra Can"
            description.text = "+1 Can ekler"
            btnBuy.text = "400 💰"
            btnBuy.setOnClickListener { viewModel.buyJoker(JokerType.GAIN_LIFE) }
        }

        // Mystery Box 🎁
        binding.cardMysteryBox.apply {
            icon.text = "🎁"
            title.text = "Gizemli Kutu"
            description.text = "Rastgele ganimetler çıkar!"
            btnBuy.text = "300 💰"
            btnBuy.setOnClickListener { 
                root.startAnimation(AnimationUtils.loadAnimation(this@ShopActivity, R.anim.shake))
                viewModel.buyMysteryBox() 
            }
        }
    }

    private fun setupCityCards() {
        // Efes
        binding.cardBuyCityEfes.apply {
            icon.text = "⛪"
            title.text = "Efes Antik Kent"
            description.text = "Ege'nin incisi soruları seni bekliyor."
            btnBuy.text = "1000 💰"
            btnBuy.setOnClickListener { viewModel.buyCityPack("Efes") }
        }

        // Gümüşhane
        binding.cardBuyCityGumus.apply {
            icon.text = "🏰"
            title.text = "Gümüşhane Dayı Paketi"
            description.text = "Memleketin en zorlu soruları!"
            btnBuy.text = "1000 💰"
            btnBuy.setOnClickListener { viewModel.buyCityPack("Gümüşhane") }
        }
    }

    private fun playEntryAnimations() {
        // Kartlar teker teker sahneye çıksın 🛡️🎭
        val slideAnim = AnimationUtils.loadAnimation(this, R.anim.slide_up_bounce)
        
        binding.cardRemoveAds.startAnimation(slideAnim)
        binding.cardBuyFifty.root.startAnimation(slideAnim)
        binding.cardBuySkip.root.startAnimation(slideAnim)
        binding.cardBuyLife.root.startAnimation(slideAnim)
        binding.cardMysteryBox.root.startAnimation(slideAnim)
        binding.cardBuyCityEfes.root.startAnimation(slideAnim)
        binding.cardBuyCityGumus.root.startAnimation(slideAnim)
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.coins.collect { count ->
                    // Bakiyede değişim olunca parlasın ✨💰
                    if (binding.tvCoinBalance.text != "0" && binding.tvCoinBalance.text != count.toString()) {
                        binding.tvCoinBalance.startAnimation(AnimationUtils.loadAnimation(this@ShopActivity, R.anim.reward_reveal))
                    }
                    binding.tvCoinBalance.text = count.toString()
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.purchaseEvent.collect { result ->
                    when (result) {
                        is ShopViewModel.PurchaseResult.Success -> {
                            Toast.makeText(this@ShopActivity, "✅ ${result.itemName} hayırlı olsun!", Toast.LENGTH_SHORT).show()
                            viewModel.clearEvent()
                        }
                        is ShopViewModel.PurchaseResult.Error -> {
                            // Hata durumunda cüzdanı salla! ❌👛
                            binding.tvCoinBalance.startAnimation(AnimationUtils.loadAnimation(this@ShopActivity, R.anim.shake))
                            Toast.makeText(this@ShopActivity, "❌ ${result.message}", Toast.LENGTH_SHORT).show()
                            viewModel.clearEvent()
                        }
                        null -> {}
                    }
                }
            }
        }
    }
}
