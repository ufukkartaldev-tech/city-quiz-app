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
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class GameOverActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGameOverBinding

    @Inject
    lateinit var highScoreDao: HighScoreDao

    @Inject
    lateinit var prefs: SharedPreferences

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var firebaseSyncService: FirebaseSyncService

    @Inject
    lateinit var gambleManager: GambleManager

    private var currentCoinsEarned = 0
    private var isGambled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityGameOverBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val score = intent.getIntExtra("score", 0)
        val correctAnswers = intent.getIntExtra("correct_answers", 0)
        val totalQuestions = intent.getIntExtra("total_questions", 0)
        val level = intent.getIntExtra("level", 1)
        val gameWon = intent.getBooleanExtra("game_won", false)
        
        // Joker bilgilerini al
        val jokerFiftyFifty = intent.getIntExtra("joker_fiftyfifty", 0)
        val jokerSkip = intent.getIntExtra("joker_skip", 0)
        val jokerGainLife = intent.getIntExtra("joker_gainlife", 0)

        val accuracy = if (totalQuestions > 0) (correctAnswers * 100) / totalQuestions else 0
        val coinsEarned = score / 10 // Puanın %10'u kadar altın

        binding.scoreText.text = "$score"
        binding.tvCoinsEarned.text = "+$coinsEarned Altın"
        binding.correctAnswersText.text = "$correctAnswers"
        binding.totalQuestionsText.text = "$totalQuestions"
        binding.levelText.text = "$level"
        
        saveHighScore(score, correctAnswers, totalQuestions, level)
        
        // Joker, seviye ve altın bilgilerini kaydet
        saveGameProgress(level, jokerFiftyFifty, jokerSkip, jokerGainLife, coinsEarned)

        binding.retryButton.setOnClickListener {
            val intent = Intent(this, GameActivity::class.java)
            intent.putExtra("LEVEL", 1)
            intent.putExtra("IS_NEW_GAME", true)  // Tekrar dene = yeni oyun
            startActivity(intent)
            finish()
        }

        binding.mainMenuButton.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        currentCoinsEarned = coinsEarned

        binding.btnDoubleOrNothing.setOnClickListener {
            if (!isGambled && currentCoinsEarned > 0) {
                isGambled = true
                val oldEarnings = currentCoinsEarned
                currentCoinsEarned = gambleManager.playGamble(oldEarnings)
                
                if (currentCoinsEarned > 0) {
                    binding.tvCoinsEarned.text = "+$currentCoinsEarned Altın (KATLANDI! 🔥)"
                    binding.tvCoinsEarned.setTextColor(android.graphics.Color.GREEN)
                    // Prefs güncellemesi (farkı ekle)
                    updateVaultCoins(currentCoinsEarned - oldEarnings)
                } else {
                    binding.tvCoinsEarned.text = "0 Altın (Kaybettin! 💀)"
                    binding.tvCoinsEarned.setTextColor(android.graphics.Color.RED)
                    // Prefs güncellemesi (kazanılanı geri al)
                    updateVaultCoins(-oldEarnings)
                }
                binding.btnDoubleOrNothing.isEnabled = false
                binding.btnDoubleOrNothing.alpha = 0.5f
            }
        }
    }

    private fun updateVaultCoins(diff: Int) {
        val activeUser = authRepository.getActiveUser()
        val currentTotal = prefs.getInt("profile_${activeUser}_coins", 0)
        prefs.edit().putInt("profile_${activeUser}_coins", currentTotal + diff).apply()
    }


    private fun saveHighScore(score: Int, correctAnswers: Int, totalQuestions: Int, level: Int) {
        val activeUser = authRepository.getUserDisplayName()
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
                        // Sessizce başarısız ol, offline mode devam eder
                    }
                } else {
                    android.util.Log.d("GameOver", "No internet connection, sync will happen later")
                }
            } catch (e: Exception) {
                android.util.Log.e("GameOver", "Error saving high score", e)
                android.widget.Toast.makeText(
                    this@GameOverActivity,
                    "Skor kaydedilemedi",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    
    
    /**
     * Oyun bittiğinde joker ve seviye bilgilerini kaydeder
     * Oyun sonu olduğu için skor, can ve ilerleme sıfırlanır
     */
    private fun saveGameProgress(level: Int, jokerFiftyFifty: Int, jokerSkip: Int, jokerGainLife: Int, coinsEarned: Int) {
        val activeUser = authRepository.getUserDisplayName()
        
        val currentCoins = prefs.getInt("profile_${activeUser}_coins", 0)

        prefs.edit().apply {
            // Skor ve can sıfırlanır ama ALTINLAR KALIR ve artar
            putInt("profile_${activeUser}_score", 0)
            putInt("profile_${activeUser}_lives", 3)
            putInt("profile_${activeUser}_questions_answered", 0)
            
            // Kazanılan altınları ekle
            putInt("profile_${activeUser}_coins", currentCoins + coinsEarned)
            
            // Seviye ilerlemesini kaydet
            putInt("profile_${activeUser}_current_level", level)
            
            // Joker sayılarını kaydet (Oyun içinde tüketilenler hariç kalanlar)
            putInt("profile_${activeUser}_joker_fiftyfifty_count", jokerFiftyFifty)
            putInt("profile_${activeUser}_joker_skip_count", jokerSkip)
            putInt("profile_${activeUser}_joker_gainlife_count", jokerGainLife)
            
            apply()
        }
    }
}
