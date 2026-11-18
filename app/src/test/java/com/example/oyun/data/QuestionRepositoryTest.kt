package com.example.oyun.data

import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class QuestionRepositoryTest {

    private lateinit var repository: QuestionRepository
    private lateinit var mockQuestionManager: QuestionManager

    @Before
    fun setup() {
        mockQuestionManager = mockk()
        repository = QuestionRepository(mockQuestionManager)
    }

    @Test
    fun `loadQuestionsForLevel should fetch and shuffle questions`() {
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
    fun `hasQuestionsForLevel should return correct boolean`() {
        // Given
        every { mockQuestionManager.getQuestionsForGlobalLevel(1) } returns listOf(mockk())
        every { mockQuestionManager.getQuestionsForGlobalLevel(2) } returns emptyList()

        // When & Then
        assertTrue(repository.hasQuestionsForLevel(1))
        assertFalse(repository.hasQuestionsForLevel(2))
    }
}
