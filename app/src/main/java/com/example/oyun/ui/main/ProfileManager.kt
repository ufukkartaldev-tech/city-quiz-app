package com.example.oyun.ui.main

import android.content.SharedPreferences
import com.example.oyun.data.QuestionManager
import com.example.oyun.data.remote.AuthRepository

/**
 * Profil ve seviye yönetimini sağlayan sınıf
 */
class ProfileManager(
    private val prefs: SharedPreferences,
    private val authRepository: AuthRepository,
    private val questionManager: QuestionManager
) {

    companion object {
        private const val PKG = "profile_"
        fun keyLevel(user: String) = "${PKG}${user}_current_level"
        fun keyCoins(user: String) = "${PKG}${user}_coins"
        fun keyJokerFifty(user: String) = "${PKG}${user}_joker_fiftyfifty_count"
        fun keyJokerSkip(user: String) = "${PKG}${user}_joker_skip_count"
        fun keyJokerLife(user: String) = "${PKG}${user}_joker_gainlife_count"
    }

    private fun getActiveUser(): String = authRepository.getUserDisplayName()

    fun getActiveUserDisplayName(): String {
        return authRepository.getUserDisplayName()
    }

    fun getCurrentLevel(): Int {
        val user = getActiveUser()
        val key = keyLevel(user)
        var level = prefs.getInt(key, 1)

        if (level < 1 || !questionManager.hasQuestionsForLevel(level)) {
            level = 1
            prefs.edit().putInt(key, 1).apply()
        }
        return level
    }

    fun getCoins(): Int {
        return prefs.getInt(keyCoins(getActiveUser()), 0)
    }

    fun addCoins(amount: Int) {
        val user = getActiveUser()
        val current = getCoins()
        prefs.edit().putInt(keyCoins(user), current + amount).apply()
    }

    fun spendCoins(amount: Int): Boolean {
        val current = getCoins()
        if (current >= amount) {
            prefs.edit().putInt(keyCoins(getActiveUser()), current - amount).apply()
            return true
        }
        return false
    }

    fun useJoker(type: String): Boolean {
        val user = getActiveUser()
        val key = when (type) {
            "fifty_fifty" -> keyJokerFifty(user)
            "skip" -> keyJokerSkip(user)
            "gain_life" -> keyJokerLife(user)
            else -> return false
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

    fun addJokerRewards(fiftyFifty: Int, skip: Int, gainLife: Int) {
        val user = getActiveUser()
        val current = getJokerCounts()

        prefs.edit().apply {
            putInt(keyJokerFifty(user), current.fiftyFifty + fiftyFifty)
            putInt(keyJokerSkip(user), current.skip + skip)
            putInt(keyJokerLife(user), current.gainLife + gainLife)
            apply()
        }
    }

    data class JokerCounts(val fiftyFifty: Int, val skip: Int, val gainLife: Int)
}
