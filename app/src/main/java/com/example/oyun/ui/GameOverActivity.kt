package com.example.oyun.ui

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.oyun.data.HighScore
import com.example.oyun.data.HighScoreDao
import com.example.oyun.data.remote.AuthRepository
import com.example.oyun.data.remote.FirebaseSyncService
import com.example.oyun.databinding.ActivityGameOverBinding
import com.example.oyun.managers.GambleManager
import com.example.oyun.R
import com.example.oyun.ui.main.JokerType
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class GameOverActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGameOverBinding

    @Inject
    lateinit var highScoreDao: HighScoreDao

    @Inject
    lateinit var firebaseSyncService: FirebaseSyncService

    @Inject
    lateinit var gambleManager: GambleManager

    @Inject
    lateinit var profileManager: com.example.oyun.ui.main.ProfileManager

    @Inject
    lateinit var achievementManager: com.example.oyun.managers.AchievementManager

    @Inject
    lateinit var adManager: com.example.oyun.managers.AdManager

    private var bannerAdView: com.google.android.gms.ads.AdView? = null

    private var currentCoinsEarned = 0
    private var isGambled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityGameOverBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBannerAd()

        val score = intent.getIntExtra(com.example.oyun.utils.IntentKeys.SCORE, 0)
        val correctAnswers = intent.getIntExtra(com.example.oyun.utils.IntentKeys.CORRECT_ANSWERS, 0)
        val totalQuestions = intent.getIntExtra(com.example.oyun.utils.IntentKeys.TOTAL_QUESTIONS, 0)
        val level = intent.getIntExtra(com.example.oyun.utils.IntentKeys.GAME_OVER_LEVEL, 1)
        val coinsEarned = score / 10 // Puanın %10'u kadar altın

        binding.scoreText.text = "$score"
        binding.tvCoinsEarned.text = "+$coinsEarned Altın"
        binding.correctAnswersText.text = "$correctAnswers"
        binding.totalQuestionsText.text = "$totalQuestions"
        binding.levelText.text = "$level"

        if (savedInstanceState == null) {
            currentCoinsEarned = coinsEarned

            // Stats güncelle 📈
            profileManager.updateStats(totalQuestions, correctAnswers, score)
            
            // Başarımları kontrol et 🏆
            achievementManager.updateGameStats()
            
            // Joker bilgilerini al
            val jokerFiftyFifty = intent.getIntExtra(com.example.oyun.utils.IntentKeys.JOKER_FIFTY_FIFTY, 0)
            val jokerSkip = intent.getIntExtra(com.example.oyun.utils.IntentKeys.JOKER_SKIP, 0)
            val jokerGainLife = intent.getIntExtra(com.example.oyun.utils.IntentKeys.JOKER_GAIN_LIFE, 0)

            saveHighScore(score, correctAnswers, totalQuestions, level)
            
            // Joker, seviye ve altın bilgilerini kaydet
            saveGameProgress(level, jokerFiftyFifty, jokerSkip, jokerGainLife, coinsEarned)
        } else {
            currentCoinsEarned = savedInstanceState.getInt("KEY_COINS_EARNED", coinsEarned)
            isGambled = savedInstanceState.getBoolean("KEY_IS_GAMBLED", false)
            if (isGambled) {
                binding.btnDoubleOrNothing.isEnabled = false
                binding.btnDoubleOrNothing.alpha = 0.5f
                if (currentCoinsEarned > 0) {
                    binding.tvCoinsEarned.text = "+$currentCoinsEarned Altın (KATLANDI! 🔥)"
                    binding.tvCoinsEarned.setTextColor(android.graphics.Color.GREEN)
                } else {
                    binding.tvCoinsEarned.text = "0 Altın (Kaybettin! 💀)"
                    binding.tvCoinsEarned.setTextColor(android.graphics.Color.RED)
                }
            }
        }

        binding.retryButton.setOnClickListener {
            val intent = Intent(this, GameActivity::class.java)
            intent.putExtra(com.example.oyun.utils.IntentKeys.LEVEL, 1)
            intent.putExtra(com.example.oyun.utils.IntentKeys.IS_NEW_GAME, true)  // Tekrar dene = yeni oyun
            startActivity(intent)
            finish()
        }

        binding.mainMenuButton.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        // Giriş Animasyonları 🦾🎭
        val entryAnim = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.slide_up_bounce)
        binding.scoreText.startAnimation(entryAnim)
        binding.tvCoinsEarned.startAnimation(entryAnim)
        binding.retryButton.startAnimation(entryAnim)

        binding.btnDoubleOrNothing.setOnClickListener {
            if (!isGambled && currentCoinsEarned > 0) {
                isGambled = true
                val oldEarnings = currentCoinsEarned
                currentCoinsEarned = gambleManager.playGamble(oldEarnings)
                
                if (currentCoinsEarned > 0) {
                    binding.tvCoinsEarned.text = "+$currentCoinsEarned Altın (KATLANDI! 🔥)"
                    binding.tvCoinsEarned.setTextColor(android.graphics.Color.GREEN)
                    // Zafer Animasyonu! ✨💰
                    binding.tvCoinsEarned.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this, R.anim.reward_reveal))
                    updateVaultCoins(currentCoinsEarned - oldEarnings)
                } else {
                    binding.tvCoinsEarned.text = "0 Altın (Kaybettin! 💀)"
                    binding.tvCoinsEarned.setTextColor(android.graphics.Color.RED)
                    // Hüsran Animasyonu! ❌🧠
                    binding.tvCoinsEarned.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this, R.anim.shake))
                    updateVaultCoins(-oldEarnings)
                }
                binding.btnDoubleOrNothing.isEnabled = false
                binding.btnDoubleOrNothing.alpha = 0.5f
            }
        }
    }

    private fun updateVaultCoins(diff: Int) {
        if (diff > 0) {
            profileManager.addCoins(diff)
        } else if (diff < 0) {
            profileManager.spendCoins(-diff)
        }
    }

    private fun saveHighScore(score: Int, correctAnswers: Int, totalQuestions: Int, level: Int) {
        val activeUser = profileManager.getActiveUserDisplayName()
        lifecycleScope.launch {
            try {
                val highScore = HighScore(
                    userName = activeUser,
                    score = score,
                    correctAnswers = correctAnswers,
                    totalQuestions = totalQuestions,
                    level = level,
                    timestamp = System.currentTimeMillis()
                )
                highScoreDao.insert(highScore)

                // İnternet varsa pending skorları Firebase'e senkron etmeyi dene
                if (com.example.oyun.utils.NetworkUtils.isNetworkAvailable(this@GameOverActivity)) {
                    try {
                        firebaseSyncService.syncUnsyncedScores()
                    } catch (e: Exception) {
                        android.util.Log.e("GameOver", "Firebase sync failed", e)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("GameOver", "Error saving high score", e)
                android.widget.Toast.makeText(this@GameOverActivity, "Skor kaydedilemedi", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun saveGameProgress(level: Int, jokerFiftyFifty: Int, jokerSkip: Int, jokerGainLife: Int, coinsEarned: Int) {
        // Altınları ekle 💰
        profileManager.addCoins(coinsEarned)
        
        // Seviye ilerlemesini kaydet 📈
        profileManager.updateCurrentLevel(level)
        
        // Kalan joker sayılarını senkronize et 🃏
        profileManager.setJokerCount(JokerType.FIFTY_FIFTY, jokerFiftyFifty)
        profileManager.setJokerCount(JokerType.SKIP, jokerSkip)
        profileManager.setJokerCount(JokerType.GAIN_LIFE, jokerGainLife)
    }

    private fun setupBannerAd() {
        binding.adContainer.removeAllViews()
        bannerAdView?.destroy()
        bannerAdView = adManager.createBannerAdView()?.also { adView ->
            binding.adContainer.addView(adView)
        }
    }

    override fun onDestroy() {
        bannerAdView?.destroy()
        bannerAdView = null
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("KEY_COINS_EARNED", currentCoinsEarned)
        outState.putBoolean("KEY_IS_GAMBLED", isGambled)
    }
}
