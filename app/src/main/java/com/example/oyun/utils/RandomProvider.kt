package com.example.oyun.utils

import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

interface RandomProvider {
    fun nextBoolean(): Boolean
    fun nextInt(until: Int): Int
}

@Singleton
class DefaultRandomProvider @Inject constructor() : RandomProvider {
    override fun nextBoolean(): Boolean = Random.nextBoolean()
    override fun nextInt(until: Int): Int = Random.nextInt(until)
}
