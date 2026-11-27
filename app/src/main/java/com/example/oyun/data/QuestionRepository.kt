package com.example.oyun.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

// BU SINIF, VERİ İLE OYUN MANTIĞI ARASINDAKİ KÖPRÜDÜR.
@Singleton
class QuestionRepository @Inject constructor(
    private val questionManager: QuestionManager, // Depocu, sadece kütüphaneciyi tanır.
    private val hybridQuestionRepository: HybridQuestionRepository?
) {
    constructor(questionManager: QuestionManager) : this(questionManager, null)

    private var currentLevelQuestions: MutableList<Question> = mutableListOf()
    private var currentQuestionIndex = -1
    private var currentCategory: String = "GENERAL"

    suspend fun loadQuestionsForLevel(level: Int, category: String? = null) {
        val cat = category ?: currentCategory
        currentCategory = cat
        
        // Kütüphaneciden soruları alır; yoksa Room/Firestore hibrit deposundan getirir.
        val localQuestions = if (category != null) {
            questionManager.getQuestionsForLevel(cat, level)
        } else {
            questionManager.getQuestionsForGlobalLevel(level)
        }
        val questions = if (localQuestions.isNotEmpty()) {
            localQuestions
        } else {
            loadHybridQuestionsForLevel(level, category)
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

    suspend fun hasQuestionsForLevel(level: Int, category: String? = null): Boolean {
        val cat = category ?: currentCategory
        val hasLocal = if (category != null) {
            questionManager.hasQuestionsForLevel(cat, level)
        } else {
            questionManager.getQuestionsForGlobalLevel(level).isNotEmpty()
        }
        if (hasLocal) return true
        return loadHybridQuestionsForLevel(level, category).isNotEmpty()
    }

    private suspend fun loadHybridQuestionsForLevel(level: Int, category: String?): List<Question> {
        val hybridRepo = hybridQuestionRepository ?: return emptyList()
        return withContext(Dispatchers.IO) {
            val hybridQuestions = hybridRepo.getQuestionsForLevel(level)
            val filtered = if (category != null) {
                hybridQuestions.filter { it.category == category }
            } else {
                hybridQuestions
            }
            filtered.map { it.toQuestion() }
        }
    }

    private fun HybridQuestion.toQuestion(): Question {
        val options = listOf(optionA, optionB, optionC, optionD)
        val correctIndex = options.indexOf(correctAnswer).coerceAtLeast(0)
        return Question(
            questionText = questionText,
            options = options,
            correctAnswerIndex = correctIndex,
            theme = category
        )
    }

    fun getRandomJokerQuestion(): JokerQuestion? {
        return questionManager.getRandomJokerQuestion()
    }

    fun getAllMultiplayerQuestions(): List<MultiplayerQuestion> {
        return questionManager.getAllMultiplayerQuestions()
    }
}