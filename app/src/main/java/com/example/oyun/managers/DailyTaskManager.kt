package com.example.oyun.managers

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.widget.Toast
import com.example.oyun.data.DailyTask
import com.example.oyun.data.DailyTaskData
import com.example.oyun.ui.main.ProfileManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyTaskManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefs: SharedPreferences,
    private val profileManager: ProfileManager
) {

    private var activeUser = "Misafir"

    // Günlük görevler (her gün aynı görevler)
    private val baseDailyTasks: List<DailyTask> by lazy {
        DailyTaskData.dailyTasks
    }

    init {
        activeUser = prefs.getString("last_active_user", null) ?: profileManager.getActiveUser()
        checkDailyReset()
    }

    companion object {
        const val LAST_RESET_DATE_KEY = "last_daily_reset_date"
        
        fun keyProgress(user: String, taskId: Int) = "daily_${user}_${taskId}_progress"
        fun keyCompleted(user: String, taskId: Int) = "daily_${user}_${taskId}_completed"
    }

    // Günlük reset kontrolü
    private fun checkDailyReset() {
        val today = System.currentTimeMillis() / (1000 * 60 * 60 * 24)
        val lastReset = prefs.getLong(LAST_RESET_DATE_KEY, 0)

        if (today != lastReset) {
            resetDailyTasks()
            prefs.edit().putLong(LAST_RESET_DATE_KEY, today).commit()
        }
    }

    // Günlük görevleri sıfırla - Null safe
    private fun resetDailyTasks() {
        try {
            activeUser = prefs.getString("last_active_user", null) ?: profileManager.getActiveUser()
            val editor = prefs.edit()
            baseDailyTasks.forEach { task ->
                editor.putInt(keyProgress(activeUser, task.id), 0)
                editor.putBoolean(keyCompleted(activeUser, task.id), false)
            }
            editor.commit()
            Log.d("DailyTaskManager", "Günlük görevler sıfırlandı")
        } catch (e: Exception) {
            Log.e("DailyTaskManager", "Görevler sıfırlanırken hata: ${e.message}")
        }
    }

    // Mevcut günlük görevleri getir - Null safe
    fun getDailyTasks(): List<DailyTask> {
        return try {
            baseDailyTasks.map { baseTask ->
                val progress = prefs.getInt(keyProgress(activeUser, baseTask.id), 0)
                val isCompleted = prefs.getBoolean(keyCompleted(activeUser, baseTask.id), false)

                baseTask.copy(
                    progress = progress,
                    isCompleted = isCompleted
                )
            }
        } catch (e: Exception) {
            Log.e("DailyTaskManager", "Görevler alınırken hata: ${e.message}")
            emptyList()
        }
    }

    // Görev ilerlemesi güncelle
    private fun updateTaskProgress(taskId: Int, increment: Int = 1) {
        try {
            val task = baseDailyTasks.find { it.id == taskId } ?: return
            val progressKey = keyProgress(activeUser, taskId)
            val completedKey = keyCompleted(activeUser, taskId)
            
            val currentProgress = prefs.getInt(progressKey, 0)
            val isCompleted = prefs.getBoolean(completedKey, false)

            if (!isCompleted) {
                val newProgress = (currentProgress + increment).coerceAtMost(task.maxProgress)
                prefs.edit().putInt(progressKey, newProgress).apply()

                Log.d("DailyTaskManager", "Görev $taskId: $currentProgress -> $newProgress")

                // Görev tamamlandı mı kontrol et
                if (newProgress >= task.maxProgress) {
                    completeTask(taskId, task.reward)
                }
            }
        } catch (e: Exception) {
            Log.e("DailyTaskManager", "Görev güncellenirken hata: ${e.message}")
        }
    }

    // Görev tamamlandığında ödül ver
    private fun completeTask(taskId: Int, reward: String) {
        try {
            prefs.edit().putBoolean(keyCompleted(activeUser, taskId), true).apply()

            // Joker ödülü ver
            val rewardAmount = reward.filter { it.isDigit() }.toIntOrNull() ?: 1

            // Gümüşhane Usulü: Tekrarlayan koddan kaçın! ProfileManager'ın zırhlı fonksiyonunu kullan.
            profileManager.addJokerRewards(
                fiftyFifty = rewardAmount,
                skip = rewardAmount,
                gainLife = rewardAmount
            )

            // Görev adını bul ve bildirim göster
            val task = baseDailyTasks.find { it.id == taskId }
            task?.let {
                Toast.makeText(context, "✅ Günlük görev tamamlandı: ${it.title}\n🎁 ${reward} kazandın!", Toast.LENGTH_LONG).show()
            }

            Log.d("DailyTaskManager", "Görev $taskId tamamlandı, $rewardAmount joker seti verildi")
        } catch (e: Exception) {
            Log.e("DailyTaskManager", "Görev tamamlanırken hata: ${e.message}")
        }
    }

    // Game event'leri için public fonksiyonlar
    fun onGameCompleted(usedJokers: Boolean) {
        updateTaskProgress(1) // Oyuncu görevi
        if (!usedJokers) {
            updateTaskProgress(3) // Saf Yetenek görevi
        }
    }

    fun onCorrectAnswer() {
        updateTaskProgress(2) // Bilgin görevi
    }

    fun onStreak(streakCount: Int) {
        if (streakCount >= 3) {
            updateTaskProgress(4) // Seri Katili görevi
        }
    }
}