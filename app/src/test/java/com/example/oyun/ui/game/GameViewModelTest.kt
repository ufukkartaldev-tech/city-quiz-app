package com.example.oyun.ui.game

import android.content.SharedPreferences
import com.example.oyun.data.Question
import com.example.oyun.data.QuestionRepository
import com.example.oyun.managers.AchievementManager
import com.example.oyun.managers.DailyTaskManager
import com.example.oyun.managers.SoundManager
import io.mockk.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class GameViewModelTest {

    private lateinit var viewModel: GameViewModel
    private lateinit var mockRepository: QuestionRepository
    private lateinit var mockAchievementManager: AchievementManager
    private lateinit var mockDailyTaskManager: DailyTaskManager
    private lateinit var mockSoundManager: SoundManager
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor

    private val testUser = "PlayerOne"

    @Before
    fun setup() {
        mockRepository = mockk(relaxed = true)
        mockAchievementManager = mockk(relaxed = true)
        mockDailyTaskManager = mockk(relaxed = true)
        mockSoundManager = mockk(relaxed = true)
        mockPrefs = mockk(relaxed = true)
        mockEditor = mockk(relaxed = true)

        every { mockPrefs.edit() } returns mockEditor
        every { mockEditor.putInt(any(), any()) } returns mockEditor
        every { mockEditor.apply() } just Runs
        every { mockPrefs.getString("last_active_user", "Misafir") } returns testUser

        viewModel = GameViewModel(
            mockRepository,
            mockAchievementManager,
            mockDailyTaskManager,
            mockSoundManager,
            mockPrefs
        )
    }

    @Test
    fun `startGame should initialize state correctly for new game`() {
        // When
        viewModel.startGame(1, isNewGame = true)

        // Then
        val state = viewModel.uiState.value
        assertEquals(1, state.currentLevel)
        assertEquals(0, state.score)
        assertEquals(5, state.lives)
        assertEquals(0, state.questionsAnsweredInLevel)
        verify { mockRepository.loadQuestionsForLevel(1) }
    }

    @Test
    fun `handleAnswer should increase score and streak if correct`() {
        // Given
        viewModel.startGame(1)
        val initialScore = viewModel.uiState.value.score

        // When
        viewModel.handleAnswer(isCorrect = true)

        // Then
        val state = viewModel.uiState.value
        assertEquals(initialScore + 10, state.score)
        assertEquals(1, state.questionsAnsweredInLevel)
        verify { mockSoundManager.playCorrectAnswer() }
        verify { mockDailyTaskManager.onCorrectAnswer() }
    }

    @Test
    fun `handleAnswer should decrease lives and reset streak if incorrect`() {
        // Given
        viewModel.startGame(1)
        val initialLives = viewModel.uiState.value.lives

        // When
        viewModel.handleAnswer(isCorrect = false)

        // Then
        val state = viewModel.uiState.value
        assertEquals(initialLives - 1, state.lives)
        verify { mockSoundManager.playWrongAnswer() }
    }

    @Test
    fun `handleAnswer should trigger game over when lives reach 0`() {
        // Given
        viewModel.startGame(1)
        // Simulate losing all lives
        repeat(5) { viewModel.handleAnswer(isCorrect = false) }

        // Then
        val state = viewModel.uiState.value
        assertEquals(0, state.lives)
        assertNotNull(viewModel.gameOverEvent.value)
        verify(atLeast = 1) { mockSoundManager.playGameOver() }
    }

    @Test
    fun `useSkipJoker should skip question and consume joker`() {
        // Given
        every { mockPrefs.getInt("profile_${testUser}_joker_skip_count", 0) } returns 1
        viewModel.startGame(1)
        
        // When
        viewModel.useSkipJoker()

        // Then
        val state = viewModel.uiState.value
        assertEquals(0, state.jokerInventory.skip)
        assertEquals(1, state.questionsAnsweredInLevel)
        verify { mockSoundManager.playJokerUse() }
    }

    @Test
    fun `handleAnswer should trigger level up when 10 questions answered`() {
        // Given
        viewModel.startGame(1)
        every { mockRepository.hasQuestionsForLevel(2) } returns true
        
        // When
        repeat(10) { viewModel.handleAnswer(isCorrect = true) }

        // Then
        val state = viewModel.uiState.value
        assertEquals(2, state.currentLevel)
        assertEquals(0, state.questionsAnsweredInLevel)
        verify { mockSoundManager.playLevelUp() }
        assertNotNull(viewModel.levelUpEvent.value)
    }

    @Test
    fun `useFiftyFiftyJoker should not work if inventory empty`() {
        // Given
        every { mockPrefs.getInt("profile_${testUser}_joker_fiftyfifty_count", 0) } returns 0
        viewModel.startGame(1)

        // When
        viewModel.useFiftyFiftyJoker()

        // Then
        val state = viewModel.uiState.value
        assertEquals(0, state.jokerInventory.fiftyFifty)
        verify(exactly = 0) { mockSoundManager.playJokerUse() }
    }
}
