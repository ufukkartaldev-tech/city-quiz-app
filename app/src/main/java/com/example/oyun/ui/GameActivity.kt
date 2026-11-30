package com.example.oyun.ui

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.oyun.data.Question
import com.example.oyun.data.QuestionManager
import com.example.oyun.databinding.ActivityGameBinding
import com.example.oyun.ui.game.GameViewModel
import com.example.oyun.managers.SoundManager
import com.example.oyun.managers.TimeManager
import com.example.oyun.managers.UIManager
import com.example.oyun.ui.game.AnswerHandler
import com.example.oyun.ui.game.GameStateObserver
import com.example.oyun.ui.game.JokerHandler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class GameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGameBinding
    private lateinit var uiManager: UIManager
    private lateinit var timerManager: TimeManager
    private lateinit var answerHandler: AnswerHandler
    private lateinit var jokerHandler: JokerHandler
    private lateinit var gameStateObserver: GameStateObserver

    @Inject
    lateinit var soundManager: SoundManager
    @Inject
    lateinit var prefs: SharedPreferences
    @Inject
    lateinit var questionManager: com.example.oyun.data.QuestionManager
    @Inject
    lateinit var levelRewardManager: com.example.oyun.managers.LevelRewardManager
    @Inject
    lateinit var profileManager: com.example.oyun.ui.main.ProfileManager
    @Inject
    lateinit var adManager: com.example.oyun.managers.AdManager
    private var bannerAdView: com.google.android.gms.ads.AdView? = null

    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initializeManagers()
        setupJokerButtons()
        setupObservers()
        setupBannerAd()

        if (savedInstanceState == null) {
            val startLevel = intent.getIntExtra(com.example.oyun.utils.IntentKeys.LEVEL, 1)
            val isNewGame = intent.getBooleanExtra(com.example.oyun.utils.IntentKeys.IS_NEW_GAME, true)
            val category = intent.getStringExtra(com.example.oyun.utils.IntentKeys.CATEGORY)
            gameViewModel.startGame(startLevel, isNewGame, category)
        }
    }

    private fun initializeManagers() {
        uiManager = UIManager(this, binding)
        timerManager = TimeManager(uiManager)
        
        answerHandler = AnswerHandler(
            gameViewModel = gameViewModel,
            soundManager = soundManager,
            timerManager = timerManager,
            onAnswerProcessed = ::handleAnswerProcessed
        )
        
        jokerHandler = JokerHandler(
            context = this,
            lifecycleOwner = this,
            binding = binding,
            gameViewModel = gameViewModel,
            questionManager = questionManager,
            uiManager = uiManager,
            timerManager = timerManager
        )
    }

    private fun setupObservers() {
        gameStateObserver = GameStateObserver(
            lifecycleOwner = this,
            gameViewModel = gameViewModel,
            uiManager = uiManager,
            timerManager = timerManager,
            maxLives = MAX_LIVES,
            onGameOver = ::navigateToGameOver,
            onLevelUp = ::handleLevelUp,
            onAnswerRequired = ::handleAnswerSelected,
            onTimeUp = ::handleTimeUp
        )
        gameStateObserver.observe()
    }

    private fun setupJokerButtons() {
        binding.jokerFiftyFifty.setOnClickListener {
            jokerHandler.applyFiftyFifty(gameViewModel.uiState.value.currentQuestion)
        }
        
        binding.jokerSkip.setOnClickListener {
            jokerHandler.useSkipJoker {
                // Soru atlandı
            }
        }
        
        binding.jokerGainLife.setOnClickListener {
            jokerHandler.useGainLifeJoker { isCorrect ->
                answerHandler.processAnswer(isCorrect)
            }
        }
    }

    private fun handleAnswerSelected(question: Question, selectedIndex: Int) {
        val isCorrect = selectedIndex == question.correctAnswerIndex
        answerHandler.processAnswer(isCorrect)
    }

    private fun handleTimeUp() {
        answerHandler.processAnswer(false)
    }

    private fun handleAnswerProcessed() {
        lifecycleScope.launch {
            delay(ANSWER_DELAY)
            val state = gameViewModel.uiState.value
            
            // Oyun devam ediyorsa yeni soru yükle
            if (state.lives > 0 && state.questionsAnsweredInLevel < QUESTIONS_PER_LEVEL) {
                gameViewModel.loadNextQuestion()
            }
        }
    }

    private fun handleLevelUp(newLevel: Int) {
        val reward = levelRewardManager.getRewardDetails(newLevel)
        
        uiManager.showLevelUpRitual(newLevel, reward) {
            // Ödül alındıktan sonra yapılacaklar
            reward?.let {
                profileManager.addCoins(it.coins)
                // Grant milestone joker rewards based on the new level.
                when {
                    newLevel % 10 == 0 -> profileManager.addJokerRewards(1, 1, 1)
                    newLevel % 5 == 0 -> profileManager.addJokerRewards(1, 0, 0)
                }
                levelRewardManager.claimReward(newLevel)
            }
            
            lifecycleScope.launch {
                delay(500)
                gameViewModel.loadNextQuestion()
            }
        }
    }

    private fun setupBannerAd() {
        binding.adContainer.removeAllViews()
        bannerAdView?.destroy()
        bannerAdView = adManager.createBannerAdView()?.also { adView ->
            binding.adContainer.addView(adView)
        }
    }

    private fun navigateToGameOver() {
        timerManager.stopTimer()
        val uiState = gameViewModel.uiState.value
        
        val intent = Intent(this, GameOverActivity::class.java).apply {
            putExtra(com.example.oyun.utils.IntentKeys.SCORE, uiState.score)
            putExtra(com.example.oyun.utils.IntentKeys.CORRECT_ANSWERS, uiState.correctAnswersCount)
            putExtra(com.example.oyun.utils.IntentKeys.TOTAL_QUESTIONS, uiState.totalQuestionsAnsweredGame)
            putExtra(com.example.oyun.utils.IntentKeys.GAME_OVER_LEVEL, uiState.currentLevel)
            // Joker bilgilerini de gönder
            putExtra(com.example.oyun.utils.IntentKeys.JOKER_FIFTY_FIFTY, uiState.jokerInventory.fiftyFifty)
            putExtra(com.example.oyun.utils.IntentKeys.JOKER_SKIP, uiState.jokerInventory.skip)
            putExtra(com.example.oyun.utils.IntentKeys.JOKER_GAIN_LIFE, uiState.jokerInventory.gainLife)
        }
        
        adManager.showInterstitialAd(this) {
            startActivity(intent)
            finish()
        }
    }
    
    override fun onDestroy() {
        bannerAdView?.destroy()
        bannerAdView = null
        super.onDestroy()
        timerManager.stopTimer()
    }

    companion object {
        private const val MAX_LIVES = 5
        private const val QUESTIONS_PER_LEVEL = 10
        private const val ANSWER_DELAY = 1000L
        private const val LEVEL_UP_DELAY = 1500L
    }
}
