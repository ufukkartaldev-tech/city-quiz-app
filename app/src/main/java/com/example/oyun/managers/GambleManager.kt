package com.example.oyun.managers

import com.example.oyun.utils.RandomProvider
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GambleManager @Inject constructor(
    private val randomProvider: RandomProvider
) {

    /**
     * Rastgele bir sonuçla kumar oynatır.
     * @return Yeni kazanç (ya 2 katı ya da 0)
     */
    fun playGamble(currentAmount: Int): Int {
        val isWin = randomProvider.nextBoolean()
        return if (isWin) currentAmount * 2 else 0
    }
}
