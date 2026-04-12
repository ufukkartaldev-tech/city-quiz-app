package com.example.oyun.data

import android.content.Context
import android.util.Log
import com.example.oyun.data.local.CachedQuestion
import com.example.oyun.data.local.CachedQuestionDao
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.InputStreamReader
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hybrid Question Repository
 * 
 * Strateji:
 * 1. Uygulama açılışında JSON'dan (assets) temel soruları yükle
 * 2. Arka planda Firestore'dan güncel soruları indir (level 20+)
 * 3. İndirilen soruları Room Database'e kaydet
 * 4. Oyun her zaman önce Room'dan, yoksa JSON'dan oku
 */
@Singleton
class HybridQuestionRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cachedQuestionDao: CachedQuestionDao,
    private val firestore: FirebaseFirestore,
    private val gson: Gson
) {
    
    companion object {
        private const val TAG = "HybridQuestionRepo"
        private const val FIRESTORE_SYNC_LEVEL = 20 // 20. seviyeden sonrası Firestore'dan
        private const val SYNC_INTERVAL_MS = 24 * 60 * 60 * 1000L // 24 saat
        private const val JSON_SEED_VERSION = 3 // JSON güncellendiğinde bu sayıyı artır
    }
    
    private val coroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isInitialized = false
    
    // ============================================
    // INITIALIZATION
    // ============================================
    
    /**
     * Repository'yi başlatır
     * 1. Veritabanını SQL'e taşır (JSON'dan Room'a seedleme)
     * 2. Arka planda Firestore sync başlatır
     */
    suspend fun initialize() {
        if (isInitialized) return
        
        withContext(Dispatchers.IO) {
            try {
                // 1. Veritabanını kontrol et ve gerekirse seedle
                seedDatabaseIfNeeded()
                
                // 2. Arka planda Firestore sync
                coroutineScope.launch {
                    syncFirestoreQuestions()
                }
                
                isInitialized = true
                Log.d(TAG, "✅ HybridQuestionRepository başarıyla başlatıldı")
            } catch (e: Exception) {
                Log.e(TAG, "❌ Initialize hatası: ${e.message}", e)
            }
        }
    }

    /**
     * Eğer veritabanı boşsa veya JSON versiyonu eskiyse JSON'dan soruları Room'a yükler
     */
    private suspend fun seedDatabaseIfNeeded() {
        val prefs = context.getSharedPreferences("quiz_prefs", Context.MODE_PRIVATE)
        val lastSeededVersion = prefs.getInt("json_seed_version", 0)
        val count = cachedQuestionDao.getQuestionCount()

        if (count == 0 || lastSeededVersion < JSON_SEED_VERSION) {
            Log.d(TAG, "🌱 Veritabanı seedleme başlatılıyor (Versiyon: $JSON_SEED_VERSION)...")
            val jsonWrappedQuestions = loadQuestionsFromJson()
            
            if (jsonWrappedQuestions.isNotEmpty()) {
                if (lastSeededVersion < JSON_SEED_VERSION) {
                    cachedQuestionDao.deleteAllQuestions() // Eski verileri temizle
                    Log.d(TAG, "🧹 Eski veriler temizlendi")
                }
                val cachedQuestions = jsonWrappedQuestions.flatMap { levelWrapper ->
                    levelWrapper.questions.mapIndexed { index, q ->
                        CachedQuestion(
                            id = (levelWrapper.level * 1000) + index + (if(q.theme == "TR_CITIES") 0 else if(q.theme == "WORLD_CITIES") 100 else 200), // More unique IDs
                            questionText = q.questionText,
                            optionA = q.options.getOrNull(0) ?: "",
                            optionB = q.options.getOrNull(1) ?: "",
                            optionC = q.options.getOrNull(2) ?: "",
                            optionD = q.options.getOrNull(3) ?: "",
                            correctAnswer = q.options.getOrNull(q.correctAnswerIndex) ?: "",
                            imageName = q.imageName,
                            level = levelWrapper.level,
                            category = q.theme ?: "GENERAL",
                            difficulty = "KOLAY",
                            explanation = "",
                            tags = "[]",
                            isFavorite = false,
                            lastAnsweredAt = 0L,
                            answerCorrectnessCount = 0,
                            points = 10,
                            timeLimit = levelWrapper.timeLimitSeconds + 10,
                            isVerified = true,
                            authorId = "system",
                            createdAt = System.currentTimeMillis(),
                            downloadedAt = System.currentTimeMillis(),
                            isFromFirestore = false
                        )
                    }
                }
                
                cachedQuestionDao.insertAll(cachedQuestions)
                prefs.edit().putInt("json_seed_version", JSON_SEED_VERSION).apply()
                Log.d(TAG, "✨ ${cachedQuestions.size} soru başarıyla veritabanına kaydedildi")
            }
        } else {
            Log.d(TAG, "ℹ️ SQL veritabanında zaten $count soru var, seedleme atlandı.")
        }
    }
    
    /**
     * JSON dosyasından soruları ham formatta yükler
     */
    private fun loadQuestionsFromJson(): List<JsonLevelWrapper> {
        return try {
            val inputStream = context.assets.open("questions.json")
            val reader = InputStreamReader(inputStream)
            val type = object : TypeToken<List<JsonLevelWrapper>>() {}.type
            val data: List<JsonLevelWrapper> = gson.fromJson(reader, type)
            reader.close()
            data
        } catch (e: Exception) {
            Log.e(TAG, "❌ JSON yükleme hatası: ${e.message}", e)
            emptyList()
        }
    }
    
    // ============================================
    // FIRESTORE SYNC
    // ============================================
    
    /**
     * Firestore'dan soruları senkronize eder
     */
    private suspend fun syncFirestoreQuestions() {
        try {
            val lastSync = cachedQuestionDao.getLastSyncTime(FIRESTORE_SYNC_LEVEL)
            val now = System.currentTimeMillis()
            
            if (lastSync != null && (now - lastSync) < SYNC_INTERVAL_MS) {
                return
            }
            
            val snapshot = firestore.collection("questions")
                .whereGreaterThanOrEqualTo("level", FIRESTORE_SYNC_LEVEL)
                .get()
                .await()
            
            val firestoreQuestions = snapshot.documents.mapNotNull { doc ->
                try {
                    doc.toObject(FirestoreQuestion::class.java)?.let { fq ->
                        CachedQuestion(
                            id = fq.id,
                            questionText = fq.questionText,
                            optionA = fq.optionA,
                            optionB = fq.optionB,
                            optionC = fq.optionC,
                            optionD = fq.optionD,
                            correctAnswer = fq.correctAnswer,
                            imageName = fq.imageName,
                            level = fq.level,
                            category = fq.category,
                            difficulty = fq.difficulty,
                            explanation = fq.explanation ?: "",
                            tags = gson.toJson(fq.tags ?: emptyList<String>()),
                            points = fq.points,
                            timeLimit = fq.timeLimit,
                            isVerified = fq.isVerified,
                            authorId = fq.authorId,
                            createdAt = fq.createdAt,
                            downloadedAt = now,
                            isFromFirestore = true
                        )
                    }
                } catch (e: Exception) {
                    null
                }
            }
            
            if (firestoreQuestions.isNotEmpty()) {
                cachedQuestionDao.insertQuestions(firestoreQuestions)
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Firestore sync hatası: ${e.message}")
        }
    }
    
    suspend fun forceSyncFirestore() {
        syncFirestoreQuestions()
    }
    
    // ============================================
    // QUESTION RETRIEVAL (ONLY SQL)
    // ============================================
    
    /**
     * SQL'den belirli bir level için soruları getirir
     */
    suspend fun getQuestionsForLevel(level: Int): List<HybridQuestion> {
        return withContext(Dispatchers.IO) {
            try {
                val cachedQuestions = cachedQuestionDao.getQuestionsByLevel(level)
                cachedQuestions.map { it.toHybridQuestion() }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Soru getirme hatası: ${e.message}")
                emptyList()
            }
        }
    }
    
    /**
     * SQL'den belirli bir level için soruları Flow olarak döner
     */
    fun getQuestionsForLevelFlow(level: Int): Flow<List<HybridQuestion>> {
        return cachedQuestionDao.getQuestionsByLevelFlow(level)
            .map { cachedQuestions ->
                cachedQuestions.map { it.toHybridQuestion() }
            }
    }
    
    /**
     * Tüm soruları SQL'den getirir
     */
    suspend fun getAllQuestions(): List<HybridQuestion> {
        return withContext(Dispatchers.IO) {
            cachedQuestionDao.getAllQuestions().map { it.toHybridQuestion() }
        }
    }
    
    /**
     * Belirli bir kategorideki soruları SQL'den getirir
     */
    suspend fun getQuestionsByCategory(category: String): List<HybridQuestion> {
        return withContext(Dispatchers.IO) {
            cachedQuestionDao.getQuestionsByCategory(category).map { it.toHybridQuestion() }
        }
    }
    
    // ============================================
    // STATISTICS
    // ============================================
    
    suspend fun getStatistics(): QuestionStatistics {
        return withContext(Dispatchers.IO) {
            val cachedCount = cachedQuestionDao.getQuestionCount()
            val firestoreCount = cachedQuestionDao.getFirestoreQuestionCount()
            
            QuestionStatistics(
                totalQuestions = cachedCount,
                cachedQuestions = cachedCount,
                firestoreQuestions = firestoreCount,
                jsonQuestions = 0, // Artık her şey SQL'de
                lastSyncTime = cachedQuestionDao.getLastSyncTime(FIRESTORE_SYNC_LEVEL)
            )
        }
    }
    
    suspend fun hasQuestionsForLevel(level: Int): Boolean {
        return cachedQuestionDao.hasQuestionsForLevel(level)
    }
    
    // ============================================
    // CACHE MANAGEMENT
    // ============================================
    
    suspend fun clearCache() {
        withContext(Dispatchers.IO) {
            cachedQuestionDao.deleteAllQuestions()
        }
    }
}

// ============================================
// JSON WRAPPERS (Seedleme için)
// ============================================

data class JsonLevelWrapper(
    val level: Int,
    val timeLimitSeconds: Int,
    val questions: List<JsonQuestion>
)

data class JsonQuestion(
    val questionText: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val imageName: String,
    val theme: String?
)

// ============================================
// DATA CLASSES
// ============================================

data class FirestoreQuestion(
    val id: Int = 0,
    val questionText: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctAnswer: String = "",
    val imageName: String = "",
    val level: Int = 1,
    val category: String = "GENERAL",
    val difficulty: String = "MEDIUM",
    val explanation: String? = null,
    val tags: List<String>? = null,
    val points: Int = 10,
    val timeLimit: Int = 30,
    val isVerified: Boolean = true,
    val authorId: String = "system",
    val createdAt: Long = 0
)

data class QuestionStatistics(
    val totalQuestions: Int,
    val cachedQuestions: Int,
    val firestoreQuestions: Int,
    val jsonQuestions: Int,
    val lastSyncTime: Long?
)

data class HybridQuestion(
    val id: Int,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctAnswer: String,
    val imageName: String,
    val level: Int,
    val category: String
)

fun CachedQuestion.toHybridQuestion(): HybridQuestion {
    return HybridQuestion(
        id = id,
        questionText = questionText,
        optionA = optionA,
        optionB = optionB,
        optionC = optionC,
        optionD = optionD,
        correctAnswer = correctAnswer,
        imageName = imageName,
        level = level,
        category = category
    )
}
