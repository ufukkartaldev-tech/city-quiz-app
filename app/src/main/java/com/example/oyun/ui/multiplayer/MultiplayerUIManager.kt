package com.example.oyun.ui.multiplayer

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.View
import android.view.animation.AnimationUtils
import androidx.core.content.ContextCompat
import com.example.oyun.R
import com.example.oyun.data.MultiplayerQuestion
import com.example.oyun.databinding.ActivityMultiplayerGameBinding

/**
 * Multiplayer UI güncellemelerini yöneten sınıf.
 * Gümüşhane Usulü: Hareketli, Şeffaf ve Premium! 🦾🎭🎬✨💎🍿
 */
class MultiplayerUIManager(
    private val context: Context,
    private val binding: ActivityMultiplayerGameBinding
) {

    fun showWaitingForOpponent() {
        binding.questionText.text = context.getString(R.string.waiting_opponent)
        binding.timerText.visibility = View.GONE
        setAnswerButtonsEnabled(false)
    }

    fun displayQuestion(question: MultiplayerQuestion, questionIndex: Int) {
        // Yeni soruyu sahneye al 🦾🎬
        val anim = AnimationUtils.loadAnimation(context, R.anim.slide_in_right)
        binding.questionCard.startAnimation(anim)

        binding.questionNumberText.text = "Soru ${questionIndex + 1}/10"
        binding.questionText.text = question.questionText
        binding.answerButton1.text = question.options[0]
        binding.answerButton2.text = question.options[1]
        binding.answerButton3.text = question.options[2]
        binding.answerButton4.text = question.options[3]
        
        binding.timerText.visibility = View.VISIBLE
        setAnswerButtonsEnabled(true)
        resetButtonVisibility()
        resetButtonColors()
    }

    fun showCorrectAnswer(selectedIndex: Int, score: Int) {
        getButtonByIndex(selectedIndex)?.backgroundTintList = ColorStateList.valueOf(Color.GREEN)
        
        // Zafer efekti ✨💰
        binding.playersCard.startAnimation(AnimationUtils.loadAnimation(context, R.anim.reward_reveal))
    }

    fun showWrongAnswer(selectedIndex: Int, correctIndex: Int) {
        getButtonByIndex(selectedIndex)?.backgroundTintList = ColorStateList.valueOf(Color.RED)
        getButtonByIndex(correctIndex)?.backgroundTintList = ColorStateList.valueOf(Color.GREEN)
            
        // Sarsıntı efekti ❌🧠
        binding.questionCard.startAnimation(AnimationUtils.loadAnimation(context, R.anim.shake))
    }

    private fun getButtonByIndex(index: Int) = when(index) {
        0 -> binding.answerButton1
        1 -> binding.answerButton2
        2 -> binding.answerButton3
        3 -> binding.answerButton4
        else -> null
    }

    private fun resetButtonColors() {
        val defaultList = ColorStateList.valueOf(
            ContextCompat.getColor(context, R.color.glass_white)
        )
        binding.answerButton1.backgroundTintList = defaultList
        binding.answerButton2.backgroundTintList = defaultList
        binding.answerButton3.backgroundTintList = defaultList
        binding.answerButton4.backgroundTintList = defaultList
    }

    fun showGameFinished() {
        // "Gümüşhane Esnafı gibi dükkânı toplama, rakibi bekle!" 🦾🍿
        binding.questionText.text = context.getString(R.string.all_questions_finished)
        binding.questionNumberText.text = "TAMAMLANDI ✅"
        
        // Soru kartına bir parıltı verelim ki bittiği belli olsun ✨💎
        binding.questionCard.startAnimation(AnimationUtils.loadAnimation(context, R.anim.reward_reveal))
        
        hideAnswerButtons()
        binding.timerText.visibility = View.GONE
    }

    fun updatePlayerScores(
        myName: String,
        myScore: Int,
        opponentName: String,
        opponentScore: Int
    ) {
        binding.player1Name.text = myName
        binding.player1Score.text = myScore.toString()
        binding.player2Name.text = opponentName
        binding.player2Score.text = opponentScore.toString()
    }

    fun showOpponentFinishedLabel() {
        if (binding.player2Status.visibility != View.VISIBLE) {
            binding.player2Status.visibility = View.VISIBLE
            // Rakip bitirince bir parıltı verelim gaza gelsin oyuncu 🦾💎
            binding.player2Status.startAnimation(AnimationUtils.loadAnimation(context, R.anim.reward_reveal))
        }
    }

    fun setAnswerButtonsEnabled(enabled: Boolean) {
        binding.answerButton1.isEnabled = enabled
        binding.answerButton2.isEnabled = enabled
        binding.answerButton3.isEnabled = enabled
        binding.answerButton4.isEnabled = enabled
    }

    fun areAnswerButtonsEnabled(): Boolean {
        return binding.answerButton1.isEnabled
    }

    private fun hideAnswerButtons() {
        binding.answerButton1.visibility = View.INVISIBLE
        binding.answerButton2.visibility = View.INVISIBLE
        binding.answerButton3.visibility = View.INVISIBLE
        binding.answerButton4.visibility = View.INVISIBLE
    }

    private fun resetButtonVisibility() {
        binding.answerButton1.visibility = View.VISIBLE
        binding.answerButton2.visibility = View.VISIBLE
        binding.answerButton3.visibility = View.VISIBLE
        binding.answerButton4.visibility = View.VISIBLE
    }
}
