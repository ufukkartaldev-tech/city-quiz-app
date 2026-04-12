package com.example.oyun.managers

import android.content.Context
import androidx.test.core.`app`.ApplicationProvider
import com.example.oyun.data.QuestionManager
import com.example.oyun.data.remote.AuthRepository
import com.example.oyun.ui.main.ProfileManager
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
class DailyTaskManagerTest {

    private lateinit var dailyTaskManager: DailyTaskManager
    private lateinit var profileManager: ProfileManager
    private lateinit var realPrefs: android.content.SharedPreferences
    private lateinit var context: Context
    private val testUser = "GümüşhaneExplorer"

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        realPrefs = context.getSharedPreferences("test_daily_tasks", Context.MODE_PRIVATE)
        realPrefs.edit().clear()
            .putString("last_active_user", testUser)
            .putLong(DailyTaskManager.LAST_RESET_DATE_KEY, System.currentTimeMillis() / (1000 * 60 * 60 * 24))
            .commit()

        // ProfileManager setup
        val mockAuthRepo = mockk<AuthRepository>()
        val mockQuestionManager = mockk<QuestionManager>()
        val mockSyncManager = mockk<HighScoreSyncManager>(relaxed = true)
        
        every { mockAuthRepo.getUserDisplayName() } returns testUser
        
        profileManager = ProfileManager(realPrefs, mockAuthRepo, mockQuestionManager, mockSyncManager)
        dailyTaskManager = DailyTaskManager(context, realPrefs, profileManager)
    }

    @Test
    fun `onStreak should increment Seri Katili task if streak is 3 or more`() {
        // Given: Task 4 is "Seri Katili" (3 streak)
        val taskId = 4
        val key = DailyTaskManager.keyProgress(testUser, taskId)
        realPrefs.edit().putInt(key, 0).commit()

        // When
        dailyTaskManager.onStreak(3)

        // Then
        assertEquals(1, realPrefs.getInt(key, -1))
    }

    @Test
    fun `onCorrectAnswer should increment physical progress in SharedPreferences`() {
        // Given
        val taskId = 2
        val key = DailyTaskManager.keyProgress(testUser, taskId)
        realPrefs.edit().putInt(key, 5).commit()

        // When
        dailyTaskManager.onCorrectAnswer()

        // Then
        assertEquals(6, realPrefs.getInt(key, -1))
    }

    @Test
    fun `completing task should trigger reward persistence via profileManager`() {
        // Given: Task 1 needs 1 game. It is at 0/1.
        val taskId = 1
        val progressKey = DailyTaskManager.keyProgress(testUser, taskId)
        val completedKey = DailyTaskManager.keyCompleted(testUser, taskId)
        
        // Initial jokers
        realPrefs.edit()
            .putInt(ProfileManager.keyJokerFifty(testUser), 10)
            .putInt(ProfileManager.keyJokerSkip(testUser), 10)
            .putInt(ProfileManager.keyJokerLife(testUser), 10)
            .commit()

        // When
        dailyTaskManager.onGameCompleted(usedJokers = true)

        // Then
        assertTrue(realPrefs.getBoolean(completedKey, false))
        assertEquals(1, realPrefs.getInt(progressKey, -1))
        
        // Reward check (Reward is "1 Joker Seti" so +1 to each)
        assertEquals(11, realPrefs.getInt(ProfileManager.keyJokerFifty(testUser), -1))
        assertEquals(11, realPrefs.getInt(ProfileManager.keyJokerSkip(testUser), -1))
        assertEquals(11, realPrefs.getInt(ProfileManager.keyJokerLife(testUser), -1))
    }

    @Test
    fun `daily tasks should reset if the date has changed`() {
        // Given: Previous reset was yesterday
        val yesterday = (System.currentTimeMillis() / (1000 * 60 * 60 * 24)) - 1
        realPrefs.edit()
            .putLong(DailyTaskManager.LAST_RESET_DATE_KEY, yesterday)
            .putInt(DailyTaskManager.keyProgress(testUser, 1), 10) // Completed yesterday
            .putBoolean(DailyTaskManager.keyCompleted(testUser, 1), true)
            .commit()

        // When: Manager initialized (init calls checkDailyReset)
        // Note: activeUser in DailyTaskManager is cached, but for this test we'll assume it re-reads
        val manager = DailyTaskManager(context, realPrefs, profileManager)

        // Then
        assertEquals(0, realPrefs.getInt(DailyTaskManager.keyProgress(testUser, 1), -1))
        assertFalse(realPrefs.getBoolean(DailyTaskManager.keyCompleted(testUser, 1), true))
        assertEquals(yesterday + 1, realPrefs.getLong(DailyTaskManager.LAST_RESET_DATE_KEY, 0))
    }
}
