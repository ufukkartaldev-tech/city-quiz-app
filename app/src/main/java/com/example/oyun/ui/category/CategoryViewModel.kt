package com.example.oyun.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.oyun.R
import com.example.oyun.data.HybridQuestionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Kategori Modeli
 */
data class QuestionCategory(
    val code: String,
    val name: String,
    val description: String,
    val icon: String, // Emoji veya drawable resource
    val color: Int, // Renk kodu
    val questionCount: Int = 0,
    val isLocked: Boolean = false,
    val requiredLevel: Int = 1
)

@HiltViewModel
class CategoryViewModel @Inject constructor(
    private val hybridRepository: HybridQuestionRepository
) : ViewModel() {

    private val _categories = MutableStateFlow<List<QuestionCategory>>(emptyList())
    val categories: StateFlow<List<QuestionCategory>> = _categories.asStateFlow()

    private val _categoryStats = MutableStateFlow<Map<String, Int>>(emptyMap())
    val categoryStats: StateFlow<Map<String, Int>> = _categoryStats.asStateFlow()

    /**
     * Kategorileri yükler
     */
    fun loadCategories() {
        viewModelScope.launch {
            try {
                // Tüm soruları al
                val allQuestions = hybridRepository.getAllQuestions()
                
                // Her kategorideki soru sayısını hesapla
                val stats = allQuestions.groupBy { it.category }
                    .mapValues { it.value.size }
                
                _categoryStats.value = stats
                
                // Kategori listesini oluştur
                // Kategorileri grupla ve oluştur
                val trCities = listOf("İstanbul", "Ankara", "İzmir", "Antalya", "Konya", "Gaziantep", "Denizli", "Bursa", "Adana")
                val worldCities = listOf("Paris", "Londra", "Tokyo", "Berlin", "Roma", "New York", "Moskova", "Madrid", "Atina", "Seul", "Pekin")
                val historyThemes = listOf("Antik", "Efes", "Pompeii", "Piramit", "Kapadokya", "Müze", "Saray", "Tarih")
                
                val trCount = allQuestions.count { q -> trCities.any { it in q.category } }
                val worldCount = allQuestions.count { q -> worldCities.any { it in q.category } }
                val historyCount = allQuestions.count { q -> historyThemes.any { it in q.category } }
                val generalCount = allQuestions.size - (trCount + worldCount + historyCount)

                val categoryList = listOf(
                    QuestionCategory(
                        code = "TR_CITIES",
                        name = "Türkiye Şehirleri",
                        description = "7 bölge, 81 il ve eşsiz kültürel mirasımız.",
                        icon = "🇹🇷",
                        color = 0xFFFF1744.toInt(), // Vibrant Red
                        questionCount = trCount
                    ),
                    QuestionCategory(
                        code = "WORLD_CITIES",
                        name = "Dünya Başkentleri",
                        description = "Kıtalar arası yolculuğa çıkmaya hazır mısın?",
                        icon = "🌍",
                        color = 0xFF2979FF.toInt(), // Vibrant Blue
                        questionCount = worldCount
                    ),
                    QuestionCategory(
                        code = "HISTORY_ANTIQUE",
                        name = "Antik Kentler",
                        description = "Tarihin tozlu sayfalarında bir keşif gezisi.",
                        icon = "🏛️",
                        color = 0xFFFF9100.toInt(), // Vibrant Orange
                        questionCount = historyCount
                    ),
                    QuestionCategory(
                        code = "GENERAL",
                        name = "Genel Kültür",
                        description = "Her telden, her yerden karışık sorular.",
                        icon = "📚",
                        color = 0xFF00E676.toInt(), // Vibrant Green
                        questionCount = generalCount
                    ),
                    QuestionCategory(
                        code = "CULTURE_ART",
                        name = "Sanat ve Kültür",
                        description = "Resimden müziğe, heykelden sinemaya.",
                        icon = "🎨",
                        color = 0xFFD500F9.toInt(), // Vibrant Purple
                        questionCount = 10,
                        isLocked = true,
                        requiredLevel = 10
                    ),
                    QuestionCategory(
                        code = "SPORTS_GEEK",
                        name = "Spor Dünyası",
                        description = "Rekorlar, şampiyonlar ve efsane anlar.",
                        icon = "🏆",
                        color = 0xFF00B0FF.toInt(), // Cyan
                        questionCount = 15,
                        isLocked = true,
                        requiredLevel = 15
                    )
                )
                
                _categories.value = categoryList
                
            } catch (e: Exception) {
                android.util.Log.e("CategoryViewModel", "Kategori yükleme hatası: ${e.message}", e)
                _categories.value = emptyList()
            }
        }
    }

    /**
     * Belirli bir kategorideki soruları getirir
     */
    suspend fun getQuestionsForCategory(categoryCode: String): Int {
        return try {
            val questions = hybridRepository.getQuestionsByCategory(categoryCode)
            questions.size
        } catch (e: Exception) {
            0
        }
    }
}
