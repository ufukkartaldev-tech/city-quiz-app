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
    private val hybridRepository: HybridQuestionRepository,
    private val profileManager: com.example.oyun.ui.main.ProfileManager
) : ViewModel() {

    private val _categories = MutableStateFlow<List<QuestionCategory>>(emptyList())
    val categories: StateFlow<List<QuestionCategory>> = _categories.asStateFlow()

    private val _categoryStats = MutableStateFlow<Map<String, Int>>(emptyMap())
    val categoryStats: StateFlow<Map<String, Int>> = _categoryStats.asStateFlow()

    /**
     * Kategorileri yükler 🦾
     */
    fun loadCategories() {
        viewModelScope.launch {
            try {
                // Tüm soruları al
                val allQuestions = hybridRepository.getAllQuestions()
                val currentLevel = profileManager.getCurrentLevel()
                
                // Her kategorideki soru sayısını hesapla
                val stats = allQuestions.groupBy { it.category }
                    .mapValues { it.value.size }
                
                _categoryStats.value = stats
                
                // Kategori listesini oluştur
                val trCities = listOf("İstanbul", "Ankara", "İzmir", "Antalya", "Konya", "Gaziantep", "Denizli", "Bursa", "Adana")
                val worldCities = listOf("Paris", "Londra", "Tokyo", "Berlin", "Roma", "New York", "Moskova", "Madrid", "Atina", "Seul", "Pekin")
                val historyThemes = listOf("Antik", "Efes", "Pompeii", "Piramit", "Kapadokya", "Müze", "Saray", "Tarih")
                
                val trCount = allQuestions.count { it.category == "TR_CITIES" }
                val worldCount = allQuestions.count { it.category == "WORLD_CITIES" }
                val historyCount = allQuestions.count { it.category == "HISTORY_ANTIQUE" }
                val artCount = allQuestions.count { it.category == "CULTURE_ART" }
                val sportsCount = allQuestions.count { it.category == "SPORTS_GEEK" }
                val generalCount = allQuestions.count { it.category == "GENERAL" }

                val categoryList = listOf(
                    createCategory("TR_CITIES", "Türkiye Şehirleri", "7 bölge, 81 il ve eşsiz kültürel mirasımız.", "🇹🇷", 0xFFFF1744.toInt(), trCount),
                    createCategory("WORLD_CITIES", "Dünya Başkentleri", "Kıtalar arası yolculuğa çıkmaya hazır mısın?", "🌍", 0xFF2979FF.toInt(), worldCount),
                    createCategory("HISTORY_ANTIQUE", "Antik Kentler", "Tarihin tozlu sayfalarında bir keşif gezisi.", "🏛️", 0xFFFF9100.toInt(), historyCount),
                    createCategory("GENERAL", "Genel Kültür", "Her telden, her yerden karışık sorular.", "📚", 0xFF00E676.toInt(), generalCount),
                    createCategory("CULTURE_ART", "Sanat ve Kültür", "Resimden müziğe, heykelden sinemaya.", "🎨", 0xFFD500F9.toInt(), artCount, requiredLevel = 10),
                    createCategory("SPORTS_GEEK", "Spor Dünyası", "Rekorlar, şampiyonlar ve efsane anlar.", "🏆", 0xFF00B0FF.toInt(), sportsCount, requiredLevel = 15)
                )
                
                _categories.value = categoryList
                
            } catch (e: Exception) {
                android.util.Log.e("CategoryViewModel", "Kategori yükleme hatası: ${e.message}", e)
                _categories.value = emptyList()
            }
        }
    }

    /**
     * Kategori oluştururken kilit durumunu otomatik hesaplar 🦾🔐
     */
    private fun createCategory(
        code: String, 
        name: String, 
        desc: String, 
        icon: String, 
        color: Int, 
        count: Int, 
        requiredLevel: Int = 1
    ): QuestionCategory {
        // Eğer Seviye yeterliyse VEYA Market'ten paketi almışsa kilit açılır 🗝️
        val isUnlockedByLevel = profileManager.getCurrentLevel() >= requiredLevel
        val isUnlockedByPurchase = profileManager.isPackUnlocked(code)
        
        return QuestionCategory(
            code = code,
            name = name,
            description = desc,
            icon = icon,
            color = color,
            questionCount = count,
            isLocked = !isUnlockedByLevel && !isUnlockedByPurchase,
            requiredLevel = requiredLevel
        )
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
