package com.example.oyun.managers

import android.os.CountDownTimer
import io.mockk.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowCountDownTimer
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class TimeManagerTest {

    private lateinit var timeManager: TimeManager
    private lateinit var mockUiManager: UIManager

    @Before
    fun setup() {
        mockUiManager = mockk(relaxed = true)
        timeManager = TimeManager(mockUiManager)
    }

    @Test
    fun `startTimer should update UI via UIManager`() {
        // When
        timeManager.startTimer(5000) { }
        
        // Advance time to trigger tick
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        // Then
        verify { mockUiManager.updateTimer(any()) }
    }

    @Test
    fun `pauseTimer should stop UI updates`() {
        // Given
        timeManager.startTimer(10000) { }
        
        // When
        timeManager.pauseTimer()
        clearMocks(mockUiManager)
        
        ShadowLooper.idleMainLooper(2000)

        // Then
        verify(exactly = 0) { mockUiManager.updateTimer(any()) }
    }

    private fun getShadowTimer(): ShadowCountDownTimer {
        val field = TimeManager::class.java.getDeclaredField("timer").apply { isAccessible = true }
        val timer = field.get(timeManager) as CountDownTimer
        return Shadow.extract(timer)
    }

    @Test
    fun `getElapsedTimeSec returns 20 when 10s remain on 30s question`() {
        timeManager.startTimer(30_000L) {}
        getShadowTimer().invokeTick(10_000L)

        assertEquals(20, timeManager.getElapsedTimeSec())
    }

    @Test
    fun `getElapsedTimeSec returns 15 when 10s remain on 25s question`() {
        timeManager.startTimer(25_000L) {}
        getShadowTimer().invokeTick(10_000L)

        assertEquals(15, timeManager.getElapsedTimeSec())
    }

    @Test
    fun `getElapsedTimeSec returns at least 1 when never started or expired`() {
        assertEquals(1, timeManager.getElapsedTimeSec())

        timeManager.startTimer(3_000L) {}
        getShadowTimer().invokeFinish()

        val elapsedAfterExpiry = timeManager.getElapsedTimeSec()
        assertTrue(elapsedAfterExpiry >= 1)
        assertEquals(3, elapsedAfterExpiry)
    }
}

// Note: ShieldLooper is a typo, it's ShadowLooper. I will fix it in next step or now.
