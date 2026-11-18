package com.example.oyun.data

import org.junit.Assert.*
import org.junit.Test

class DataModelsTest {

    @Test
    fun `Question shuffled should maintain correct answer`() {
        // Given
        val originalOptions = listOf("Correct", "Wrong1", "Wrong2", "Wrong3")
        val question = Question(
            imageResId = 1,
            questionText = "What is correct?",
            options = originalOptions,
            correctAnswerIndex = 0, // "Correct"
            theme = "Test"
        )

        // When
        // Repeat multiple times to account for randomness
        repeat(10) {
            val shuffled = question.shuffled()

            // Then
            assertEquals(originalOptions.size, shuffled.options.size)
            assertTrue(shuffled.options.containsAll(originalOptions))
            
            val newCorrectIndex = shuffled.correctAnswerIndex
            assertEquals("Correct", shuffled.options[newCorrectIndex])
            assertEquals(question.questionText, shuffled.questionText)
            assertEquals(question.imageResId, shuffled.imageResId)
        }
    }

    @Test
    fun `DailyTaskData should have expected basic tasks`() {
        val tasks = DailyTaskData.dailyTasks
        
        assertTrue(tasks.any { it.id == 1 && it.title == "Oyuncu" })
        assertTrue(tasks.any { it.id == 2 && it.title == "Bilgin" })
        assertTrue(tasks.any { it.id == 3 && it.title == "Saf Yetenek" })
        assertTrue(tasks.any { it.id == 4 && it.title == "Seri Katili" })
    }

    @Test
    fun `AchievementData should have all required achievements`() {
        val achievements = AchievementData.achievements
        val ids = achievements.map { it.id }
        
        val requiredIds = listOf(
            "first_game", "first_level", "questions_25", "questions_100",
            "streak_5", "level_no_joker", "reach_level_5", "reach_level_8",
            "games_10", "perfect_game", "mp_first_win", "mp_wins_10"
        )
        
        assertTrue(ids.containsAll(requiredIds))
        assertEquals(requiredIds.size, ids.size)
    }
}
