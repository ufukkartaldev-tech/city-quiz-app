package com.example.oyun.managers

import io.mockk.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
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
        
        // Advance time by 1.1 seconds (to trigger at least one tick)
        ShadowLooper.idleMainLooper(1100)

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
}

// Note: ShieldLooper is a typo, it's ShadowLooper. I will fix it in next step or now.
