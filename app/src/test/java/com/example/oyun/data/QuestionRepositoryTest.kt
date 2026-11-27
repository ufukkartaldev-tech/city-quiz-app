package com.example.oyun.data

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class QuestionRepositoryTest {

    private lateinit var repository: QuestionRepository
    private lateinit var mockQuestionManager: QuestionManager
    private lateinit var mockHybridRepository: HybridQuestionRepository

    @Before
    fun setup() {
        mockQuestionManager = mockk()
        mockHybridRepository = mockk()
        repository = QuestionRepository(mockQuestionManager, mockHybridRepository)
    }

    @Test
    fun `loadQuestionsForLevel should fetch and shuffle questions`() = runTest {
        // Given
        val questions = listOf(
            Question(questionText = "Q1", options = emptyList(), correctAnswerIndex = 0),
            Question(questionText = "Q2", options = emptyList(), correctAnswerIndex = 0)
        )
        every { mockQuestionManager.getQuestionsForGlobalLevel(1) } returns questions

        // When
        repository.loadQuestionsForLevel(1)
        val q1 = repository.getNextQuestion()
        val q2 = repository.getNextQuestion()
        val q3 = repository.getNextQuestion()

        // Then
        assertNotNull(q1)
        assertNotNull(q2)
        assertNull(q3) // Third call should be null
    }

    @Test
    fun `hasQuestionsForLevel should return correct boolean`() = runTest {
        // Given
        every { mockQuestionManager.getQuestionsForGlobalLevel(1) } returns listOf(mockk())
        every { mockQuestionManager.getQuestionsForGlobalLevel(2) } returns emptyList()
        coEvery { mockHybridRepository.getQuestionsForLevel(2) } returns emptyList()

        // When & Then
        assertTrue(repository.hasQuestionsForLevel(1))
        assertFalse(repository.hasQuestionsForLevel(2))
    }

    @Test
    fun `loadQuestionsForLevel should fall back to HybridQuestionRepository when local is empty`() = runTest {
        // Given
        every { mockQuestionManager.getQuestionsForGlobalLevel(20) } returns emptyList()
        coEvery { mockHybridRepository.getQuestionsForLevel(20) } returns listOf(
            HybridQuestion(
                id = 2001,
                questionText = "Remote Q",
                optionA = "A",
                optionB = "B",
                optionC = "C",
                optionD = "D",
                correctAnswer = "C",
                imageName = "",
                level = 20,
                category = "GENERAL"
            )
        )

        // When
        repository.loadQuestionsForLevel(20)
        val loaded = repository.getNextQuestion()

        // Then
        assertNotNull(loaded)
        assertEquals("Remote Q", loaded?.questionText)
        assertEquals("C", loaded?.options?.get(loaded.correctAnswerIndex))
    }

    @Test
    fun `hasQuestionsForLevel should return true when HybridQuestionRepository has questions`() = runTest {
        // Given
        every { mockQuestionManager.hasQuestionsForLevel("TR_CITIES", 20) } returns false
        coEvery { mockHybridRepository.getQuestionsForLevel(20) } returns listOf(
            HybridQuestion(
                id = 2002,
                questionText = "TR Remote Q",
                optionA = "A",
                optionB = "B",
                optionC = "C",
                optionD = "D",
                correctAnswer = "A",
                imageName = "",
                level = 20,
                category = "TR_CITIES"
            )
        )

        // When & Then
        assertTrue(repository.hasQuestionsForLevel(20, "TR_CITIES"))
    }
}
