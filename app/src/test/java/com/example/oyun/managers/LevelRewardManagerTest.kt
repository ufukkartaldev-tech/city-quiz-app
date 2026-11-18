package com.example.oyun.managers

import android.content.SharedPreferences
import io.mockk.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class LevelRewardManagerTest {

    private lateinit var rewardManager: LevelRewardManager
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor
    private lateinit var mockAuthRepository: com.example.oyun.data.remote.AuthRepository
    private val testUser = "TDD_Player"

    @Before
    fun setup() {
        mockPrefs = mockk(relaxed = true)
        mockEditor = mockk(relaxed = true)
        mockAuthRepository = mockk(relaxed = true)
        every { mockAuthRepository.getActiveUser() } returns testUser
        every { mockPrefs.edit() } returns mockEditor
        every { mockEditor.putBoolean(any(), any()) } returns mockEditor
        every { mockEditor.apply() } just Runs
        
        rewardManager = LevelRewardManager(mockPrefs, mockAuthRepository)
    }

    @Test
    fun `isRewardAvailable should return true for level 5 if not claimed`() {
        // Given
        every { mockPrefs.getBoolean("reward_claimed_${testUser}_level_5", false) } returns false

        // When
        val result = rewardManager.isRewardAvailable(5)

        // Then
        assertTrue(result)
    }

    @Test
    fun `isRewardAvailable should return false for level 3 (not a milestone)`() {
        // When
        val result = rewardManager.isRewardAvailable(3)

        // Then
        assertFalse(result)
    }

    @Test
    fun `isRewardAvailable should return false if reward already claimed`() {
        // Given
        every { mockPrefs.getBoolean("reward_claimed_${testUser}_level_5", false) } returns true

        // When
        val result = rewardManager.isRewardAvailable(5)

        // Then
        assertFalse(result)
    }

    @Test
    fun `getRewardDetails should return high rewards for level 10`() {
        // When
        val reward = rewardManager.getRewardDetails(10)

        // Then
        assertNotNull(reward)
        assertTrue(reward!!.coins >= 500)
        assertEquals(2, reward.jokers) // 10. seviyede 2 set joker
    }

    @Test
    fun `claimReward should mark as claimed in preferences`() {
        // When
        rewardManager.claimReward(5)

        // Then
        verify { mockEditor.putBoolean("reward_claimed_${testUser}_level_5", true) }
        verify { mockEditor.apply() }
    }
}
