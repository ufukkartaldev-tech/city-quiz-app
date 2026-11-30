package com.example.oyun.ui.game

import android.content.SharedPreferences
import com.example.oyun.data.Question
import com.example.oyun.data.QuestionRepository
import com.example.oyun.managers.AchievementManager
import com.example.oyun.managers.ComboManager
import com.example.oyun.managers.DailyTaskManager
import com.example.oyun.managers.SoundManager
import com.example.oyun.ui.main.ProfileManager
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var viewModel: GameViewModel
    private lateinit var mockRepository: QuestionRepository
    private lateinit var mockAchievementManager: AchievementManager
    private lateinit var mockDailyTaskManager: DailyTaskManager
    private lateinit var mockSoundManager: SoundManager
    private lateinit var mockComboManager: ComboManager
    private lateinit var mockProfileManager: ProfileManager
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor

    private val testUser = "PlayerOne"

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        mockRepository = mockk(relaxed = true)
        mockAchievementManager = mockk(relaxed = true)
        mockDailyTaskManager = mockk(relaxed = true)
        mockSoundManager = mockk(relaxed = true)
        mockComboManager = mockk(relaxed = true)
        mockProfileManager = mockk(relaxed = true)
        mockPrefs = mockk(relaxed = true)
        mockEditor = mockk(relaxed = true)

        every { mockProfileManager.getActiveUserDisplayName() } returns testUser
        every { mockProfileManager.getJokerCounts() } returns com.example.oyun.ui.main.ProfileManager.JokerCounts(3, 3, 3)
        every { mockProfileManager.useJoker(any()) } returns true
        every { mockComboManager.calculateScore(any(), any(), any()) } returns 10

        every { mockPrefs.edit() } returns mockEditor
        every { mockEditor.putInt(any(), any()) } returns mockEditor
        every { mockEditor.apply() } just Runs
        every { mockPrefs.getString("last_active_user", "Misafir") } returns testUser

        viewModel = GameViewModel(
            mockRepository,
            mockAchievementManager,
            mockDailyTaskManager,
            mockSoundManager,
            mockComboManager,
            mockProfileManager,
            mockPrefs
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `startGame should initialize state correctly for new game`() {
        viewModel.startGame(1, isNewGame = true)
        val state = viewModel.uiState.value
        assertEquals(1, state.currentLevel)
        assertEquals(0, state.score)
        assertEquals(5, state.lives)
        coVerify { mockRepository.loadQuestionsForLevel(1) }
    }

    @Test
    fun `handleAnswer correct should use comboManager for scoring`() {
        // Given
        val baseScore = 10
        val streak = 1
        val timeSpent = 5
        val expectedFinalScore = 60 // (10 + 50) * 1.0 = 60
        
        every { mockComboManager.calculateScore(baseScore, streak, timeSpent) } returns expectedFinalScore
        viewModel.startGame(1)

        // When
        viewModel.handleAnswer(isCorrect = true, timeSpentSec = timeSpent)

        // Then
        assertEquals(expectedFinalScore, viewModel.uiState.value.score)
        verify { mockComboManager.calculateScore(baseScore, streak, timeSpent) }
        verify { mockDailyTaskManager.onCorrectAnswer() }
    }

    @Test
    fun `handleAnswer incorrect should decrease lives and reset streak`() {
        viewModel.startGame(1)
        val initialLives = viewModel.uiState.value.lives

        // When
        viewModel.handleAnswer(isCorrect = false, timeSpentSec = 10)

        // Then
        assertEquals(initialLives - 1, viewModel.uiState.value.lives)
        verify { mockSoundManager.playWrongAnswer() }
    }

    @Test
    fun `level up should happen after 10 correct answers`() = runTest {
        viewModel.startGame(1)
        coEvery { mockRepository.hasQuestionsForLevel(2, any()) } returns true
        every { mockComboManager.calculateScore(any(), any(), any()) } returns 10

        // When
        repeat(10) {
            viewModel.loadNextQuestion()
            viewModel.handleAnswer(isCorrect = true, timeSpentSec = 10)
        }

        // Then
        assertEquals(2, viewModel.uiState.value.currentLevel)
        assertEquals(GameEvent.LevelUp(2), viewModel.events.first())
    }

    @Test
    fun `joker skip should increment progress`() {
        viewModel.startGame(1)
        viewModel.useSkipJoker()

        assertEquals(1, viewModel.uiState.value.questionsAnsweredInLevel)
    }

    @Test
    fun `correctAnswersCount should reflect actual correct answers separately from combo bonus score`() {
        every { mockComboManager.calculateScore(10, 1, 5) } returns 60
        every { mockComboManager.calculateScore(10, 2, 5) } returns 80

        viewModel.startGame(1, isNewGame = true)
        viewModel.handleAnswer(isCorrect = true, timeSpentSec = 5)
        viewModel.loadNextQuestion()
        viewModel.handleAnswer(isCorrect = true, timeSpentSec = 5)
        viewModel.loadNextQuestion()
        viewModel.handleAnswer(isCorrect = false, timeSpentSec = 10)
        viewModel.loadNextQuestion()
        viewModel.useSkipJoker()

        val state = viewModel.uiState.value
        assertEquals(140, state.score)
        assertEquals(2, state.correctAnswersCount)
        assertNotEquals(state.score / 10, state.correctAnswersCount)
    }

    @Test
    fun `skip joker on non-last question should advance exactly one question`() {
        val q1 = Question(questionText = "Q1", options = listOf("A", "B", "C", "D"), correctAnswerIndex = 0)
        val q2 = Question(questionText = "Q2", options = listOf("A", "B", "C", "D"), correctAnswerIndex = 1)
        every { mockRepository.getNextQuestion() } returnsMany listOf(q1, q2)

        viewModel.startGame(1, isNewGame = true)
        assertEquals("Q1", viewModel.uiState.value.currentQuestion?.questionText)

        viewModel.useSkipJoker()

        assertEquals(1, viewModel.uiState.value.currentLevel)
        assertEquals(1, viewModel.uiState.value.questionsAnsweredInLevel)
        assertEquals("Q2", viewModel.uiState.value.currentQuestion?.questionText)
        verify(exactly = 2) { mockRepository.getNextQuestion() }
    }

    @Test
    fun `skip joker on last question should level up without skipping first question of next level`() = runTest {
        val level1Q = Question(questionText = "L1_Q10", options = listOf("A", "B", "C", "D"), correctAnswerIndex = 0)
        val level2Q1 = Question(questionText = "L2_Q1", options = listOf("A", "B", "C", "D"), correctAnswerIndex = 1)
        coEvery { mockRepository.hasQuestionsForLevel(2, any()) } returns true
        every { mockRepository.getNextQuestion() } returnsMany listOf(
            level1Q, level1Q, level1Q, level1Q, level1Q,
            level1Q, level1Q, level1Q, level1Q, level1Q,
            level2Q1
        )

        viewModel.startGame(1, isNewGame = true)
        repeat(9) {
            viewModel.handleAnswer(isCorrect = true, timeSpentSec = 5)
            viewModel.loadNextQuestion()
        }
        assertEquals(9, viewModel.uiState.value.questionsAnsweredInLevel)

        // Use skip joker on the 10th question
        viewModel.useSkipJoker()

        assertEquals(2, viewModel.uiState.value.currentLevel)
        assertEquals(0, viewModel.uiState.value.questionsAnsweredInLevel)
        assertEquals(GameEvent.LevelUp(2), viewModel.events.first())

        // Simulate GameActivity claiming level-up reward and loading next question
        viewModel.loadNextQuestion()
        assertEquals("L2_Q1", viewModel.uiState.value.currentQuestion?.questionText)
    }
}
