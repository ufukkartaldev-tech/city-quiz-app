package com.example.oyun.managers

import android.content.Context
import android.content.SharedPreferences
import com.example.oyun.data.DailyTaskData
import io.mockk.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class DailyTaskManagerTest {

    private lateinit var dailyTaskManager: DailyTaskManager
    private lateinit var mockContext: Context
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor

    private val testUser = "DailyExplorer"

    @Before
    fun setup() {
        mockContext = mockk(relaxed = true)
        mockPrefs = mockk(relaxed = true)
        mockEditor = mockk(relaxed = true)

        every { mockPrefs.edit() } returns mockEditor
        every { mockEditor.putInt(any(), any()) } returns mockEditor
        every { mockEditor.putBoolean(any(), any()) } returns mockEditor
        every { mockEditor.apply() } just Runs
        
        every { mockPrefs.getString("last_active_user", "Misafir") } returns testUser
        // Assume reset was already done today for simplicity in most tests
        every { mockPrefs.getLong("last_daily_reset_date", any()) } returns System.currentTimeMillis() / (1000 * 60 * 60 * 24)

        dailyTaskManager = DailyTaskManager(mockContext, mockPrefs)
    }

    @Test
    fun `onCorrectAnswer should increment progress of task 2`() {
        // Given
        val taskId = 2
        every { mockPrefs.getInt("daily_${testUser}_${taskId}_progress", 0) } returns 5
        every { mockPrefs.getBoolean("daily_${testUser}_${taskId}_completed", false) } returns false

        // When
        dailyTaskManager.onCorrectAnswer()

        // Then
        verify { mockEditor.putInt("daily_${testUser}_${taskId}_progress", 6) }
    }

    @Test
    fun `onGameCompleted should increment progress of task 1`() {
        // Given
        val taskId = 1
        every { mockPrefs.getInt("daily_${testUser}_${taskId}_progress", 0) } returns 0
        every { mockPrefs.getBoolean("daily_${testUser}_${taskId}_completed", false) } returns false

        // When
        dailyTaskManager.onGameCompleted(usedJokers = true)

        // Then
        verify { mockEditor.putInt("daily_${testUser}_${taskId}_progress", 1) }
    }

    @Test
    fun `onGameCompleted without jokers should increment progress of task 3`() {
        // Given
        val taskId = 3
        every { mockPrefs.getInt("daily_${testUser}_${taskId}_progress", 0) } returns 0
        every { mockPrefs.getBoolean("daily_${testUser}_${taskId}_completed", false) } returns false

        // When
        dailyTaskManager.onGameCompleted(usedJokers = false)

        // Then
        verify { mockEditor.putInt("daily_${testUser}_${taskId}_progress", 1) }
    }

    @Test
    fun `onStreak should increment task 4 if streak is 3 or more`() {
        // Given
        val taskId = 4
        every { mockPrefs.getInt("daily_${testUser}_${taskId}_progress", 0) } returns 0
        every { mockPrefs.getBoolean("daily_${testUser}_${taskId}_completed", false) } returns false

        // When
        dailyTaskManager.onStreak(3)

        // Then
        verify { mockEditor.putInt("daily_${testUser}_${taskId}_progress", 1) }
    }

    @Test
    fun `completing task should award jokers`() {
        // Given
        val taskId = 1 // Max progress 1, reward "1 Joker Seti"
        every { mockPrefs.getInt("daily_${testUser}_${taskId}_progress", 0) } returns 0
        every { mockPrefs.getBoolean("daily_${testUser}_${taskId}_completed", false) } returns false
        
        // Initial joker counts
        every { mockPrefs.getInt(any(), 0) } returns 5 

        // When
        dailyTaskManager.onGameCompleted(usedJokers = true)

        // Then
        // verify task is marked completed
        verify { mockEditor.putBoolean("daily_${testUser}_${taskId}_completed", true) }
        // verify reward added (1 to each type because reward string contains "1")
        verify { mockEditor.putInt("profile_${testUser}_joker_fiftyfifty_count", 6) }
        verify { mockEditor.putInt("profile_${testUser}_joker_skip_count", 6) }
        verify { mockEditor.putInt("profile_${testUser}_joker_gainlife_count", 6) }
    }
}
