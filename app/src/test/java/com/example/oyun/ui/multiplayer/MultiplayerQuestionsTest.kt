package com.example.oyun.ui.multiplayer

import com.example.oyun.data.MultiplayerQuestion
import org.junit.Assert.*
import org.junit.Test

class MultiplayerQuestionsTest {

    @Test
    fun `questionSet should contain valid city quiz questions`() {
        val questions = MultiplayerQuestions.questionSet
        assertTrue("Soru havuzunda en az 20 soru olmalıdır", questions.size >= 20)

        questions.forEachIndexed { index, question ->
            assertTrue("Soru metni boş olamaz: index $index", question.questionText.isNotBlank())
            assertEquals("Her soruda 4 şık olmalıdır: index $index", 4, question.options.size)
            assertTrue(
                "Doğru cevap indeksi [0, 3] aralığında olmalıdır: index $index",
                question.correctAnswerIndex in 0..3
            )
            val correctAnswer = question.options[question.correctAnswerIndex]
            assertTrue("Doğru cevap metni boş olamaz: index $index", correctAnswer.isNotBlank())
        }
    }

    @Test
    fun `getQuestionsForGame with same seed should produce identical question and option order`() {
        val seed = 123456789L

        val hostQuestions = MultiplayerQuestions.getQuestionsForGame(seed = seed, count = 10)
        val guestQuestions = MultiplayerQuestions.getQuestionsForGame(seed = seed, count = 10)

        assertEquals(10, hostQuestions.size)
        assertEquals(10, guestQuestions.size)

        for (i in 0 until 10) {
            val hostQ = hostQuestions[i]
            val guestQ = guestQuestions[i]

            assertEquals("Soru metni birebir aynı olmalıdır (Soru $i)", hostQ.questionText, guestQ.questionText)
            assertEquals("Şıkların sırası birebir aynı olmalıdır (Soru $i)", hostQ.options, guestQ.options)
            assertEquals(
                "Doğru cevap indeksi birebir aynı olmalıdır (Soru $i)",
                hostQ.correctAnswerIndex,
                guestQ.correctAnswerIndex
            )
        }
    }

    @Test
    fun `getQuestionsForGame with different seeds should produce different question orders`() {
        val seed1 = 111111L
        val seed2 = 999999L

        val questionsGame1 = MultiplayerQuestions.getQuestionsForGame(seed = seed1, count = 10)
        val questionsGame2 = MultiplayerQuestions.getQuestionsForGame(seed = seed2, count = 10)

        assertEquals(10, questionsGame1.size)
        assertEquals(10, questionsGame2.size)

        // İki farklı seed ile soru metinlerinin sırası farklı olmalıdır
        val texts1 = questionsGame1.map { it.questionText }
        val texts2 = questionsGame2.map { it.questionText }
        assertNotEquals("Farklı seed'ler farklı soru sıraları üretmelidir", texts1, texts2)
    }

    @Test
    fun `getQuestionsForGame should preserve correctness of answers after shuffling`() {
        val seed = 55555L
        val originalQuestions = MultiplayerQuestions.questionSet

        val gameQuestions = MultiplayerQuestions.getQuestionsForGame(seed = seed, count = 10)

        gameQuestions.forEach { shuffledQ ->
            val originalQ = originalQuestions.first { it.questionText == shuffledQ.questionText }
            val originalCorrectText = originalQ.options[originalQ.correctAnswerIndex]
            val shuffledCorrectText = shuffledQ.options[shuffledQ.correctAnswerIndex]

            assertEquals(
                "Şıklar karıştırılsa bile doğru cevabın metni korunmalıdır",
                originalCorrectText,
                shuffledCorrectText
            )
        }
    }

    @Test
    fun `getQuestionsForGame should prioritize sourceQuestions when provided`() {
        val customQuestions = listOf(
            MultiplayerQuestion("Özel Soru 1", listOf("A1", "B1", "C1", "D1"), 0),
            MultiplayerQuestion("Özel Soru 2", listOf("A2", "B2", "C2", "D2"), 1),
            MultiplayerQuestion("Özel Soru 3", listOf("A3", "B3", "C3", "D3"), 2)
        )

        val result = MultiplayerQuestions.getQuestionsForGame(
            seed = 42L,
            count = 2,
            sourceQuestions = customQuestions
        )

        assertEquals(2, result.size)
        assertTrue(result.all { it.questionText.startsWith("Özel Soru") })
    }
}
