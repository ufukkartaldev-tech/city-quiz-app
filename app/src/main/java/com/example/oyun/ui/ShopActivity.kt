package com.example.oyun.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.oyun.databinding.ActivityShopBinding
import com.example.oyun.ui.shop.ShopViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collect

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
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnBuyFifty.setOnClickListener {
            viewModel.buyJoker("Yarı Yarıya Jokeri", 150, 1, 0, 0)
        }

        binding.btnBuySkip.setOnClickListener {
            viewModel.buyJoker("Pas Geç Jokeri", 100, 0, 1, 0)
        }

        binding.btnBuyLife.setOnClickListener {
            viewModel.buyJoker("Can Takviyesi", 200, 0, 0, 1)
        }

        binding.btnBuyMystery.setOnClickListener {
            viewModel.buyMysteryBox()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launchWhenStarted {
            viewModel.coins.collect { count ->
                binding.tvCoinBalance.text = count.toString()
            }
        }

        lifecycleScope.launchWhenStarted {
            viewModel.purchaseEvent.collect { result ->
                when (result) {
                    is ShopViewModel.PurchaseResult.Success -> {
                        Toast.makeText(this@ShopActivity, "${result.itemName} başarıyla satın alındı!", Toast.LENGTH_SHORT).show()
                        viewModel.clearEvent()
                    }
                    is ShopViewModel.PurchaseResult.Error -> {
                        Toast.makeText(this@ShopActivity, result.message, Toast.LENGTH_SHORT).show()
                        viewModel.clearEvent()
                    }
                    null -> {}
                }
            }
        }
    }
}
