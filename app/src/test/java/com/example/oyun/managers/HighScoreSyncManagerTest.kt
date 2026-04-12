package com.example.oyun.managers

import com.example.oyun.data.HighScore
import com.example.oyun.data.HighScoreDao
import com.example.oyun.data.remote.HighScoreRemoteRepository
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HighScoreSyncManagerTest {

    private lateinit var syncManager: HighScoreSyncManager
    private lateinit var mockDao: HighScoreDao
    private lateinit var mockRemoteRepo: HighScoreRemoteRepository

    @Before
    fun setup() {
        mockDao = mockk() // Strict mock, no relaxed=true
        mockRemoteRepo = mockk()
        syncManager = HighScoreSyncManager(mockDao, mockRemoteRepo)
    }

    @Test
    fun `syncPendingScores should do nothing if no pending scores`() = runTest {
        // Given
        coEvery { mockDao.getUnsyncedScores() } returns emptyList()

        // When
        syncManager.syncPendingScores()

        // Then
        coVerify(exactly = 1) { mockDao.getUnsyncedScores() }
        coVerify(exactly = 0) { mockRemoteRepo.uploadHighScore(any()) }
    }

    @Test
    fun `syncPendingScores should upload to remote and update local when successful`() = runTest {
        // Given
        val score = HighScore(
            id = 1, userName = "Player One", score = 100,
            correctAnswers = 5, totalQuestions = 10, level = 2,
            timestamp = 123456L, isSynced = false
        )
        val syncedScore = score.copy(isSynced = true)

        coEvery { mockDao.getUnsyncedScores() } returns listOf(score)
        coEvery { mockRemoteRepo.uploadHighScore(score) } returns Result.success(Unit)
        coEvery { mockDao.updateSyncStatus(1, true) } returns Unit

        // When
        syncManager.syncPendingScores()

        // Then
        coVerify(exactly = 1) { mockRemoteRepo.uploadHighScore(score) }
        coVerify(exactly = 1) { mockDao.updateSyncStatus(1, true) }
    }

    @Test
    fun `syncPendingScores should NOT update local if remote upload fails`() = runTest {
        // Given
        val score = HighScore(id = 1, userName = "FailPlayer", score = 50, isSynced = false)
        
        coEvery { mockDao.getUnsyncedScores() } returns listOf(score)
        coEvery { mockRemoteRepo.uploadHighScore(score) } returns Result.failure(Exception("Network Error"))

        // When
        syncManager.syncPendingScores()

        // Then
        coVerify(exactly = 1) { mockRemoteRepo.uploadHighScore(score) }
        coVerify(exactly = 0) { mockDao.updateSyncStatus(any(), any()) }
    }

    @Test
    fun `syncCoins should call remote repo when user is NOT Misafir`() = runTest {
        // Given
        val userName = "GümüşhaneRunner"
        val coins = 1500
        coEvery { mockRemoteRepo.updateUserCoins(userName, coins) } returns Result.success(Unit)

        // When
        syncManager.syncCoins(userName, coins)

        // Then
        coVerify(exactly = 1) { mockRemoteRepo.updateUserCoins(userName, coins) }
    }

    @Test
    fun `syncCoins should NOT call remote repo when user is Misafir`() = runTest {
        // When
        syncManager.syncCoins("Misafir", 1000)

        // Then
        coVerify(exactly = 0) { mockRemoteRepo.updateUserCoins(any(), any()) }
    }
}
