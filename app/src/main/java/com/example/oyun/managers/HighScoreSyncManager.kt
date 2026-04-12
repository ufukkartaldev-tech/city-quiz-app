package com.example.oyun.managers

import android.util.Log
import com.example.oyun.data.HighScore
import com.example.oyun.data.HighScoreDao
import com.example.oyun.data.remote.HighScoreRemoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HighScoreSyncManager @Inject constructor(
    private val highScoreDao: HighScoreDao,
    private val remoteRepo: HighScoreRemoteRepository
) {

    /**
     * Bekleyen (senkronize edilmemiş) skorları yerel DB'den alıp Firebase'e gönderir.
     */
    suspend fun syncPendingScores() = withContext(Dispatchers.IO) {
        val pendingScores = try {
            highScoreDao.getUnsyncedScores()
        } catch (e: Exception) {
            Log.e("HighScoreSync", "Error fetching unsynced scores: ${e.message}")
            return@withContext
        }

        if (pendingScores.isEmpty()) return@withContext

        pendingScores.forEach { localScore ->
            val result = remoteRepo.uploadHighScore(localScore)
            if (result.isSuccess) {
                // Başarılıysa yerel DB'de sadece durumu güncelle
                highScoreDao.updateSyncStatus(localScore.id, true)
                Log.d("HighScoreSync", "Successfully synced: ${localScore.userName}")
            } else {
                Log.e("HighScoreSync", "Failed to sync: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    /**
     * Kullanıcının altın bakiyesini bulutla senkronize eder. ☁️💰
     */
    suspend fun syncCoins(userName: String, coins: Int) = withContext(Dispatchers.IO) {
        if (userName == "Misafir") return@withContext
        
        Log.d("HighScoreSync", "Syncing coins for $userName: $coins")
        remoteRepo.updateUserCoins(userName, coins)
    }
}
