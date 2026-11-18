package com.example.oyun.data

import android.content.Context
import android.util.Log // ⬅️ Hata ayıklama için Log'u ekledik
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.InputStreamReader
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuestionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gson: Gson // ⬅️ Gson'u Hilt ile Enjekte Etmek daha iyi
) {
    // Soru verilerini tutan haritalar ve listeler
    private lateinit var questionsByCategoryAndLevel: Map<String, Map<Int, List<Question>>>
    private lateinit var allJokerQuestions: List<JokerQuestion>

    init {
        // Init bloğunda yüklemeyi başlat
        loadAllQuestions()
        loadJokerQuestions()
    }

    /**
     * assets/questions.json dosyasından tüm seviye sorularını yükler.
     */
    private fun loadAllQuestions() {
        try {
            // 'use' bloğu, işlem bittiğinde kaynakların (InputStreamReader) otomatik kapanmasını sağlar.
            context.assets.open("questions.json").use { inputStream ->
                InputStreamReader(inputStream).use { reader ->

                    val listType = object : TypeToken<List<LevelQuestions>>() {}.type
                    val loadedLevels: List<LevelQuestions> = gson.fromJson(reader, listType)

                    // Soruları Kategori -> Seviye -> Liste şeklinde gruplayalım
                    val mutableMap = mutableMapOf<String, MutableMap<Int, MutableList<Question>>>()
                    
                    loadedLevels.forEach { levelData ->
                        levelData.questions.forEach { qData ->
                            val category = qData.theme ?: "GENERAL"
                            val level = levelData.level
                            
                            val categoryMap = mutableMap.getOrPut(category) { mutableMapOf() }
                            val levelList = categoryMap.getOrPut(level) { mutableListOf() }
                            levelList.add(qData.toQuestion(context))
                        }
                    }
                    
                    questionsByCategoryAndLevel = mutableMap
                    Log.d("QuestionManager", "Toplam ${questionsByCategoryAndLevel.size} kategori yüklendi.")
                }
            }
        } catch (e: Exception) {
            Log.e("QuestionManager", "Sorular yüklenirken hata oluştu: ${e.message}")
            e.printStackTrace()
            questionsByCategoryAndLevel = emptyMap()
        }
    }

    /**
     * Joker sorularını yükler (Eğer assets/joker_questions.json varsa buradan okuyabilirsin).
     */
    private fun loadJokerQuestions() {
        try {
            context.assets.open("joker_questions.json").use { inputStream ->
                InputStreamReader(inputStream).use { reader ->
                    val listType = object : TypeToken<List<CityJokerData>>() {}.type
                    val loadedJokerData: List<CityJokerData> = gson.fromJson(reader, listType)

                    // Tüm şehirlerin joker sorularını tek bir listede toplarız
                    allJokerQuestions = loadedJokerData.flatMap { it.joker_questions }
                    Log.d("QuestionManager", "Joker soruları yüklendi: ${allJokerQuestions.size} adet.")
                }
            }
        } catch (e: Exception) {
            Log.e("QuestionManager", "Joker soruları yüklenirken hata oluştu: ${e.message}")
            e.printStackTrace()
            allJokerQuestions = emptyList() // Hata durumunda boş liste ata
        }
    }

    // --- DIŞARIYA AÇIK FONKSİYONLAR ---

    fun getQuestionsForLevel(category: String, level: Int): List<Question> {
        return questionsByCategoryAndLevel[category]?.get(level) ?: emptyList()
    }
    
    fun getQuestionsForGlobalLevel(level: Int): List<Question> {
        // Geriye dönük uyumluluk için tüm kategorilerdeki o level sorularını birleştir
        return questionsByCategoryAndLevel.values.flatMap { it[level] ?: emptyList() }
    }

    /**
     * Belirtilen seviye için soru olup olmadığını kontrol eder.
     */
    fun hasQuestionsForLevel(category: String, level: Int): Boolean {
        return questionsByCategoryAndLevel[category]?.get(level)?.isNotEmpty() == true
    }

    fun hasQuestionsForLevel(level: Int): Boolean {
        return questionsByCategoryAndLevel.values.any { it[level]?.isNotEmpty() == true }
    }

    fun getRandomJokerQuestion(): JokerQuestion? {
        return allJokerQuestions.randomOrNull()
    }

    /**
     * Tüm şehir sorularını çok oyunculu soru formatında döner.
     */
    fun getAllMultiplayerQuestions(): List<MultiplayerQuestion> {
        if (!::questionsByCategoryAndLevel.isInitialized) return emptyList()
        return questionsByCategoryAndLevel.values.flatMap { it.values.flatten() }.map { q ->
            MultiplayerQuestion(
                questionText = q.questionText,
                options = q.options,
                correctAnswerIndex = q.correctAnswerIndex
            )
        }
    }
}

// JSON verisini Uygulama Soru formatına çeviren yardımcı fonksiyon
private fun QuestionData.toQuestion(context: Context): Question {
    val resourceId = if (this.imageName.isNotEmpty()) {
        // Resim isminden ID bulmaya çalışır (drawable klasöründe)
        // Eğer resim yoksa 0 (varsayılan) döner
        context.resources.getIdentifier(this.imageName.substringBefore("."), "drawable", context.packageName)
    } else 0
    return Question(resourceId, this.questionText, this.options, this.correctAnswerIndex, this.theme ?: "Genel")
}