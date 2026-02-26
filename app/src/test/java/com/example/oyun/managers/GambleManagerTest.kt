package com.example.oyun.managers

import org.junit.Assert.*
import org.junit.Test

class GambleManagerTest {

    @Test
    fun `gambleResult should return double if player wins`() {
        val manager = GambleManager()
        val currentEarnings = 100
        
        // Kazanma durumunu simüle edelim (şans faktörünü mock'lamadan önce sabit bir kazanma testi)
        val result = manager.calculateGambleResult(currentEarnings, isWin = true)
        
        assertEquals(200, result)
    }

    @Test
    fun `gambleResult should return zero if player loses`() {
        val manager = GambleManager()
        val currentEarnings = 100
        
        // Kaybetme durumunu simüle edelim
        val result = manager.calculateGambleResult(currentEarnings, isWin = false)
        
        assertEquals(0, result)
    }
    
    @Test
    fun `random gamble should be 50-50 across many trials`() {
        val manager = GambleManager()
        var wins = 0
        val trials = 1000
        
        repeat(trials) {
            if (manager.playGamble(100) > 0) wins++
        }
        
        // 1000 denemede %50 civarı (örneğin %40-%60 arası) kazanma olmalı
        assertTrue(wins in 400..600)
    }
}
