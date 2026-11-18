package com.example.oyun.ui

import com.example.oyun.ui.level.LevelSelectionViewModel
import com.example.oyun.ui.main.ProfileManager
import io.mockk.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class LevelSelectionActivityTest {

    private lateinit var mockProfileManager: ProfileManager
    private lateinit var viewModel: LevelSelectionViewModel

    @Before
    fun setup() {
        mockProfileManager = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        clearAllMocks()
    }

    @Test
    fun `loadLevels should produce 10 levels with level 1 always unlocked`() {
        every { mockProfileManager.getCurrentLevel() } returns 1
        every { mockProfileManager.isLevelUnlocked(1) } returns true
        every { mockProfileManager.isLevelUnlocked(not(eq(1))) } returns false

        viewModel = LevelSelectionViewModel(mockProfileManager)

        val levels = viewModel.levels.value
        assertEquals(10, levels.size)
        assertEquals(1, levels[0].levelNumber)
        assertTrue(levels[0].isUnlocked)
        assertTrue(levels[0].isCurrentLevel)

        // Diğer seviyeler kilitli olmalı
        for (i in 1 until 10) {
            assertEquals(i + 1, levels[i].levelNumber)
            assertFalse(levels[i].isUnlocked)
            assertFalse(levels[i].isCurrentLevel)
            assertEquals(0, levels[i].stars)
        }
    }

    @Test
    fun `loadLevels with currentLevel 5 should unlock levels 1 to 5 and mark level 5 as current`() {
        every { mockProfileManager.getCurrentLevel() } returns 5
        for (lvl in 1..10) {
            every { mockProfileManager.isLevelUnlocked(lvl) } returns (lvl <= 5)
        }

        viewModel = LevelSelectionViewModel(mockProfileManager)

        val levels = viewModel.levels.value
        assertEquals(10, levels.size)

        // 1..4 seviyeleri tamamlanmış (3 yıldız)
        for (i in 0..3) {
            assertTrue(levels[i].isUnlocked)
            assertFalse(levels[i].isCurrentLevel)
            assertEquals(3, levels[i].stars)
        }

        // Seviye 5 şu anki seviye (isCurrentLevel = true, 1 yıldız)
        assertTrue(levels[4].isUnlocked)
        assertTrue(levels[4].isCurrentLevel)
        assertEquals(1, levels[4].stars)

        // 6..10 kilitli
        for (i in 5..9) {
            assertFalse(levels[i].isUnlocked)
            assertFalse(levels[i].isCurrentLevel)
            assertEquals(0, levels[i].stars)
        }
    }

    @Test
    fun `loadLevels should mark pack-unlocked level as unlocked`() {
        every { mockProfileManager.getCurrentLevel() } returns 2
        every { mockProfileManager.isLevelUnlocked(1) } returns true
        every { mockProfileManager.isLevelUnlocked(2) } returns true
        every { mockProfileManager.isLevelUnlocked(7) } returns true // Marketten satın alınmış 7. seviye
        every { mockProfileManager.isLevelUnlocked(match { it !in listOf(1, 2, 7) }) } returns false

        viewModel = LevelSelectionViewModel(mockProfileManager)

        val levels = viewModel.levels.value
        val level7 = levels.first { it.levelNumber == 7 }
        assertTrue("Marketten açılan seviye unlocked olmalıdır", level7.isUnlocked)
        assertFalse(level7.isCurrentLevel)

        val level8 = levels.first { it.levelNumber == 8 }
        assertFalse("Satın alınmamış seviye kilitli kalmalıdır", level8.isUnlocked)
    }
}
