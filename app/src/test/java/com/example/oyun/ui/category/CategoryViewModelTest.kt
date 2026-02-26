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
    
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        mockRepository = mockk()
        viewModel = CategoryViewModel(mockRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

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
