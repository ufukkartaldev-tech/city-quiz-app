package com.example.oyun.managers

import com.example.oyun.utils.RandomProvider
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class GambleManagerTest {

    private lateinit var gambleManager: GambleManager
    private lateinit var mockRandomProvider: RandomProvider

    @Before
    fun setup() {
        mockRandomProvider = mockk()
        gambleManager = GambleManager(mockRandomProvider)
    }

    @Test
    fun `playGamble should return double when random provider returns true`() {
        // Given
        val currentEarnings = 100
        every { mockRandomProvider.nextBoolean() } returns true

        // When
        val result = gambleManager.playGamble(currentEarnings)

        // Then
        assertEquals(200, result)
    }

    @Test
    fun `playGamble should return zero when random provider returns false`() {
        // Given
        val currentEarnings = 100
        every { mockRandomProvider.nextBoolean() } returns false

        // When
        val result = gambleManager.playGamble(currentEarnings)

        // Then
        assertEquals(0, result)
    }
}
