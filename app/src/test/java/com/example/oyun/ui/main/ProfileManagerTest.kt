package com.example.oyun.ui.main

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.oyun.data.QuestionManager
import com.example.oyun.data.remote.AuthRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ProfileManagerTest {

    private lateinit var profileManager: ProfileManager
    private lateinit var realPrefs: android.content.SharedPreferences
    private lateinit var mockAuthRepo: AuthRepository
    private lateinit var mockQuestionManager: QuestionManager
    private lateinit var mockSyncManager: com.example.oyun.managers.HighScoreSyncManager
    private val testUser = "GumushaneHeros"

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        realPrefs = context.getSharedPreferences("test_game_prefs", Context.MODE_PRIVATE)
        realPrefs.edit().clear().commit() 

        mockAuthRepo = mockk()
        mockQuestionManager = mockk(relaxed = true)
        every { mockQuestionManager.hasQuestionsForLevel(any()) } returns true
        mockSyncManager = mockk(relaxed = true)

        every { mockAuthRepo.getUserDisplayName() } returns testUser
        every { mockAuthRepo.getActiveUser() } returns testUser

        profileManager = ProfileManager(realPrefs, mockAuthRepo, mockQuestionManager, mockSyncManager)
    }

    @Test
    fun `addCoins should increase total coins and persist to real SharedPreferences`() {
        val amount = 100
        val key = ProfileManager.keyCoins(testUser)
        
        profileManager.addCoins(amount)

        assertEquals(amount, realPrefs.getInt(key, -1))
        assertEquals(amount, profileManager.getCoins())
    }

    @Test
    fun `useJoker should decrease count and return true when available (Enum version)`() {
        // Given
        val key = ProfileManager.keyJokerFifty(testUser)
        realPrefs.edit().putInt(key, 3).commit()

        // When
        val result = profileManager.useJoker(JokerType.FIFTY_FIFTY)

        // Then
        assertTrue(result)
        assertEquals(2, realPrefs.getInt(key, -1))
    }

    @Test
    fun `useJoker should NEVER go below zero`() {
        // Given
        val key = ProfileManager.keyJokerFifty(testUser)
        realPrefs.edit().putInt(key, 1).commit()

        // When
        val result1 = profileManager.useJoker(JokerType.FIFTY_FIFTY)
        val result2 = profileManager.useJoker(JokerType.FIFTY_FIFTY) // failed because 0

        // Then
        assertTrue(result1)
        assertFalse(result2)
        assertEquals(0, realPrefs.getInt(key, -1))
    }

    @Test
    fun `guest session should fallback to Misafir when Auth returns null`() {
        // Given
        every { mockAuthRepo.getUserDisplayName() } returns ""
        val guestKey = ProfileManager.keyCoins("Misafir")
        
        // When
        profileManager.addCoins(50)

        // Then
        assertEquals(50, realPrefs.getInt(guestKey, -1))
        assertEquals("Misafir", profileManager.getActiveUserDisplayName())
    }

    @Test
    fun `getCurrentLevel should reset to 1 if the level is not valid`() {
        val key = ProfileManager.keyLevel(testUser)
        realPrefs.edit().putInt(key, 99).commit()
        every { mockQuestionManager.hasQuestionsForLevel(99) } returns false

        val level = profileManager.getCurrentLevel()

        assertEquals(1, level)
        assertEquals(1, realPrefs.getInt(key, -1))
    }

    @Test
    fun `updateStats should persist lifetime stats and update highest score`() {
        // Given
        val keyQ = ProfileManager.keyTotalQuestions(testUser)
        val keyC = ProfileManager.keyTotalCorrect(testUser)
        val keyH = ProfileManager.keyHighestScore(testUser)
        
        realPrefs.edit().putInt(keyH, 500).commit()

        // When
        profileManager.updateStats(questionsAnswered = 10, correctAnswers = 8, score = 600)

        // Then
        assertEquals(10, realPrefs.getInt(keyQ, -1))
        assertEquals(8, realPrefs.getInt(keyC, -1))
        assertEquals(600, realPrefs.getInt(keyH, -1))
    }

    @Test
    fun `recordMultiplayerResult should increment correct key`() {
        val winKey = ProfileManager.keyMultiplayerWins(testUser)
        
        profileManager.recordMultiplayerResult("win")
        profileManager.recordMultiplayerResult("win")
        
        assertEquals(2, realPrefs.getInt(winKey, -1))
    }

    @Test
    fun `getProfileStats should return correct combined data`() {
        // Given
        realPrefs.edit().apply {
            putInt(ProfileManager.keyTotalQuestions(testUser), 100)
            putInt(ProfileManager.keyTotalCorrect(testUser), 80)
            putInt(ProfileManager.keyHighestScore(testUser), 1000)
            putInt(ProfileManager.keyMultiplayerWins(testUser), 5)
            apply()
        }

        // When
        val stats = profileManager.getProfileStats()

        // Then
        assertEquals(80, stats.accuracy)
        assertEquals(5, stats.mpWins)
        assertEquals(1000, stats.highestScore)
    }

    @Test
    fun `removeAds should set the flag in prefs`() {
        val key = ProfileManager.keyRemoveAds(testUser)
        
        profileManager.removeAds()
        
        assertTrue(profileManager.isAdsRemoved())
        assertTrue(realPrefs.getBoolean(key, false))
    }

    @Test
    fun `hasSavedGame should return false by default and true when progress exists`() {
        assertFalse(profileManager.hasSavedGame())

        realPrefs.edit().putInt(ProfileManager.keyScore(testUser), 120).commit()
        assertTrue(profileManager.hasSavedGame())
    }
}
