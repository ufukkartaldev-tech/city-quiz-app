package com.example.oyun.ui

import android.os.Bundle
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import com.example.oyun.R
import com.example.oyun.databinding.ActivityStatsBinding
import com.example.oyun.ui.main.ProfileManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding

    @Inject
    lateinit var profileManager: ProfileManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        loadStats()
        playAnimations()
    }

    private fun setupUI() {
        binding.header.btnBack.setOnClickListener { finish() }
        binding.tvUserName.text = profileManager.getActiveUserDisplayName()
    }

    private fun loadStats() {
        val stats = profileManager.getProfileStats()

        // Percent Circle
        binding.tvAccuracyCircle.text = "${stats.accuracy}%"

        // Single Player Grid
        binding.statTotalQuestions.tvStatValue.text = stats.totalQuestions.toString()
        binding.statTotalQuestions.tvStatLabel.text = "Toplam Soru"

        binding.statTotalCorrect.tvStatValue.text = stats.totalCorrect.toString()
        binding.statTotalCorrect.tvStatLabel.text = "Doğru Cevap"

        binding.statHighestScore.tvStatValue.text = stats.highestScore.toString()
        binding.statHighestScore.tvStatLabel.text = "En Yüksek Skor"

        binding.statCurrentLevel.tvStatValue.text = stats.currentLevel.toString()
        binding.statCurrentLevel.tvStatLabel.text = "Mevcut Seviye"

        // Multiplayer Stats
        binding.tvMpWins.text = stats.mpWins.toString()
        binding.tvMpDraws.text = stats.mpDraws.toString()
        binding.tvMpLosses.text = stats.mpLosses.toString()
    }

    private fun playAnimations() {
        val anim = AnimationUtils.loadAnimation(this, R.anim.slide_up_bounce)
        binding.cardProfileSummary.startAnimation(anim)
        // Add more animations if needed for the grid items
    }
}
