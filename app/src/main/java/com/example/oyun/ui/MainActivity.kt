package com.example.oyun.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import com.example.oyun.R
import com.example.oyun.data.QuestionManager
import com.example.oyun.data.remote.AuthRepository
import com.example.oyun.databinding.ActivityMainBinding
import com.example.oyun.managers.AdManager
import com.example.oyun.ui.main.ConsentManager
import com.example.oyun.ui.main.ProfileManager
import com.example.oyun.ui.main.RewardedAdHandler
import com.example.oyun.utils.setSafeOnClickListener
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var consentManager: ConsentManager
    @Inject
    lateinit var profileManager: ProfileManager
    private lateinit var rewardedAdHandler: RewardedAdHandler

    @Inject
    lateinit var questionManager: QuestionManager
    @Inject
    lateinit var authRepository: AuthRepository
    @Inject
    lateinit var adManager: AdManager
    @Inject
    lateinit var musicManager: com.example.oyun.managers.MusicManager
    private var bannerAdView: com.google.android.gms.ads.AdView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // Dark mode ve dil ayarlarını yükle
        loadDarkModePreference()
        loadLanguagePreference()
        
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initializeManagers()
        requestUserConsent()
    }

    private fun loadDarkModePreference() {
        val prefs = getSharedPreferences("quiz_prefs", MODE_PRIVATE)
        val isDarkMode = prefs.getBoolean("dark_mode", false)
        
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }

    private fun loadLanguagePreference() {
        val prefs = getSharedPreferences("quiz_prefs", MODE_PRIVATE)
        val language = prefs.getString("app_language", "tr") ?: "tr"
        
        val localeList = LocaleListCompat.forLanguageTags(language)
        AppCompatDelegate.setApplicationLocales(localeList)
    }

    private fun initializeManagers() {
        rewardedAdHandler = RewardedAdHandler(
            activity = this,
            adManager = adManager,
            profileManager = profileManager,
            onRewardGranted = {
                // Joker sayıları güncellendi, gerekirse UI'ı yenile
            }
        )

        consentManager = ConsentManager(
            activity = this,
            onConsentComplete = {
                adManager.initializeAds()
                setupUI()
            }
        )
    }

    private fun requestUserConsent() {
        consentManager.requestConsent()
    }

    override fun onResume() {
        super.onResume()
        musicManager.playMenuMusic()
        updateWelcomeMessage()
        setupContinueButton()  // Devam Et butonu durumunu güncelle
    }

    override fun onPause() {
        super.onPause()
        musicManager.pauseMusic()
    }

    private fun setupUI() {
        updateWelcomeMessage()
        setupNavigationButtons()
        setupBannerAd()
        playEntryAnimations()
        Log.d(TAG, "Uygulama başlatıldı.")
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

    private fun playEntryAnimations() {
        // Ana menü kartlarını sırayla sahneye alıyoruz 🎭🎬
        val anim = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.slide_up_bounce)
        
        val cards = listOf(
            binding.profileStatsContainer,
            binding.startButton,
            binding.continueButton,
            binding.shopCard,
            binding.levelSelectCard,
            binding.highScoresCard,
            binding.jokerModeCard,
            binding.multiplayerButton,
            binding.luckyWheelCard
        )
        
        cards.forEachIndexed { index, view ->
            view.visibility = android.view.View.INVISIBLE
            lifecycleScope.launch {
                delay(index * 100L)
                view.visibility = android.view.View.VISIBLE
                view.startAnimation(anim)
            }
        }
    }

    private fun updateWelcomeMessage() {
        val userName = profileManager.getActiveUserDisplayName()
        val currentLevel = profileManager.getCurrentLevel()
        val currentCoins = profileManager.getCoins()
        
        binding.welcomeText.text = getString(R.string.welcome_user, userName)
        binding.tvUserLevel.text = "Level $currentLevel"
        binding.tvCoinBalance.text = currentCoins.toString()
    }

    private fun setupNavigationButtons() {
        // Yeni Oyun butonu
        binding.startButton.setSafeOnClickListener {
            startActivity(Intent(this, com.example.oyun.ui.category.CategorySelectionActivity::class.java))
        }

        // Devam Et butonu - Kayıtlı oyun kontrolü
        setupContinueButton()

        // Kart tıklamaları
        binding.jokerModeCard.setSafeOnClickListener {
            startActivity(Intent(this, JokerModeActivity::class.java))
        }

        binding.levelSelectCard.setSafeOnClickListener {
            startActivity(Intent(this, LevelSelectionActivity::class.java))
        }

        binding.highScoresCard.setSafeOnClickListener {
            startActivity(Intent(this, LeaderboardActivity::class.java))
        }

        binding.settingsButtonAnchor.setSafeOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        binding.achievementsCard.setSafeOnClickListener {
            startActivity(Intent(this, AchievementsActivity::class.java))
        }

        binding.dailyTasksCard.setSafeOnClickListener {
            startActivity(Intent(this, DailyTasksActivity::class.java))
        }

        binding.multiplayerButton.setSafeOnClickListener {
            startActivity(Intent(this, MultiplayerMenuActivity::class.java))
        }

        binding.watchAdCard.setSafeOnClickListener {
            rewardedAdHandler.showRewardedAdDialog()
        }

        binding.friendsCard.setSafeOnClickListener {
            startActivity(Intent(this, com.example.oyun.ui.friends.FriendsActivity::class.java))
        }
        
        binding.luckyWheelCard.setSafeOnClickListener {
            startActivity(Intent(this, LuckyWheelActivity::class.java))
        }

        binding.coinDisplayCard.setSafeOnClickListener {
            startActivity(Intent(this, ShopActivity::class.java))
        }

        binding.shopCard.setSafeOnClickListener {
            startActivity(Intent(this, ShopActivity::class.java))
        }

        binding.profileStatsContainer.setSafeOnClickListener {
            startActivity(Intent(this, StatsActivity::class.java))
        }
    }
    
    /**
     * Devam Et butonunu kayıtlı oyun durumuna göre ayarlar
     */
    private fun setupContinueButton() {
        val currentLevel = profileManager.getCurrentLevel()
        val prefs = getSharedPreferences("quiz_prefs", MODE_PRIVATE)
        val score = prefs.getInt("profile_${profileManager.getActiveUserDisplayName()}_score", 0)
        val lives = prefs.getInt("profile_${profileManager.getActiveUserDisplayName()}_lives", 3)
        
        // Kayıtlı oyun var mı kontrol et
        val hasSavedGame = currentLevel > 1 || score > 0 || lives != 3
        
        if (hasSavedGame) {
            // Kayıtlı oyun var - Butonu aktif et
            binding.continueButton.isEnabled = true
            binding.continueButton.alpha = 1.0f
            binding.continueButton.setSafeOnClickListener {
                navigateToGame(level = currentLevel, isNewGame = false)
            }
        } else {
            // Kayıtlı oyun yok - Butonu pasif et
            binding.continueButton.isEnabled = false
            binding.continueButton.alpha = 0.5f
            binding.continueButton.setOnClickListener {
                android.widget.Toast.makeText(
                    this,
                    "Kayıtlı oyun bulunamadı. Önce yeni oyun başlatın.",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun navigateToGame(level: Int, isNewGame: Boolean) {
        val intent = Intent(this, GameActivity::class.java).apply {
            putExtra("LEVEL", level)
            putExtra("IS_NEW_GAME", isNewGame)
        }
        startActivity(intent)
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}