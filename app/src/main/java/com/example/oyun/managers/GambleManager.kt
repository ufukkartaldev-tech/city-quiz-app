package com.example.oyun.managers

import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class GambleManager @Inject constructor() {

    /**
     * Rastgele bir sonuçla kumar oynatır.
     * @return Yeni kazanç (ya 2 katı ya da 0)
     */
    fun playGamble(currentAmount: Int): Int {
        val isWin = Random.nextBoolean() // %50 Şans
        return calculateGambleResult(currentAmount, isWin)
    }

    /**
     * Mantığı test edilebilir kılmak için sonucu hesaplayan yardımcı fonksiyon
     */
    fun calculateGambleResult(amount: Int, isWin: Boolean): Int {
        return if (isWin) amount * 2 else 0
    }
}
