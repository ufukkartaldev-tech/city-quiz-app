package com.example.oyun.managers

import android.os.CountDownTimer

class TimeManager(private val uiManager: UIManager) {
    private var timer: CountDownTimer? = null
    private var isPaused = false
    private var remainingTime: Long = 0
    private var totalDurationMs: Long = 0

    fun startTimer(durationInMillis: Long, onFinish: (Boolean) -> Unit) {
        totalDurationMs = durationInMillis.coerceAtLeast(0L)
        startInternal(totalDurationMs, onFinish)
    }

    private fun startInternal(durationInMillis: Long, onFinish: (Boolean) -> Unit) {
        remainingTime = durationInMillis
        isPaused = false
        timer?.cancel()
        uiManager.updateTimer((durationInMillis / 1000).toInt())

        timer = object : CountDownTimer(durationInMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                if (!isPaused) {
                    remainingTime = millisUntilFinished
                    uiManager.updateTimer((millisUntilFinished / 1000).toInt())
                }
            }

            override fun onFinish() {
                remainingTime = 0
                uiManager.updateTimer(0)
                if (!isPaused) {
                    onFinish(true)
                }
            }
        }.start()
    }

    fun pauseTimer() {
        if (!isPaused) {
            timer?.cancel()
            isPaused = true
        }
    }

    fun resumeTimer(onFinish: (Boolean) -> Unit) {
        if (isPaused && remainingTime > 0) {
            startInternal(remainingTime, onFinish)
        }
    }

    fun stopTimer() {
        timer?.cancel()
        isPaused = false
        remainingTime = 0
        totalDurationMs = 0
    }

    fun getRemainingTimeMs(): Long = remainingTime

    fun getElapsedTimeSec(): Int {
        if (totalDurationMs <= 0L) return 1
        val clampedRemaining = remainingTime.coerceIn(0L, totalDurationMs)
        return ((totalDurationMs - clampedRemaining) / 1000L).toInt().coerceAtLeast(1)
    }
}
