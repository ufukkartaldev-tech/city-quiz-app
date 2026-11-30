package com.example.oyun.ui

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.oyun.R
import com.example.oyun.data.GameRoom
import com.example.oyun.data.RoomStatus
import com.example.oyun.databinding.ActivityMultiplayerMenuBinding
import com.example.oyun.ui.multiplayer.OpenRoomsAdapter
import com.example.oyun.utils.IntentKeys
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@AndroidEntryPoint
class MultiplayerMenuActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMultiplayerMenuBinding
    private lateinit var roomsAdapter: OpenRoomsAdapter
    private var roomsListener: ListenerRegistration? = null
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMultiplayerMenuBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupButtons()
        setupRecyclerView()
        playEntryAnimations()
    }

    private fun playEntryAnimations() {
        val anim = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.slide_up_bounce)
        
        val views = listOf(
            binding.createRoomButton,
            binding.joinRoomButton,
            binding.roomsRecyclerView
        )
        
        views.forEachIndexed { index, view ->
            view.visibility = android.view.View.INVISIBLE
            lifecycleScope.launch {
                delay(index * 100L)
                view.visibility = android.view.View.VISIBLE
                view.startAnimation(anim)
            }
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupButtons() {
        binding.createRoomButton.setOnClickListener {
            ensureAuthenticated {
                showCreateRoomDialog()
            }
        }

        binding.joinRoomButton.setOnClickListener {
            ensureAuthenticated {
                showJoinRoomDialog()
            }
        }
    }

    private fun ensureAuthenticated(action: () -> Unit) {
        if (auth.currentUser != null) {
            action()
        } else {
            // Kullanıcı giriş yapmamış (Misafir butonu ile gelmiş olabilir)
            // Firebase Anonymous Auth ile giriş yapmayı dene
            val loadingDialog = MaterialAlertDialogBuilder(this)
                .setTitle("Giriş Yapılıyor")
                .setMessage("Multiplayer için misafir girişi oluşturuluyor...")
                .setCancelable(false)
                .show()

            auth.signInAnonymously()
                .addOnSuccessListener {
                    loadingDialog.dismiss()
                    Toast.makeText(this, "Misafir girişi başarılı", Toast.LENGTH_SHORT).show()
                    action()
                }
                .addOnFailureListener { e ->
                    loadingDialog.dismiss()
                    MaterialAlertDialogBuilder(this)
                        .setTitle("Hata")
                        .setMessage("Giriş yapılamadı: ${e.message}")
                        .setPositiveButton("Tamam", null)
                        .show()
                }
        }
    }

    private fun showCreateRoomDialog() {
        val options = arrayOf("Herkese Açık Oda", "Özel Oda (Arkadaşınla Oyna)")
        MaterialAlertDialogBuilder(this)
            .setTitle("Oda Tipi Seç")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> createRoom(isPrivate = false)
                    1 -> createRoom(isPrivate = true)
                }
            }
            .show()
    }

    private fun showJoinRoomDialog() {
        val options = arrayOf("Rastgele Katıl", "Kod ile Katıl")
        MaterialAlertDialogBuilder(this)
            .setTitle("Nasıl Katılmak İstersin?")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> joinRandomRoom()
                    1 -> showEnterCodeDialog()
                }
            }
            .show()
    }

    private fun showEnterCodeDialog() {
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_NUMBER
        input.hint = "6 Haneli Kod"

        MaterialAlertDialogBuilder(this)
            .setTitle("Oda Kodunu Gir")
            .setView(input)
            .setPositiveButton("Katıl") { _, _ ->
                val code = input.text.toString()
                if (code.length == 6) {
                    joinRoomByCode(code)
                } else {
                    Toast.makeText(this, "Geçersiz kod", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun createRoom(isPrivate: Boolean) {
        val userId = auth.currentUser?.uid ?: return
        val userName = auth.currentUser?.displayName ?: "Oyuncu"
        
        val roomId = db.collection("game_rooms").document().id
        val roomCode = if (isPrivate) Random.nextInt(100000, 999999).toString() else null
        val seed = System.currentTimeMillis() // Her iki oyuncu da aynı seed'i kullanacak

        val room = GameRoom(
            roomId = roomId,
            hostId = userId,
            hostName = userName,
            status = RoomStatus.WAITING.value,
            isPrivate = isPrivate,
            roomCode = roomCode,
            questionSeed = seed
        )

        db.collection("game_rooms").document(roomId).set(room)
            .addOnSuccessListener {
                startGame(roomId, isHost = true)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Oda oluşturulamadı: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun joinRandomRoom() {
        val userId = auth.currentUser?.uid ?: return
        
        db.collection("game_rooms")
            .whereEqualTo("status", RoomStatus.WAITING.value)
            .whereEqualTo("isPrivate", false)
            .orderBy("roomId", Query.Direction.ASCENDING)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    MaterialAlertDialogBuilder(this)
                        .setTitle("Oda Bulunamadı")
                        .setMessage("Şu an bekleyen açık oda yok. Yeni bir oda oluşturmak ister misin?")
                        .setPositiveButton("Oluştur") { _, _ -> createRoom(isPrivate = false) }
                        .setNegativeButton("İptal", null)
                        .show()
                } else {
                    val room = snapshot.documents[0].toObject(GameRoom::class.java)
                    room?.let { joinRoomSafe(it.roomId) }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Hata: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun joinRoomByCode(code: String) {
        db.collection("game_rooms")
            .whereEqualTo("roomCode", code)
            .whereEqualTo("status", RoomStatus.WAITING.value)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    Toast.makeText(this, "Oda bulunamadı veya oyun başlamış", Toast.LENGTH_SHORT).show()
                } else {
                    val room = snapshot.documents[0].toObject(GameRoom::class.java)
                    room?.let { joinRoomSafe(it.roomId) }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Hata: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun joinRoomSafe(roomId: String) {
        val userId = auth.currentUser?.uid ?: return
        val userName = auth.currentUser?.displayName ?: "Misafir"
        val roomRef = db.collection("game_rooms").document(roomId)

        db.runTransaction { transaction ->
            val snapshot = transaction.get(roomRef)
            val room = snapshot.toObject(GameRoom::class.java)
            
            if (room == null) {
                throw Exception("Oda bulunamadı")
            }
            
            if (room.status != RoomStatus.WAITING.value) {
                throw Exception("Oda artık uygun değil")
            }
            
            if (room.hostId == userId) {
                 // Zaten host biziz (bu durum normal akışta olmamalı ama önlem)
                 return@runTransaction
            }

            if (room.guestId != null) {
                throw Exception("Oda dolu")
            }

            // Odaya katılabiliriz
            transaction.update(roomRef, "guestId", userId)
            transaction.update(roomRef, "guestName", userName)
            transaction.update(roomRef, "status", RoomStatus.PLAYING.value)
        }.addOnSuccessListener {
            startGame(roomId, isHost = false)
        }.addOnFailureListener { e ->
            val message = if (e.message == "Oda dolu" || e.message == "Oda artık uygun değil") 
                "Bu oda maalesef doldu." else "Odaya katılırken hata oluştu: ${e.message}"
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun startGame(roomId: String, isHost: Boolean) {
        val intent = Intent(this, MultiplayerGameActivity::class.java)
        intent.putExtra(IntentKeys.ROOM_ID, roomId)
        intent.putExtra(IntentKeys.IS_HOST, isHost)
        startActivity(intent)
    }

    private fun setupRecyclerView() {
        roomsAdapter = OpenRoomsAdapter { room ->
            ensureAuthenticated {
                joinRoomSafe(room.roomId)
            }
        }
        binding.roomsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.roomsRecyclerView.adapter = roomsAdapter
    }

    override fun onStart() {
        super.onStart()
        observeOpenRooms()
    }

    override fun onStop() {
        super.onStop()
        roomsListener?.remove()
        roomsListener = null
    }

    private fun observeOpenRooms() {
        roomsListener?.remove()
        roomsListener = db.collection("game_rooms")
            .whereEqualTo("status", RoomStatus.WAITING.value)
            .whereEqualTo("isPrivate", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val currentUserId = auth.currentUser?.uid
                val openRooms = snapshot.documents
                    .mapNotNull { it.toObject(GameRoom::class.java) }
                    .filter { it.roomId.isNotEmpty() && it.hostId != currentUserId }
                roomsAdapter.submitList(openRooms)
            }
    }
}
