package com.example.oyun.managers

import org.junit.Assert.assertEquals
import org.junit.Test

class ComboManagerTest {

    private val comboManager = ComboManager()

    @Test
    fun `calculateScore logic ordering should multiply the sum of base and speed bonus`() {
        // Given: 10 streak (2x multiplier) ve 2 saniyede cevap (50 bonus)
        // (100 + 50) * 2.0 = 300
        val baseScore = 100
        val streak = ComboManager.STREAK_TIER_3 // 10
        val timeSpentSec = 2

        val finalScore = comboManager.calculateScore(baseScore, streak, timeSpentSec)

        assertEquals(300, finalScore)
    }

    @Test
    fun `calculateScore boundary exactly 5 seconds should give fast bonus`() {
        // Given: 5th second exactly
        val baseScore = 100
        val streak = 1
        val timeSpentSec = 5 // Boundary!

        val finalScore = comboManager.calculateScore(baseScore, streak, timeSpentSec)

        // (100 + 50) * 1.0 = 150
        assertEquals(150, finalScore)
    }

    @Test
    fun `calculateScore boundary exactly 10 seconds should give medium bonus`() {
        // Given: 10th second exactly
        val baseScore = 100
        val streak = 1
        val timeSpentSec = 10 // Boundary!

        val finalScore = comboManager.calculateScore(baseScore, streak, timeSpentSec)

        // (100 + 20) * 1.0 = 120
        assertEquals(120, finalScore)
    }

    @Test
    fun `calculateScore boundary exactly 11 seconds should give NO bonus`() {
        // Given: Just over 10s
        val baseScore = 100
        val streak = 1
        val timeSpentSec = 11

        val finalScore = comboManager.calculateScore(baseScore, streak, timeSpentSec)

        // (100 + 0) * 1.0 = 100
        assertEquals(100, finalScore)
    }

    @Test
    fun `calculateScore with negative streak and negative time should be safe`() {
        // Given: Negative values from some bug
        val baseScore = 100
        val streak = -5
        val timeSpentSec = -10

        val finalScore = comboManager.calculateScore(baseScore, streak, timeSpentSec)

        // Negative values coerced to zero.
        // Time 0 -> 50 bonus. Streak 0 -> 1.0 multiplier.
        // (100 + 50) * 1.0 = 150
        assertEquals(150, finalScore)
    }

    @Test
    fun `calculateCoinBonus should award 5 coins for every 5 streaks`() {
        // Given 15 streak
        val streak = 15
        val coinBonus = comboManager.calculateCoinBonus(streak)
        
        // 15 / 5 = 3, 3 * 5 = 15
        assertEquals(15, coinBonus)
    }

    @Test
    fun `calculateCoinBonus with negative streak should return 0`() {
        val coinBonus = comboManager.calculateCoinBonus(-10)
        assertEquals(0, coinBonus)
    }
}
