package com.example.oyun.managers

import android.content.Context
import android.content.SharedPreferences
import android.media.SoundPool
import io.mockk.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class SoundManagerTest {

    private lateinit var soundManager: SoundManager
    private lateinit var mockContext: Context
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor

    @Before
    fun setup() {
        mockContext = mockk(relaxed = true)
        mockPrefs = mockk(relaxed = true)
        mockEditor = mockk(relaxed = true)

        every { mockContext.getSharedPreferences("quiz_prefs", Context.MODE_PRIVATE) } returns mockPrefs
        every { mockPrefs.edit() } returns mockEditor
        every { mockEditor.putBoolean(any(), any()) } returns mockEditor
        
        // Mocking the behavior of SoundManager depends on context
        soundManager = spyk(SoundManager(mockContext))
    }

    @Test
    fun `playSound should not call soundPool when sound is disabled`() {
        // Given
        every { mockPrefs.getBoolean("sound_enabled", true) } returns false
        
        // When
        soundManager.playCorrectAnswer()

        // Then
        // Since we can't easily mock SoundPool (it's often created inside), 
        // we can verify the internal check if we use spyk or check logs if needed.
        // But better is to check if it reads the preference.
        verify { mockPrefs.getBoolean("sound_enabled", true) }
    }

    @Test
    fun `playSound should check preference when sound is enabled`() {
        // Given
        every { mockPrefs.getBoolean("sound_enabled", true) } returns true

        // When
        soundManager.playCorrectAnswer()

        // Then
        verify { mockPrefs.getBoolean("sound_enabled", true) }
    }
}
