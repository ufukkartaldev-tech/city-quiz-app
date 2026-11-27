package com.example.oyun.ui.game

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.oyun.data.Question
import com.example.oyun.data.QuestionRepository
import com.example.oyun.managers.AchievementManager
import com.example.oyun.managers.DailyTaskManager
import com.example.oyun.managers.SoundManager
import com.example.oyun.managers.ComboManager
import com.example.oyun.ui.main.ProfileManager
import com.example.oyun.ui.main.JokerType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GameUiState(
    val currentQuestion: Question? = null,
    val score: Int = 0,
    val lives: Int = 5,
    val currentLevel: Int = 1,
    val questionsAnsweredInLevel: Int = 0,
    val totalQuestionsAnsweredGame: Int = 0,
    val correctAnswersCount: Int = 0,
    val jokerInventory: JokerInventory = JokerInventory(0, 0, 0),
    val isLoading: Boolean = false,
    val isAnswered: Boolean = false
)

data class JokerInventory(val fiftyFifty: Int, val skip: Int, val gainLife: Int)

@HiltViewModel
class GameViewModel @Inject constructor(
    private val repository: QuestionRepository,
    private val achievementManager: AchievementManager,
    private val dailyTaskManager: DailyTaskManager,
    private val soundManager: SoundManager,
    private val comboManager: ComboManager, 
    private val profileManager: ProfileManager,
    private val prefs: SharedPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _gameOverEvent = MutableStateFlow<Event<Unit>?>(null)
    val gameOverEvent: StateFlow<Event<Unit>?> = _gameOverEvent.asStateFlow()

    private val _levelUpEvent = MutableStateFlow<Event<Int>?>(null)
    val levelUpEvent: StateFlow<Event<Int>?> = _levelUpEvent.asStateFlow()

    private var correctAnswerStreak = 0
    private var usedJokersInThisLevel = false
    private val questionsPerLevel = 10
    private val maxLives = 5
    private var activeUser: String = "Misafir"
    private var currentCategory: String? = null
    private var transitionJob: Job? = null

    fun startGame(startLevel: Int, isNewGame: Boolean = true, category: String? = null) {
        activeUser = profileManager.getActiveUserDisplayName()
        currentCategory = category
        
        val counts = profileManager.getJokerCounts()
        val initialJokers = JokerInventory(counts.fiftyFifty, counts.skip, counts.gainLife)
        
        val initialScore = if (isNewGame) 0 else prefs.getInt(ProfileManager.keyScore(activeUser), 0)
        val initialLives = if (isNewGame) 5 else prefs.getInt(ProfileManager.keyLives(activeUser), 5)
        val initialQuestionsAnswered = if (isNewGame) 0 else prefs.getInt(ProfileManager.keyQuestionsAnswered(activeUser), 0)
        val initialTotalQuestionsAnsweredGame = if (isNewGame) 0 else prefs.getInt(ProfileManager.keyTotalQuestionsAnswered(activeUser), 0)
        val initialCorrectAnswersCount = if (isNewGame) 0 else prefs.getInt(ProfileManager.keyCorrectAnswers(activeUser), 0)
        
        correctAnswerStreak = 0
        usedJokersInThisLevel = false

        _uiState.update {
            it.copy(
                currentLevel = startLevel,
                score = initialScore,
                lives = initialLives,
                questionsAnsweredInLevel = initialQuestionsAnswered,
                totalQuestionsAnsweredGame = initialTotalQuestionsAnsweredGame,
                correctAnswersCount = initialCorrectAnswersCount,
                jokerInventory = initialJokers,
                isLoading = true
            )
        }
        
        if (isNewGame) {
            prefs.edit().putInt(ProfileManager.keyLevel(activeUser), startLevel).apply()
            saveGameState()
        }

        transitionJob?.cancel()
        transitionJob = viewModelScope.launch {
            repository.loadQuestionsForLevel(startLevel, category)
            _uiState.update { it.copy(isLoading = false) }
            loadNextQuestionInternal()
        }
    }

    fun loadNextQuestion() {
        transitionJob?.cancel()
        transitionJob = viewModelScope.launch {
            loadNextQuestionInternal()
        }
    }

    private suspend fun loadNextQuestionInternal() {
        val nextQuestion = repository.getNextQuestion()
        if (nextQuestion != null) {
            _uiState.update { it.copy(currentQuestion = nextQuestion, isAnswered = false) }
        } else {
            if (_uiState.value.lives > 0) {
                val nextLevel = _uiState.value.currentLevel + 1
                if (repository.hasQuestionsForLevel(nextLevel, currentCategory)) {
                    performLevelUp(nextLevel)
                } else {
                    soundManager.playGameOver()
                    _gameOverEvent.value = Event(Unit)
                }
            } else {
                soundManager.playGameOver()
                _gameOverEvent.value = Event(Unit)
            }
        }
    }

    fun handleAnswer(isCorrect: Boolean, timeSpentSec: Int = 10) {
        if (_uiState.value.isAnswered) return
        _uiState.update { it.copy(isAnswered = true) }

        var newScore = _uiState.value.score
        var newLives = _uiState.value.lives
        var newQuestionsAnswered = _uiState.value.questionsAnsweredInLevel
        var newTotalQuestionsAnsweredGame = _uiState.value.totalQuestionsAnsweredGame + 1
        var newCorrectAnswersCount = _uiState.value.correctAnswersCount

        if (isCorrect) {
            soundManager.playCorrectAnswer()
            correctAnswerStreak++
            val addedScore = comboManager.calculateScore(10, correctAnswerStreak, timeSpentSec)
            newScore += addedScore
            newQuestionsAnswered++
            newCorrectAnswersCount++
            achievementManager.checkStreakAchievement(correctAnswerStreak)
            dailyTaskManager.onCorrectAnswer()
        } else {
            soundManager.playWrongAnswer()
            newLives -= 1
            correctAnswerStreak = 0
        }

        _uiState.update {
            it.copy(
                score = newScore,
                lives = newLives,
                questionsAnsweredInLevel = newQuestionsAnswered,
                totalQuestionsAnsweredGame = newTotalQuestionsAnsweredGame,
                correctAnswersCount = newCorrectAnswersCount
            )
        }
        
        saveGameState()

        if (newLives <= 0) {
            soundManager.playGameOver()
            _gameOverEvent.value = Event(Unit)
        } else {
            transitionJob?.cancel()
            transitionJob = viewModelScope.launch {
                checkAndPerformLevelUp()
            }
        }
    }

    private suspend fun checkAndPerformLevelUp(): Boolean {
        if (_uiState.value.questionsAnsweredInLevel >= questionsPerLevel) {
            val nextLevel = _uiState.value.currentLevel + 1
            if (repository.hasQuestionsForLevel(nextLevel, currentCategory)) {
                performLevelUp(nextLevel)
                return true
            } else {
                soundManager.playGameOver()
                _gameOverEvent.value = Event(Unit)
            }
        }
        return false
    }

    private suspend fun performLevelUp(newLevel: Int) {
        _uiState.update { it.copy(isLoading = true) }
        soundManager.playLevelUp()
        achievementManager.checkLevelCompletedNoJokers(!usedJokersInThisLevel)
        achievementManager.checkFirstLevel()
        repository.loadQuestionsForLevel(newLevel, currentCategory)
        usedJokersInThisLevel = false

        _uiState.update {
            it.copy(
                currentLevel = newLevel,
                questionsAnsweredInLevel = 0,
                isLoading = false
            )
        }
        
        prefs.edit().putInt(ProfileManager.keyLevel(activeUser), newLevel).apply()
        saveGameState()
        _levelUpEvent.value = Event(newLevel)
    }

    fun useFiftyFiftyJoker() {
        if (profileManager.useJoker(JokerType.FIFTY_FIFTY)) {
            soundManager.playJokerUse()
            val currentJokers = _uiState.value.jokerInventory
            _uiState.update { it.copy(jokerInventory = currentJokers.copy(fiftyFifty = currentJokers.fiftyFifty - 1)) }
            usedJokersInThisLevel = true
        }
    }

    fun useSkipJoker() {
        if (profileManager.useJoker(JokerType.SKIP)) {
            soundManager.playJokerUse()
            val currentJokers = _uiState.value.jokerInventory
            _uiState.update {
                it.copy(
                    jokerInventory = currentJokers.copy(skip = currentJokers.skip - 1),
                    questionsAnsweredInLevel = it.questionsAnsweredInLevel + 1,
                    isAnswered = true
                )
            }
            usedJokersInThisLevel = true
            transitionJob?.cancel()
            transitionJob = viewModelScope.launch {
                val leveledUp = checkAndPerformLevelUp()
                if (!leveledUp) {
                    loadNextQuestionInternal()
                }
            }
        }
    }

    fun useGainLifeJoker() {
        if (profileManager.useJoker(JokerType.GAIN_LIFE)) {
            soundManager.playJokerUse()
            val currentJokers = _uiState.value.jokerInventory
            _uiState.update { it.copy(jokerInventory = currentJokers.copy(gainLife = currentJokers.gainLife - 1)) }
            usedJokersInThisLevel = true
        }
    }

    fun returnGainLifeJoker() {
        profileManager.addJoker(JokerType.GAIN_LIFE, 1)
        _uiState.update { it.copy(jokerInventory = it.jokerInventory.copy(gainLife = it.jokerInventory.gainLife + 1)) }
    }

    fun addLife() {
        soundManager.playLevelUp()
        _uiState.update { it.copy(lives = (it.lives + 1).coerceAtMost(maxLives)) }
        saveGameState()
    }

    private fun saveGameState() {
        val state = _uiState.value
        prefs.edit().apply {
            putInt(ProfileManager.keyScore(activeUser), state.score)
            putInt(ProfileManager.keyLives(activeUser), state.lives)
            putInt(ProfileManager.keyQuestionsAnswered(activeUser), state.questionsAnsweredInLevel)
            putInt(ProfileManager.keyTotalQuestionsAnswered(activeUser), state.totalQuestionsAnsweredGame)
            putInt(ProfileManager.keyCorrectAnswers(activeUser), state.correctAnswersCount)
            apply()
        }
    }

    class Event<out T>(private val content: T) {
        private var hasBeenHandled = false
        fun getContentIfNotHandled(): T? = if (hasBeenHandled) null else {
            hasBeenHandled = true
            content
        }
    }
}
