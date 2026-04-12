package com.example.oyun.ui.category

import com.example.oyun.data.HybridQuestion
import com.example.oyun.data.HybridQuestionRepository
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CategoryViewModelTest {

    private lateinit var viewModel: CategoryViewModel
    private lateinit var mockRepository: HybridQuestionRepository
    private lateinit var mockProfileManager: ProfileManager
    
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        mockRepository = mockk()
        mockProfileManager = mockk(relaxed = true)
        viewModel = CategoryViewModel(mockRepository, mockProfileManager)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadCategories should calculate correct counts and check levels`() = runTest {
        // Given
        val questions = listOf(
            createMockQuestion("İstanbul"), // TR_CITIES
            createMockQuestion("Paris"),    // WORLD_CITIES
        )
        coEvery { mockRepository.getAllQuestions() } returns questions
        every { mockProfileManager.getCurrentLevel() } returns 20 // High level user

        // When
        viewModel.loadCategories()
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val categories = viewModel.categories.value
        val art = categories.find { it.code == "CULTURE_ART" }
        val sports = categories.find { it.code == "SPORTS_GEEK" }

        // Level 20 should unlock standard categories (required 10 and 15)
        assertFalse(art?.isLocked ?: true)
        assertFalse(sports?.isLocked ?: true)
    }

    @Test
    fun `loadCategories should keep premium categories LOCKED if NOT purchased`() = runTest {
        // Given
        coEvery { mockRepository.getAllQuestions() } returns emptyList()
        every { mockProfileManager.isPackUnlocked("PREMIUM_PACK") } returns false

        // When
        viewModel.loadCategories()
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val categories = viewModel.categories.value
        val art = categories.find { it.code == "CULTURE_ART" }
        // Hardcoded requiredLevel is 10. If currentLevel is low, it should be locked.
        every { mockProfileManager.getCurrentLevel() } returns 1
        
        viewModel.loadCategories()
        testDispatcher.scheduler.advanceUntilIdle()
        
        val updatedArt = viewModel.categories.value.find { it.code == "CULTURE_ART" }
        assertTrue(updatedArt?.isLocked ?: false)
    }

    @Test
    fun `loadCategories should UNLOCK category if pack is purchased`() = runTest {
        // Given
        coEvery { mockRepository.getAllQuestions() } returns emptyList()
        every { mockProfileManager.getCurrentLevel() } returns 1
        every { mockProfileManager.isPackUnlocked("CULTURE_ART") } returns true

        // When
        viewModel.loadCategories()
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val art = viewModel.categories.value.find { it.code == "CULTURE_ART" }
        assertFalse(art?.isLocked ?: true) // Level low but pack purchased! 💎
    @Test
    fun `loadCategories should calculate correct counts for each category`() = runTest {
        // Given
        val questions = listOf(
            createMockQuestion("İstanbul"), // TR_CITIES
            createMockQuestion("Paris"),    // WORLD_CITIES
            createMockQuestion("Efes"),     // HISTORY_ANTIQUE
            createMockQuestion("Random"),    // GENERAL
            createMockQuestion("Ankara")    // TR_CITIES
        )
        coEvery { mockRepository.getAllQuestions() } returns questions
        every { mockProfileManager.getCurrentLevel() } returns 1

        // When
        viewModel.loadCategories()
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val categories = viewModel.categories.value
        assertFalse(categories.isEmpty())
        
        val trCities = categories.find { it.code == "TR_CITIES" }
        val worldCities = categories.find { it.code == "WORLD_CITIES" }
        val history = categories.find { it.code == "HISTORY_ANTIQUE" }
        val general = categories.find { it.code == "GENERAL" }

        assertEquals(2, trCities?.questionCount)
        assertEquals(1, worldCities?.questionCount)
        assertEquals(1, history?.questionCount)
        assertEquals(1, general?.questionCount)
    }

    @Test
    fun `loadCategories should handle empty repository`() = runTest {
        // Given
        coEvery { mockRepository.getAllQuestions() } returns emptyList()

        // When
        viewModel.loadCategories()
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val categories = viewModel.categories.value
        assertEquals(6, categories.size) // 4 dynamic + 2 locked hardcoded
        assertTrue(categories.all { it.code != "TR_CITIES" || it.questionCount == 0 })
    }

    private fun createMockQuestion(category: String): HybridQuestion {
        return HybridQuestion(
            id = (1..1000).random(),
            questionText = "Test",
            optionA = "", optionB = "", optionC = "", optionD = "",
            correctAnswer = "",
            imageName = "",
            level = 1,
            category = category
        )
    }
}
