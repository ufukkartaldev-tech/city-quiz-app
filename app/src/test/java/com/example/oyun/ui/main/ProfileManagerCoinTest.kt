package com.example.oyun.ui.main

import android.content.SharedPreferences
import com.example.oyun.data.QuestionManager
import com.example.oyun.data.remote.AuthRepository
import com.example.oyun.managers.HighScoreSyncManager
import io.mockk.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ProfileManagerCoinTest {

    private lateinit var profileManager: ProfileManager
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor
    private lateinit var mockAuthRepo: AuthRepository
    private lateinit var mockQuestionManager: QuestionManager
    private lateinit var mockSyncManager: HighScoreSyncManager

    private val testUser = "TestUser"

    @Before
    fun setup() {
        mockPrefs = mockk(relaxed = true)
        mockEditor = mockk(relaxed = true)
        mockAuthRepo = mockk()
        mockQuestionManager = mockk()
        mockSyncManager = mockk(relaxed = true)

        every { mockPrefs.edit() } returns mockEditor
        every { mockEditor.putInt(any(), any()) } returns mockEditor
        every { mockEditor.apply() } just Runs
        
        every { mockAuthRepo.getActiveUser() } returns testUser
        every { mockAuthRepo.getUserDisplayName() } returns testUser

        profileManager = ProfileManager(mockPrefs, mockAuthRepo, mockQuestionManager, mockSyncManager)
    }

    @Test
    fun `getCoins should return saved value from preferences`() {
        // Given
        val expectedCoins = 500
        every { mockPrefs.getInt("profile_${testUser}_coins", 0) } returns expectedCoins

        // When
        val result = profileManager.getCoins()

        // Then
        assertEquals(expectedCoins, result)
    }

    @Test
    fun `addCoins should increase total coins and save to preferences`() {
        // Given
        val currentCoins = 100
        val amountToAdd = 50
        every { mockPrefs.getInt("profile_${testUser}_coins", 0) } returns currentCoins

        // When
        profileManager.addCoins(amountToAdd)

        // Then
        verify { mockEditor.putInt("profile_${testUser}_coins", currentCoins + amountToAdd) }
        verify { mockEditor.apply() }
    }

    @Test
    fun `spendCoins should return true and deduct coins when enough balance`() {
        // Given
        val currentCoins = 200
        val amountToSpend = 150
        every { mockPrefs.getInt("profile_${testUser}_coins", 0) } returns currentCoins

        // When
        val result = profileManager.spendCoins(amountToSpend)

        // Then
        assertTrue(result)
        verify { mockEditor.putInt("profile_${testUser}_coins", currentCoins - amountToSpend) }
    }

    @Test
    fun `spendCoins should return false when not enough balance`() {
        // Given
        val currentCoins = 100
        val amountToSpend = 150
        every { mockPrefs.getInt("profile_${testUser}_coins", 0) } returns currentCoins

        // When
        val result = profileManager.spendCoins(amountToSpend)

        // Then
        assertFalse(result)
        verify(exactly = 0) { mockEditor.putInt(any(), any()) }
    }

    @Test
    fun `getCurrentLevel should return saved level if it has questions`() {
        // Given
        val savedLevel = 5
        every { mockPrefs.getInt("profile_${testUser}_current_level", 1) } returns savedLevel
        every { mockQuestionManager.hasQuestionsForLevel(savedLevel) } returns true

        // When
        val result = profileManager.getCurrentLevel()

        // Then
        assertEquals(savedLevel, result)
    }

    @Test
    fun `getCurrentLevel should reset to 1 if saved level has no questions`() {
        // Given
        val savedLevel = 99
        every { mockPrefs.getInt("profile_${testUser}_current_level", 1) } returns savedLevel
        every { mockQuestionManager.hasQuestionsForLevel(savedLevel) } returns false

        // When
        val result = profileManager.getCurrentLevel()

        // Then
        assertEquals(1, result)
        verify { mockEditor.putInt("profile_${testUser}_current_level", 1) }
    }

    @Test
    fun `getJokerCounts should return correct counts from preferences`() {
        // Given
        every { mockPrefs.getInt(ProfileManager.keyJokerFifty(testUser), 0) } returns 2
        every { mockPrefs.getInt(ProfileManager.keyJokerSkip(testUser), 0) } returns 3
        every { mockPrefs.getInt(ProfileManager.keyJokerLife(testUser), 0) } returns 1

        // When
        val result = profileManager.getJokerCounts()

        // Then
        assertEquals(2, result.fiftyFifty)
        assertEquals(3, result.skip)
        assertEquals(1, result.gainLife)
    }

    @Test
    fun `addJokerRewards should increment joker counts and save to preferences`() {
        // Given
        every { mockPrefs.getInt(ProfileManager.keyJokerFifty(testUser), 0) } returns 1
        every { mockPrefs.getInt(ProfileManager.keyJokerSkip(testUser), 0) } returns 1
        every { mockPrefs.getInt(ProfileManager.keyJokerLife(testUser), 0) } returns 0

        // When
        profileManager.addJokerRewards(1, 1, 1)

        // Then
        verify { mockEditor.putInt(ProfileManager.keyJokerFifty(testUser), 2) }
        verify { mockEditor.putInt(ProfileManager.keyJokerSkip(testUser), 2) }
        verify { mockEditor.putInt(ProfileManager.keyJokerLife(testUser), 1) }
        verify(atLeast = 1) { mockEditor.apply() }
    }

    @Test
    fun `addCoins should continue syncing subsequent calls after a failed sync`() {
        every { mockPrefs.getInt("profile_${testUser}_coins", 0) } returns 100
        coEvery { mockSyncManager.syncCoins(testUser, 150) } throws RuntimeException("Network error")
        coEvery { mockSyncManager.syncCoins(testUser, 125) } just Runs

        profileManager.addCoins(50)
        coVerify(timeout = 2000) { mockSyncManager.syncCoins(testUser, 150) }

        profileManager.addCoins(25)
        coVerify(timeout = 2000) { mockSyncManager.syncCoins(testUser, 125) }
    }
}
