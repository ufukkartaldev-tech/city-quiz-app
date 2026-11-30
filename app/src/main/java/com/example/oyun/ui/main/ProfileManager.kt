package com.example.oyun.ui.main

import android.content.SharedPreferences
import android.util.Log
import com.example.oyun.data.QuestionManager
import com.example.oyun.data.remote.AuthRepository
import com.example.oyun.managers.HighScoreSyncManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Joker tiplerini sağlama alan enum
 */
enum class JokerType { 
    FIFTY_FIFTY, 
    SKIP, 
    GAIN_LIFE 
}

typealias JokerCounts = ProfileManager.JokerCounts

/**
 * Profil, seviye ve kaynak yönetimini sağlayan sınıf
 * Gümüşhane ilkelerine dayalı "Zırhlı" (Armored) tasarım.
 */
class ProfileManager(
    private val prefs: SharedPreferences,
    private val authRepository: AuthRepository,
    private val questionManager: QuestionManager,
    private val syncManager: HighScoreSyncManager
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        private const val PKG = "profile_"
        fun keyLevel(user: String) = "${PKG}${user}_current_level"
        fun keyCoins(user: String) = "${PKG}${user}_coins"
        fun keyScore(user: String) = "${PKG}${user}_score"
        fun keyLives(user: String) = "${PKG}${user}_lives"
        fun keyQuestionsAnswered(user: String) = "${PKG}${user}_questions_answered"
        fun keyTotalQuestionsAnswered(user: String) = "${PKG}${user}_total_questions_answered"
        fun keyCorrectAnswers(user: String) = "${PKG}${user}_correct_answers"
        fun keyTotalQuestions(user: String) = "${PKG}${user}_lifetime_questions"
        fun keyTotalCorrect(user: String) = "${PKG}${user}_lifetime_correct"
        fun keyHighestScore(user: String) = "${PKG}${user}_highest_score"
        fun keyLifetimeCoins(user: String) = "${PKG}${user}_lifetime_coins"
        
        fun keyMultiplayerWins(user: String) = "${PKG}${user}_mp_wins"
        fun keyMultiplayerLosses(user: String) = "${PKG}${user}_mp_losses"
        fun keyMultiplayerDraws(user: String) = "${PKG}${user}_mp_draws"

        fun keyPack(user: String, packId: String) = "${PKG}${user}_pack_unlocked_${packId}"
        fun keyRemoveAds(user: String) = "${PKG}${user}_ads_removed"
        
        fun keyJokerFifty(user: String) = "${PKG}${user}_joker_fifty"
        fun keyJokerSkip(user: String) = "${PKG}${user}_joker_skip"
        fun keyJokerLife(user: String) = "${PKG}${user}_joker_life"
    }

    fun getPrefs(): SharedPreferences = prefs

    fun isAdsRemoved(): Boolean {
        return prefs.getBoolean(keyRemoveAds(getActiveUser()), false)
    }

    fun removeAds() {
        prefs.edit().putBoolean(keyRemoveAds(getActiveUser()), true).apply()
    }

    /**
     * Kullanıcı adını güvenli bir şekilde alır.
     * Eğer kullanıcı yoksa veya boşsa "Misafir" (Anonim) döner.
     */
    fun getActiveUser(): String {
        val user = authRepository.getUserDisplayName()
        return if (user.isNullOrEmpty()) "Misafir" else user
    }

    fun getActiveUserDisplayName(): String = getActiveUser()

    fun getCurrentLevel(): Int {
        val user = getActiveUser()
        val key = keyLevel(user)
        var level = prefs.getInt(key, 1)

        // Savunmacı Programlama: Seviye geçerli mi?
        if (level < 1 || !questionManager.hasQuestionsForLevel(level)) {
            level = 1
            prefs.edit().putInt(key, 1).apply()
        }
        return level
    }

    /**
     * Checks whether the active user has an in-progress saved game.
     */
    fun hasSavedGame(): Boolean {
        val user = getActiveUser()
        val currentLevel = getCurrentLevel()
        val score = prefs.getInt(keyScore(user), 0)
        val lives = prefs.getInt(keyLives(user), 3)
        return currentLevel > 1 || score > 0 || lives != 3
    }

    fun getCoins(): Int {
        return prefs.getInt(keyCoins(getActiveUser()), 0)
    }

    /**
     * Altın ekleme - Senkronize bir yaklaşımla (Local app context için)
     */
    fun addCoins(amount: Int) {
        if (amount <= 0) return
        val user = getActiveUser()
        val key = keyCoins(user)
        
        // Race condition riskini azaltmak için okuma ve yazma arasında minimum süre
        val current = prefs.getInt(key, 0)
        val newAmount = current + amount
        prefs.edit().putInt(key, newAmount).apply()
        
        // Sunucuya yedekle ☁️💎
        scope.launch {
            try {
                syncManager.syncCoins(user, newAmount)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ProfileManager", "Failed to sync coins for user $user", e)
            }
        }
    }

    fun spendCoins(amount: Int): Boolean {
        if (amount <= 0) return true
        val user = getActiveUser()
        val key = keyCoins(user)
        val current = prefs.getInt(key, 0)
        
        return if (current >= amount) {
            prefs.edit().putInt(key, current - amount).apply()
            true
        } else {
            false
        }
    }

    /**
     * İstatistikleri Güncelle 📈
     */
    fun updateStats(questionsAnswered: Int, correctAnswers: Int, score: Int) {
        val user = getActiveUser()
        val editor = prefs.edit()
        
        // Lifetime Questions
        val totalQ = prefs.getInt(keyTotalQuestions(user), 0) + questionsAnswered
        editor.putInt(keyTotalQuestions(user), totalQ)
        
        // Lifetime Correct
        val totalC = prefs.getInt(keyTotalCorrect(user), 0) + correctAnswers
        editor.putInt(keyTotalCorrect(user), totalC)
        
        // Highest Score
        val currentHigh = prefs.getInt(keyHighestScore(user), 0)
        if (score > currentHigh) {
            editor.putInt(keyHighestScore(user), score)
        }
        
        editor.apply()
    }

    fun recordMultiplayerResult(result: String) { // "win", "loss", "draw"
        val user = getActiveUser()
        val key = when(result) {
            "win" -> keyMultiplayerWins(user)
            "loss" -> keyMultiplayerLosses(user)
            "draw" -> keyMultiplayerDraws(user)
            else -> return
        }
        val current = prefs.getInt(key, 0)
        prefs.edit().putInt(key, current + 1).apply()
    }

    fun getProfileStats(): ProfileStats {
        val user = getActiveUser()
        return ProfileStats(
            totalQuestions = prefs.getInt(keyTotalQuestions(user), 0),
            totalCorrect = prefs.getInt(keyTotalCorrect(user), 0),
            highestScore = prefs.getInt(keyHighestScore(user), 0),
            mpWins = prefs.getInt(keyMultiplayerWins(user), 0),
            mpLosses = prefs.getInt(keyMultiplayerLosses(user), 0),
            mpDraws = prefs.getInt(keyMultiplayerDraws(user), 0),
            currentLevel = getCurrentLevel(),
            currentCoins = getCoins()
        )
    }

    data class ProfileStats(
        val totalQuestions: Int,
        val totalCorrect: Int,
        val highestScore: Int,
        val mpWins: Int,
        val mpLosses: Int,
        val mpDraws: Int,
        val currentLevel: Int,
        val currentCoins: Int
    ) {
        val accuracy: Int get() = if (totalQuestions > 0) (totalCorrect * 100) / totalQuestions else 0
        val totalGamesMp: Int get() = mpWins + mpLosses + mpDraws
    }

    /**
     * Joker kullanımı - Tip güvenli (Type-safe)
     */
    fun useJoker(type: JokerType): Boolean {
        val user = getActiveUser()
        val key = when (type) {
            JokerType.FIFTY_FIFTY -> keyJokerFifty(user)
            JokerType.SKIP -> keyJokerSkip(user)
            JokerType.GAIN_LIFE -> keyJokerLife(user)
        }
        
        val count = prefs.getInt(key, 0)
        return if (count > 0) {
            prefs.edit().putInt(key, count - 1).apply()
            true
        } else {
            false
        }
    }

    fun getJokerCounts(): JokerCounts {
        val user = getActiveUser()
        return JokerCounts(
            fiftyFifty = prefs.getInt(keyJokerFifty(user), 0),
            skip = prefs.getInt(keyJokerSkip(user), 0),
            gainLife = prefs.getInt(keyJokerLife(user), 0)
        )
    }

    fun addJoker(type: JokerType, amount: Int = 1) {
        if (amount <= 0) return
        val user = getActiveUser()
        val key = when (type) {
            JokerType.FIFTY_FIFTY -> keyJokerFifty(user)
            JokerType.SKIP -> keyJokerSkip(user)
            JokerType.GAIN_LIFE -> keyJokerLife(user)
        }
        val current = prefs.getInt(key, 0)
        prefs.edit().putInt(key, current + amount).apply()
    }

    fun addJokerRewards(fiftyFifty: Int, skip: Int, gainLife: Int) {
        // reuse addJoker for all types
        if (fiftyFifty > 0) addJoker(JokerType.FIFTY_FIFTY, fiftyFifty)
        if (skip > 0) addJoker(JokerType.SKIP, skip)
        if (gainLife > 0) addJoker(JokerType.GAIN_LIFE, gainLife)
    }

    /**
     * Joker sayısını doğrudan set eder (Oyun sonu senkronizasyonu için) 🦾
     */
    fun setJokerCount(type: JokerType, count: Int) {
        val user = getActiveUser()
        val key = when (type) {
            JokerType.FIFTY_FIFTY -> keyJokerFifty(user)
            JokerType.SKIP -> keyJokerSkip(user)
            JokerType.GAIN_LIFE -> keyJokerLife(user)
        }
        prefs.edit().putInt(key, count.coerceAtLeast(0)).apply()
    }

    /**
     * Seviyeyi doğrudan set eder (Hile veya özel durumlar hariç ilerleme için) 🛡️
     */
    fun updateCurrentLevel(level: Int) {
        val user = getActiveUser()
        prefs.edit().putInt(keyLevel(user), level.coerceAtLeast(1)).apply()
    }


    /**
     * Şehir Paketi kilidini açar 🔓
     */
    /**
     * Seviyenin açık olup olmadığını kontrol eder.
     * Hem ilerlemeye (level) hem de satın alınan paketlere bakar. 🛡️🔐
     */
    fun isLevelUnlocked(level: Int): Boolean {
        if (level <= 1) return true
        
        // 1. İlerleme kontrolü (Kullanıcının ulaştığı seviye)
        val isProgressUnlocked = getCurrentLevel() >= level
        if (isProgressUnlocked) return true
        
        // 2. Satın alma kontrolü (Marketten paket alınmış mı?)
        val isPurchased = isPackUnlocked("Level_$level")
        
        return isPurchased
    }

    fun unlockPack(packId: String) {
        if (packId.isBlank()) return
        val user = getActiveUser()
        prefs.edit().putBoolean(keyPack(user, packId), true).apply()
    }

    /**
     * Şehir Paketi açık mı? 🗝️
     */
    fun isPackUnlocked(packId: String): Boolean {
        if (packId.isBlank()) return true
        val user = getActiveUser()
        return prefs.getBoolean(keyPack(user, packId), false)
    }

    data class JokerCounts(val fiftyFifty: Int, val skip: Int, val gainLife: Int)
}
