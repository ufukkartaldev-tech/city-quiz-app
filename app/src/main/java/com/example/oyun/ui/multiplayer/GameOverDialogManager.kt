package com.example.oyun.ui.multiplayer

import android.content.Context
import com.example.oyun.R
import com.example.oyun.data.GameRoom
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Multiplayer oyun sonu dialogunu yöneten sınıf
 * Gümüşhane Dayı Usulü: Adil, Şeffaf ve Premium! 🦾🏆💰
 */
class GameOverDialogManager(private val context: Context) {

    fun showGameOverDialog(
        room: GameRoom,
        localUserId: String,
        onReturnToMenu: (Int, String) -> Unit
    ) {
        val result = determineResult(room, localUserId)
        val scoreSummary = formatScoreSummary(room)
        
        val finalMessage = "${result.winnerText}\n\n$scoreSummary\n\n${result.rewardMessage}"

        MaterialAlertDialogBuilder(context)
            .setTitle(context.getString(R.string.game_over_title))
            .setMessage(finalMessage)
            .setPositiveButton(context.getString(R.string.return_menu)) { _, _ ->
                onReturnToMenu(result.rewardAmount, result.resultType)
            }
            .setCancelable(false)
            .show()
    }

    private data class ResultData(
        val winnerText: String,
        val rewardMessage: String,
        val rewardAmount: Int,
        val resultType: String
    )

    private fun determineResult(room: GameRoom, localUserId: String): ResultData {
        val myScore = if (room.hostId == localUserId) room.hostScore else room.guestScore
        val opponentScore = if (room.hostId == localUserId) room.guestScore else room.hostScore
        
        return when {
            myScore > opponentScore -> {
                val name = if (room.hostId == localUserId) room.hostName else (room.guestName ?: "Misafir")
                ResultData(
                    winnerText = context.getString(R.string.winner_format, name),
                    rewardMessage = context.getString(R.string.win_reward_msg, 100),
                    rewardAmount = 100,
                    resultType = "win"
                )
            }
            opponentScore > myScore -> {
                val opponentName = if (room.hostId == localUserId) (room.guestName ?: "Rakip") else room.hostName
                ResultData(
                    winnerText = context.getString(R.string.winner_format, opponentName),
                    rewardMessage = context.getString(R.string.loss_reward_msg, 20),
                    rewardAmount = 20,
                    resultType = "loss"
                )
            }
            else -> {
                ResultData(
                    winnerText = context.getString(R.string.draw),
                    rewardMessage = context.getString(R.string.draw_reward_msg, 50),
                    rewardAmount = 50,
                    resultType = "draw"
                )
            }
        }
    }

    private fun formatScoreSummary(room: GameRoom): String {
        return context.getString(
            R.string.game_over_message_format,
            "", // Winner text is handled separately
            room.hostName, room.hostScore,
            room.guestName ?: "Misafir", room.guestScore
        ).trim()
    }
}
