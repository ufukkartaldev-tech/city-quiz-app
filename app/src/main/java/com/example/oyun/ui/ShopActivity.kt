package com.example.oyun.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.oyun.data.QuestionManager
import com.example.oyun.data.remote.AuthRepository
import com.example.oyun.databinding.ActivityShopBinding
import com.example.oyun.ui.main.ProfileManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class ShopActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShopBinding
    private lateinit var profileManager: ProfileManager

    @Inject
    lateinit var questionManager: QuestionManager
    @Inject
    lateinit var authRepository: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShopBinding.inflate(layoutInflater)
        setContentView(binding.root)

        profileManager = ProfileManager(
            prefs = getSharedPreferences("quiz_prefs", MODE_PRIVATE),
            authRepository = authRepository,
            questionManager = questionManager
        )

        setupUI()
        updateCoinDisplay()
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnBuyFifty.setOnClickListener {
            buyJoker("Yarı Yarıya Jokeri", 150, 1, 0, 0)
        }

        binding.btnBuySkip.setOnClickListener {
            buyJoker("Pas Geç Jokeri", 100, 0, 1, 0)
        }

        binding.btnBuyLife.setOnClickListener {
            buyJoker("Can Takviyesi", 200, 0, 0, 1)
        }
    }

    private fun updateCoinDisplay() {
        binding.tvCoinBalance.text = profileManager.getCoins().toString()
    }

    private fun buyJoker(name: String, price: Int, fifty: Int, skip: Int, life: Int) {
        if (profileManager.spendCoins(price)) {
            profileManager.addJokerRewards(fifty, skip, life)
            updateCoinDisplay()
            Toast.makeText(this, "$name başarıyla satın alındı!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Yetersiz altın! Çarkıfeleği deneyebilirsin.", Toast.LENGTH_SHORT).show()
        }
    }
}
