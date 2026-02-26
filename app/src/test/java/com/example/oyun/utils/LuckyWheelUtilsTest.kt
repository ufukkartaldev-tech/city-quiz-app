package com.example.oyun.utils

import org.junit.Assert.*
import org.junit.Test

class LuckyWheelUtilsTest {

    @Test
    fun `isSpinAvailable should return true if lastSpinTime is 0`() {
        val result = LuckyWheelUtils.isSpinAvailable(0L, 1000L)
        assertTrue(result)
    }

    @Test
    fun `isSpinAvailable should return true after 24 hours`() {
        val lastSpin = 1000L
        val current = lastSpin + LuckyWheelUtils.TWENTY_FOUR_HOURS_MS + 1
        val result = LuckyWheelUtils.isSpinAvailable(lastSpin, current)
        assertTrue(result)
    }

    @Test
    fun `isSpinAvailable should return false before 24 hours`() {
        val lastSpin = 1000L
        val current = lastSpin + LuckyWheelUtils.TWENTY_FOUR_HOURS_MS - 1000
        val result = LuckyWheelUtils.isSpinAvailable(lastSpin, current)
        assertFalse(result)
    }

    @Test
    fun `getRemainingTimeMs should return strictly positive time if before cooldown`() {
        val lastSpin = 10000L
        val current = 15000L // Only 5s passed
        val remaining = LuckyWheelUtils.getRemainingTimeMs(lastSpin, current)
        assertEquals(LuckyWheelUtils.TWENTY_FOUR_HOURS_MS - 5000L, remaining)
    }

    @Test
    fun `getRemainingTimeMs should return 0 if cooldown passed`() {
        val lastSpin = 10000L
        val current = lastSpin + LuckyWheelUtils.TWENTY_FOUR_HOURS_MS + 1000L
        val remaining = LuckyWheelUtils.getRemainingTimeMs(lastSpin, current)
        assertEquals(0L, remaining)
    }
}
