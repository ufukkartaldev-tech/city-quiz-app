package com.example.oyun.data

import javax.inject.Inject
import javax.inject.Singleton

// BU SINIF, VERİ İLE OYUN MANTIĞI ARASINDAKİ KÖPRÜDÜR.
@Singleton
class QuestionRepository @Inject constructor(
    private val questionManager: QuestionManager // Depocu, sadece kütüphaneciyi tanır.
) {
    private var currentLevelQuestions: MutableList<Question> = mutableListOf()
    private var currentQuestionIndex = -1
    private var currentCategory: String = "GENERAL"

    fun loadQuestionsForLevel(level: Int, category: String? = null) {
        val cat = category ?: currentCategory
        currentCategory = cat
        
        // Kütüphaneciden soruları alır, karıştırır ve bir kenara koyar.
        val questions = if (category != null) {
            questionManager.getQuestionsForLevel(cat, level)
        } else {
            questionManager.getQuestionsForGlobalLevel(level)
        }
        
        currentLevelQuestions = questions.shuffled().toMutableList()
        currentQuestionIndex = -1 // Sayacı sıfırlar
    }

    fun getNextQuestion(): Question? {
        // Sıradaki soruyu verir ve cevaplarını karıştırır
        return if (currentQuestionIndex + 1 < currentLevelQuestions.size) {
            currentQuestionIndex++
            // Her soru gösteriminde cevapları karıştır
            currentLevelQuestions[currentQuestionIndex].shuffled()
        } else {
            null
        }
    }

    fun hasQuestionsForLevel(level: Int, category: String? = null): Boolean {
        val cat = category ?: currentCategory
        return if (category != null) {
            questionManager.hasQuestionsForLevel(cat, level)
        } else {
            questionManager.getQuestionsForGlobalLevel(level).isNotEmpty()
        }
    }

    fun getRandomJokerQuestion(): JokerQuestion? {
        return questionManager.getRandomJokerQuestion()
    }

    fun getAllMultiplayerQuestions(): List<MultiplayerQuestion> {
        return questionManager.getAllMultiplayerQuestions()
    }
}