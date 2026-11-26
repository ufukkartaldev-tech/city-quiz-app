package com.example.oyun.ui.multiplayer

import androidx.lifecycle.ViewModel
import com.example.oyun.data.GameRoom
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

/**
 * Çok oyunculu oyun odası durumunu ve Firestore senkronizasyonunu yöneten ViewModel.
 */
@HiltViewModel
class MultiplayerViewModel @Inject constructor(
    private val firestore: FirebaseFirestore
) : ViewModel() {

    private val _roomState = MutableStateFlow<GameRoom?>(null)
    val roomState: StateFlow<GameRoom?> = _roomState.asStateFlow()

    private val _errorEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val errorEvents: SharedFlow<String> = _errorEvents.asSharedFlow()

    private var roomListener: ListenerRegistration? = null

    fun startListening(roomId: String) {
        if (roomId.isEmpty()) return
        stopListening()

        roomListener = firestore.collection(COLLECTION_GAME_ROOMS)
            .document(roomId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    _errorEvents.tryEmit("Bağlantı kesildi!")
                    return@addSnapshotListener
                }

                if (snapshot == null || !snapshot.exists()) {
                    _errorEvents.tryEmit("Rakip oyundan ayrıldı.")
                    return@addSnapshotListener
                }

                snapshot.toObject(GameRoom::class.java)?.let { room ->
                    _roomState.value = room
                }
            }
    }

    fun stopListening() {
        roomListener?.remove()
        roomListener = null
    }

    fun updateScore(roomId: String, isHost: Boolean, scoreToAdd: Int) {
        if (scoreToAdd <= 0 || roomId.isEmpty()) return

        val field = if (isHost) "hostScore" else "guestScore"
        val updates = hashMapOf<String, Any>(
            field to FieldValue.increment(scoreToAdd.toLong())
        )
        firestore.collection(COLLECTION_GAME_ROOMS).document(roomId).update(updates)
    }

    fun sendEmoji(roomId: String, userId: String, emoji: String) {
        if (roomId.isEmpty()) return

        val update = hashMapOf<String, Any>(
            "lastEmoji" to "$userId|$emoji|${System.currentTimeMillis()}"
        )
        firestore.collection(COLLECTION_GAME_ROOMS).document(roomId).update(update)
    }

    fun markAsFinished(roomId: String, isHost: Boolean) {
        if (roomId.isEmpty()) return

        val field = if (isHost) "hostFinished" else "guestFinished"
        firestore.collection(COLLECTION_GAME_ROOMS).document(roomId).update(field, true)
    }

    fun abandonRoom(roomId: String) {
        if (roomId.isEmpty()) return
        firestore.collection(COLLECTION_GAME_ROOMS).document(roomId).delete()
    }

    override fun onCleared() {
        super.onCleared()
        stopListening()
    }

    companion object {
        private const val COLLECTION_GAME_ROOMS = "game_rooms"
    }
}
