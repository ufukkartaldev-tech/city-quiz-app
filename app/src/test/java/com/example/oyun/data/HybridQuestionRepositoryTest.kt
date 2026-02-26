package com.example.oyun.data

import android.content.Context
import com.example.oyun.data.local.CachedQuestion
import com.example.oyun.data.local.CachedQuestionDao
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class HybridQuestionRepositoryTest {

    private lateinit var repository: HybridQuestionRepository
    private lateinit var mockContext: Context
    private lateinit var mockDao: CachedQuestionDao
    private lateinit var mockFirestore: FirebaseFirestore
    private val gson = Gson()
    
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        mockContext = mockk(relaxed = true)
        mockDao = mockk(relaxed = true)
        mockFirestore = mockk(relaxed = true)
        
        repository = HybridQuestionRepository(mockContext, mockDao, mockFirestore, gson)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `seedDatabaseIfNeeded should skip if database is not empty`() = runTest {
        // Given
        coEvery { mockDao.getQuestionCount() } returns 10

        // When
        // Using reflection or making it public for test if needed, 
        // but let's test initialize() which calls it.
        repository.initialize()
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        coVerify(exactly = 0) { mockDao.insertQuestions(any()) }
    }

    @Test
    fun `getQuestionsForLevel should return mapped hybrid questions from DAO`() = runTest {
        // Given
        val level = 5
        val cached = listOf(
            CachedQuestion(
                id = 1, questionText = "Q1", optionA = "A", optionB = "B", optionC = "C", optionD = "D",
                correctAnswer = "A", imageName = "", level = level, category = "CAT", difficulty = "EASY",
                explanation = "", tags = "[]", points = 10, timeLimit = 30, isVerified = true,
                authorId = "sys", createdAt = 0, downloadedAt = 0, isFromFirestore = false
            )
        )
        coEvery { mockDao.getQuestionsByLevel(level) } returns cached

        // When
        val result = repository.getQuestionsForLevel(level)

        // Then
        assertEquals(1, result.size)
        assertEquals("Q1", result[0].questionText)
        assertEquals(level, result[0].level)
    }

    @Test
    fun `hasQuestionsForLevel should proxy to DAO`() = runTest {
        // Given
        coEvery { mockDao.hasQuestionsForLevel(1) } returns true
        coEvery { mockDao.hasQuestionsForLevel(2) } returns false

        // When & Then
        assertTrue(repository.hasQuestionsForLevel(1))
        assertFalse(repository.hasQuestionsForLevel(2))
    }

    @Test
    fun `getStatistics should return correct counts from DAO`() = runTest {
        // Given
        coEvery { mockDao.getQuestionCount() } returns 100
        coEvery { mockDao.getFirestoreQuestionCount() } returns 40
        coEvery { mockDao.getLastSyncTime(any()) } returns 123456789L

        // When
        val stats = repository.getStatistics()

        // Then
        assertEquals(100, stats.totalQuestions)
        assertEquals(40, stats.firestoreQuestions)
        assertEquals(123456789L, stats.lastSyncTime)
    }
}
