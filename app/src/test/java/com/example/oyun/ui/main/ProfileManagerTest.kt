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
    private val testUser = "GumushaneHeros"

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        realPrefs = context.getSharedPreferences("test_game_prefs", Context.MODE_PRIVATE)
        realPrefs.edit().clear().commit() // Her test öncesi sıfırla

        mockAuthRepo = mockk()
        mockQuestionManager = mockk()

        every { mockAuthRepo.getUserDisplayName() } returns testUser
        every { mockAuthRepo.getActiveUser() } returns testUser

        profileManager = ProfileManager(realPrefs, mockAuthRepo, mockQuestionManager)
    }

    @Test
    fun `addCoins should increase total coins and persist to real SharedPreferences`() {
        // Given
        val amount = 100
        val key = ProfileManager.keyCoins(testUser)
        
        // When
        profileManager.addCoins(amount)

        // Then
        assertEquals(amount, realPrefs.getInt(key, -1))
        assertEquals(amount, profileManager.getCoins())
    }

    @Test
    fun `useJoker should decrease count and return true when available`() {
        // Given
        val key = ProfileManager.keyJokerFifty(testUser)
        realPrefs.edit().putInt(key, 3).commit()

        // When
        val result = profileManager.useJoker("fifty_fifty")

        // Then
        assertTrue(result)
        assertEquals(2, realPrefs.getInt(key, -1))
    }

    @Test
    fun `useJoker should NEVER go below zero even when called many times`() {
        // Given
        val key = ProfileManager.keyJokerFifty(testUser)
        realPrefs.edit().putInt(key, 1).commit()

        // When
        val success1 = profileManager.useJoker("fifty_fifty")
        val success2 = profileManager.useJoker("fifty_fifty") // 0 -> failure
        val success3 = profileManager.useJoker("fifty_fifty") // 0 -> failure

        // Then
        assertTrue(success1)
        assertFalse(success2)
        assertFalse(success3)
        assertEquals(0, realPrefs.getInt(key, -1)) // Borç defteri eksiye düşmez!
    }

    @Test
    fun `getCurrentLevel should reset to 1 if the level is not valid in questionManager`() {
        // Given
        val key = ProfileManager.keyLevel(testUser)
        realPrefs.edit().putInt(key, 99).commit()
        every { mockQuestionManager.hasQuestionsForLevel(99) } returns false

        // When
        val level = profileManager.getCurrentLevel()

        // Then
        assertEquals(1, level)
        assertEquals(1, realPrefs.getInt(key, -1))
    }

    @Test
    fun `addJokerRewards should correctly sum with existing counts`() {
        // Given
        realPrefs.edit()
            .putInt(ProfileManager.keyJokerFifty(testUser), 1)
            .putInt(ProfileManager.keyJokerSkip(testUser), 1)
            .commit()

        // When
        profileManager.addJokerRewards(1, 2, 3)

        // Then
        val counts = profileManager.getJokerCounts()
        assertEquals(2, counts.fiftyFifty) // 1 + 1
        assertEquals(3, counts.skip)       // 1 + 2
        assertEquals(3, counts.gainLife)   // 0 + 3
    }
}
