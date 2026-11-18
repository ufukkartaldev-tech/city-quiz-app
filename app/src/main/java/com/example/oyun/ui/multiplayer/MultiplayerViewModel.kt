package com.example.oyun.ui.multiplayer

import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class MultiplayerViewModel(
    private val firestore: FirebaseFirestore,
    private val userId: String
) : ViewModel() {

    private var roomListener: ListenerRegistration? = null

    fun createGameRoom() {
        val roomData = hashMapOf<String, Any>(
            "hostUid" to userId,
            "status" to "WAITING",
            "players" to listOf(userId),
            "currentQuestionIndex" to 0,
            "hostScore" to 0,
            "guestScore" to 0
        )
        firestore.collection("game_rooms").add(roomData)
    }

    fun joinGameRoom(roomId: String) {
        val updateData = hashMapOf<String, Any>(
            "players" to listOf(userId),
            "status" to "PLAYING"
        )
        firestore.collection("game_rooms").document(roomId).update(updateData)
    }

    fun updateScore(roomId: String, isHost: Boolean, newScore: Int) {
        val field = if (isHost) "hostScore" else "guestScore"
        firestore.collection("game_rooms").document(roomId).update(field, newScore)
    }

    fun nextQuestion(roomId: String, currentIndex: Int) {
        firestore.collection("game_rooms").document(roomId).update("currentQuestionIndex", currentIndex + 1)
    }

    fun endGame(roomId: String) {
        firestore.collection("game_rooms").document(roomId).update("status", "FINISHED")
    }

    fun observeGameRoom(roomId: String) {
        roomListener = firestore.collection("game_rooms").document(roomId).addSnapshotListener { _, _ -> }
    }

    fun leaveGameRoom(roomId: String) {
        val updateData = hashMapOf<String, Any>(
            "status" to "ABANDONED"
        )
        firestore.collection("game_rooms").document(roomId).update(updateData)
    }

    override fun onCleared() {
        super.onCleared()
        roomListener?.remove()
    }
}
