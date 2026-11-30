package com.example.oyun.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.oyun.R
import com.example.oyun.data.GameRoom
import com.example.oyun.data.RoomStatus
import com.example.oyun.databinding.ActivityMultiplayerGameBinding
import com.example.oyun.ui.main.ProfileManager
import com.example.oyun.ui.multiplayer.*
import com.example.oyun.utils.IntentKeys
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MultiplayerGameActivity : AppCompatActivity() {

    @Inject lateinit var profileManager: ProfileManager
    @Inject lateinit var achievementManager: com.example.oyun.managers.AchievementManager
    @Inject lateinit var questionManager: com.example.oyun.data.QuestionManager

    private val viewModel: MultiplayerViewModel by viewModels()
    
    private lateinit var binding: ActivityMultiplayerGameBinding
    private lateinit var uiManager: MultiplayerUIManager
    private lateinit var timer: MultiplayerTimer
    private lateinit var gameOverDialog: GameOverDialogManager
    private var nextQuestionJob: Job? = null

    private val auth = FirebaseAuth.getInstance()
    private val userId: String
        get() = auth.currentUser?.uid ?: ""

    private var roomId: String = ""
    private var isHost: Boolean = false
    private var currentQuestionIndex = 0
    private var isGameFinishedForMe = false
    private var lastSelectedIndex = -1
    
    // Soruları başlangıçta karıştır ve sakla (her iki oyuncu için aynı sıra)
    // Seed ile initialize edilecek
    private var questions: List<com.example.oyun.data.MultiplayerQuestion> = emptyList()
    private var areQuestionsInitialized = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMultiplayerGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!validateIntent()) return

        initializeManagers()
        setupClickListeners()
        observeViewModel()
        viewModel.startListening(roomId)
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.roomState.collect { room ->
                        room?.let { handleRoomUpdate(it) }
                    }
                }
                launch {
                    viewModel.errorEvents.collect { errorMessage ->
                        handleRoomError(errorMessage)
                    }
                }
            }
        }
    }

    private fun validateIntent(): Boolean {
        roomId = intent.getStringExtra(IntentKeys.ROOM_ID) ?: ""
        isHost = intent.getBooleanExtra(IntentKeys.IS_HOST, false)

        if (roomId.isEmpty()) {
            Toast.makeText(this, getString(R.string.room_error), Toast.LENGTH_SHORT).show()
            finish()
            return false
        }
        return true
    }

    private fun initializeManagers() {
        uiManager = MultiplayerUIManager(this, binding)
        gameOverDialog = GameOverDialogManager(this)
        
        timer = MultiplayerTimer(
            binding = binding,
            timePerQuestion = TIME_PER_QUESTION,
            onTimeUp = ::handleTimeUp
        )
    }

    private var lastProcessedEmojiId: String? = null

    // ... (existing code)

    private fun setupClickListeners() {
        binding.answerButton1.setOnClickListener { checkAnswer(0) }
        binding.answerButton2.setOnClickListener { checkAnswer(1) }
        binding.answerButton3.setOnClickListener { checkAnswer(2) }
        binding.answerButton4.setOnClickListener { checkAnswer(3) }
        
        binding.emojiButton.setOnClickListener {
            showEmojiDialog()
        }
    }

    private fun handleRoomUpdate(room: GameRoom) {
        updatePlayerUI(room)
        handleGameState(room)
        checkAndShowEmoji(room)
        
        // Rakip bitirdi mi? (Ben bitirmeden önce o bitirdiyse gaza getir/bilgi ver) 🦾
        val opponentFinished = if (isHost) room.guestFinished else room.hostFinished
        if (opponentFinished && !isGameFinishedForMe) {
            uiManager.showOpponentFinishedLabel()
        }
        
        // Show room code if waiting and private
        val code = room.roomCode?.takeIf { it.isNotEmpty() }
        if (room.status == RoomStatus.WAITING.value && room.isPrivate && code != null) {
            binding.roomCodeLayout.visibility = android.view.View.VISIBLE
            binding.roomCodeText.text = code

            // Tıklama olayları 🦾
            binding.btnCopyCode.setOnClickListener {
                copyToClipboard(code)
            }
            binding.btnShareCode.setOnClickListener {
                shareRoomCode(code)
            }
        } else {
            binding.roomCodeLayout.visibility = android.view.View.GONE
        }
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("Oda Kodu", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, "Kod kopyalandı! 📋", Toast.LENGTH_SHORT).show()
    }

    private fun shareRoomCode(code: String) {
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND)
        intent.type = "text/plain"
        val message = "Hadi gel kapışalım! Oda Kodum: $code\nŞehir Bilgi Yarışması 🎮"
        intent.putExtra(android.content.Intent.EXTRA_TEXT, message)
        startActivity(android.content.Intent.createChooser(intent, "Kodu Paylaş"))
    }

    private fun checkAndShowEmoji(room: GameRoom) {
        val currentEmoji = room.lastEmoji ?: return
        if (currentEmoji != lastProcessedEmojiId) {
            lastProcessedEmojiId = currentEmoji
            
            val parts = currentEmoji.split("|")
            if (parts.size >= 2) {
                val senderId = parts[0]
                val emoji = parts[1]
                
                // Sadece rakip gönderdiyse göster
                if (senderId != userId) {
                    showEmojiAnimation(emoji)
                }
            }
        }
    }

    private fun showEmojiDialog() {
        val emojis = arrayOf("👏", "😱", "😂", "😡", "👍", "🤔")
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Bir Emoji Seç")
            .setItems(emojis) { _, which ->
                viewModel.sendEmoji(roomId, userId, emojis[which])
            }
            .show()
    }

    private fun showEmojiAnimation(emoji: String) {
        // Eski animasyonu iptal et ki çakışmasın 🦾🛡️
        binding.emojiOverlayText.animate().cancel()
        
        binding.emojiOverlayText.text = emoji
        binding.emojiOverlayText.visibility = android.view.View.VISIBLE
        binding.emojiOverlayText.alpha = 0f
        binding.emojiOverlayText.scaleX = 0.5f
        binding.emojiOverlayText.scaleY = 0.5f

        binding.emojiOverlayText.animate()
            .alpha(1f)
            .scaleX(1.2f)
            .scaleY(1.2f)
            .setDuration(300)
            .withEndAction {
                binding.emojiOverlayText.animate()
                    .alpha(0f)
                    .scaleX(0.5f)
                    .scaleY(0.5f)
                    .setStartDelay(1000)
                    .setDuration(300)
                    .withEndAction {
                        binding.emojiOverlayText.visibility = android.view.View.GONE
                    }
                    .start()
            }
            .start()
    }

    // ... (rest of existing code)

    private fun updatePlayerUI(room: GameRoom) {
        val (myName, myScore, opponentName, opponentScore) = if (room.hostId == userId) {
            PlayerScores(
                room.hostName,
                room.hostScore,
                room.guestName ?: getString(R.string.waiting_opponent),
                room.guestScore
            )
        } else {
            PlayerScores(
                room.guestName ?: getString(R.string.guest),
                room.guestScore,
                room.hostName,
                room.hostScore
            )
        }
        
        uiManager.updatePlayerScores(myName, myScore, opponentName, opponentScore)
    }

    private fun handleGameState(room: GameRoom) {
        when (RoomStatus.fromValue(room.status)) {
            RoomStatus.WAITING -> {
                uiManager.showWaitingForOpponent()
            }
            RoomStatus.PLAYING -> {
                // Soruları seed ile initialize et (sadece bir kere)
                if (!areQuestionsInitialized) {
                    val availableQuestions = try {
                        questionManager.getAllMultiplayerQuestions()
                    } catch (e: Exception) {
                        emptyList()
                    }
                    questions = MultiplayerQuestions.getQuestionsForGame(
                        seed = room.questionSeed,
                        count = 10,
                        sourceQuestions = availableQuestions
                    )
                    areQuestionsInitialized = true
                }

                if (shouldStartGame() && areQuestionsInitialized) {
                    loadQuestion(0)
                }
                
                if (room.hostFinished && room.guestFinished) {
                    showGameOver(room)
                }
            }
            RoomStatus.FINISHED, null -> Unit
        }
    }

    private fun shouldStartGame(): Boolean {
        return currentQuestionIndex == 0 && 
               binding.questionText.text == getString(R.string.waiting_opponent)
    }

    private fun loadQuestion(index: Int) {
        if (index >= questions.size) {
            finishGameForMe()
            return
        }

        // Sorular zaten başlangıçta karıştırılmış
        val question = questions[index]
        uiManager.displayQuestion(question, index)
        timer.start()
    }

    private fun handleTimeUp() {
        if (uiManager.areAnswerButtonsEnabled()) {
            checkAnswer(-1) // Süre doldu, yanlış cevap
        }
    }

    private fun checkAnswer(selectedIndex: Int) {
        lastSelectedIndex = selectedIndex
        timer.cancel()
        uiManager.setAnswerButtonsEnabled(false)

        val currentQuestion = questions[currentQuestionIndex]
        val isCorrect = selectedIndex == currentQuestion.correctAnswerIndex
        val score = calculateScore(isCorrect)

        displayAnswerFeedback(isCorrect, score)
        viewModel.updateScore(roomId, isHost, score)

        // Hızlıca sonraki soruya geç (Güvenli şekilde 🦾)
        nextQuestionJob?.cancel()
        nextQuestionJob = lifecycleScope.launch {
            delay(ANSWER_FEEDBACK_DELAY)
            if (!isFinishing) {
                currentQuestionIndex++
                loadQuestion(currentQuestionIndex)
            }
        }
    }

    private fun calculateScore(isCorrect: Boolean): Int {
        return if (isCorrect) {
            BASE_SCORE + ((timer.getTimeLeft() / 1000) * TIME_BONUS).toInt()
        } else {
            0
        }
    }

    private fun displayAnswerFeedback(isCorrect: Boolean, score: Int) {
        val currentQuestion = questions[currentQuestionIndex]
        if (isCorrect) {
            uiManager.showCorrectAnswer(currentQuestion.correctAnswerIndex, score)
        } else {
            // Hangi butonu tıkladığımızı veya sürenin dolduğunu (-1) yöneten index'i MultiplayerGameActivity'de takip ediyoruz
            val selectedIndex = lastSelectedIndex // Bunu sınıf düzeyinde tanımlayalım
            uiManager.showWrongAnswer(selectedIndex, currentQuestion.correctAnswerIndex)
        }
    }

    private fun finishGameForMe() {
        isGameFinishedForMe = true
        uiManager.showGameFinished()
        viewModel.markAsFinished(roomId, isHost)
    }

    private var isRewardHandled = false

    private fun showGameOver(room: GameRoom) {
        if (!isFinishing && !isRewardHandled) {
            isRewardHandled = true
            gameOverDialog.showGameOverDialog(room, userId) { reward, resultType ->
                profileManager.addCoins(reward)
                profileManager.recordMultiplayerResult(resultType)
                achievementManager.updateGameStats()
                finish()
            }
        }
    }



    private fun handleRoomError(errorMessage: String) {
        Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        timer.cancel()
        nextQuestionJob?.cancel()
        
        // "Gümüşhane Esnafı dükkânı açık bırakmaz!" 🦾🧹
        // Eğer oyun doğal yollarla bitmediyse (GameOver dialoguna gelinmediyse) ve ekran döndürülmüyorsa odayı temizle
        if (!isChangingConfigurations && !isGameFinishedForMe) {
            viewModel.abandonRoom(roomId)
        }
        
        viewModel.stopListening()
    }

    private data class PlayerScores(
        val myName: String,
        val myScore: Int,
        val opponentName: String,
        val opponentScore: Int
    )

    companion object {
        private const val TIME_PER_QUESTION = 15000L // 15 saniye
        private const val ANSWER_FEEDBACK_DELAY = 500L
        private const val BASE_SCORE = 100
        private const val TIME_BONUS = 10
    }
}
