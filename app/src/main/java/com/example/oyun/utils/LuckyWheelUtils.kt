package com.example.oyun.utils

object LuckyWheelUtils {
    const val TWENTY_FOUR_HOURS_MS = 24 * 60 * 60 * 1000L

    fun isSpinAvailable(lastSpinTime: Long, currentTime: Long): Boolean {
        if (lastSpinTime == 0L) return true
        return (currentTime - lastSpinTime) >= TWENTY_FOUR_HOURS_MS
    }

    fun getRemainingTimeMs(lastSpinTime: Long, currentTime: Long): Long {
        val nextAvailable = lastSpinTime + TWENTY_FOUR_HOURS_MS
        return (nextAvailable - currentTime).coerceAtLeast(0L)
    }
}
