package com.example.oyun.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "high_scores")
data class HighScore(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userName: String,
    val score: Int,
    val correctAnswers: Int = 0,
    val totalQuestions: Int = 0,
    val level: Int = 1,
    val timestamp: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)


