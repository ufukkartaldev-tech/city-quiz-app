package com.example.oyun.ui

import android.content.Context
import android.os.Bundle
import android.os.CountDownTimer
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.oyun.data.QuestionManager
import com.example.oyun.data.remote.AuthRepository
import com.example.oyun.databinding.ActivityLuckyWheelBinding
import com.example.oyun.ui.main.ProfileManager
import dagger.hilt.android.AndroidEntryPoint
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class LuckyWheelActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLuckyWheelBinding
    private lateinit var profileManager: ProfileManager

    @Inject
    lateinit var questionManager: QuestionManager
    @Inject
    lateinit var authRepository: AuthRepository

    private val prizes = listOf(
        Prize("50 Altın", "💰", PrizeType.COIN, 50),
        Prize("1x Yarı Yarıya Jokeri", "🃏", PrizeType.JOKER_FIFTY, 1),
        Prize("100 Altın", "💎", PrizeType.COIN, 100),
        Prize("1x Pas Geç Jokeri", "⏭️", PrizeType.JOKER_SKIP, 1),
        Prize("20 Altın", "🪙", PrizeType.COIN, 20),
        Prize("1x Can Ekle Jokeri", "❤️", PrizeType.JOKER_LIFE, 1),
        Prize("Profil Çerçevesi\n(Yakında)", "🖼️", PrizeType.FRAME, 0),
        Prize("Yine Bekleriz", "😢", PrizeType.NOTHING, 0)
    )

    private var isSpinning = false
    private var timer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLuckyWheelBinding.inflate(layoutInflater)
        setContentView(binding.root)

        profileManager = ProfileManager(
            prefs = getSharedPreferences("quiz_prefs", MODE_PRIVATE),
            authRepository = authRepository,
            questionManager = questionManager
        )

        setupUI()
        checkSpinAvailability()
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }
        
        binding.btnSpin.setOnClickListener {
            if (!isSpinning) {
                spinWheel()
            }
        }
    }

    private fun checkSpinAvailability() {
        val prefs = getSharedPreferences("quiz_prefs", MODE_PRIVATE)
        val activeUser = authRepository.getActiveUser()
        val lastSpinTime = prefs.getLong("profile_${activeUser}_last_spin_time", 0)
        
        val currentTime = System.currentTimeMillis()
        val timeDiff = currentTime - lastSpinTime
        val twentyFourHoursInMillis = 24 * 60 * 60 * 1000L

        if (timeDiff < twentyFourHoursInMillis) {
            val remainingMs = twentyFourHoursInMillis - timeDiff
            disableSpinButton(remainingMs)
        } else {
            enableSpinButton()
        }
    }

    private fun enableSpinButton() {
        binding.btnSpin.isEnabled = true
        binding.btnSpin.alpha = 1.0f
        binding.tvRemainingTime.visibility = android.view.View.GONE
    }

    private fun disableSpinButton(remainingMs: Long) {
        binding.btnSpin.isEnabled = false
        binding.btnSpin.alpha = 0.5f
        binding.tvRemainingTime.visibility = android.view.View.VISIBLE
        
        startTimer(remainingMs)
    }

    private fun startTimer(durationMs: Long) {
        timer?.cancel()
        timer = object : CountDownTimer(durationMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val hours = (millisUntilFinished / (1000 * 60 * 60)) % 24
                val minutes = (millisUntilFinished / (1000 * 60)) % 60
                val seconds = (millisUntilFinished / 1000) % 60
                
                binding.tvRemainingTime.text = String.format(
                    Locale.getDefault(),
                    "Sonraki çevirme hakkı: %02d:%02d:%02d",
                    hours, minutes, seconds
                )
            }

            override fun onFinish() {
                enableSpinButton()
            }
        }.start()
    }

    private fun spinWheel() {
        isSpinning = true
        binding.btnSpin.isEnabled = false
        binding.btnSpin.alpha = 0.5f

        val randomRotations = (5..10).random()
        val targetIndex = prizes.indices.random()
        
        val degreesPerItem = 360f / prizes.size
        // We will rotate the wheelView visually, but we will also quickly change the tvPrizeDisplay text
        val targetDegree = (randomRotations * 360f) + (targetIndex * degreesPerItem)

        binding.wheelView.animate()
            .rotationBy(targetDegree)
            .setDuration(3000)
            .setInterpolator(DecelerateInterpolator())
            .withStartAction {
                // Change texts quickly during spin to simulate changing values
                var tickCount = 0
                val handler = android.os.Handler(android.os.Looper.getMainLooper())
                val runnable = object : Runnable {
                    override fun run() {
                        if (isSpinning) {
                            binding.tvPrizeDisplay.text = prizes[tickCount % prizes.size].emoji
                            tickCount++
                            handler.postDelayed(this, 100)
                        }
                    }
                }
                handler.post(runnable)
            }
            .withEndAction {
                isSpinning = false
                val winningPrize = prizes[targetIndex]
                binding.tvPrizeDisplay.text = winningPrize.emoji
                
                showPrizeDialog(winningPrize)
                saveSpinTime()
            }
            .start()
    }

    private fun showPrizeDialog(prize: Prize) {
        Toast.makeText(this, "Kazanılan: ${prize.name}", Toast.LENGTH_LONG).show()
        
        val activeUser = authRepository.getActiveUser()
        val prefs = getSharedPreferences("quiz_prefs", MODE_PRIVATE)
        
        when (prize.type) {
            PrizeType.COIN -> {
                val currentScore = prefs.getInt("profile_${activeUser}_score", 0)
                prefs.edit().putInt("profile_${activeUser}_score", currentScore + prize.amount).apply()
            }
            PrizeType.JOKER_FIFTY -> {
                profileManager.addJokerRewards(prize.amount, 0, 0)
            }
            PrizeType.JOKER_SKIP -> {
                profileManager.addJokerRewards(0, prize.amount, 0)
            }
            PrizeType.JOKER_LIFE -> {
                profileManager.addJokerRewards(0, 0, prize.amount)
            }
            else -> {
                // Do nothing
            }
        }
    }

    private fun saveSpinTime() {
        val prefs = getSharedPreferences("quiz_prefs", MODE_PRIVATE)
        val activeUser = authRepository.getActiveUser()
        prefs.edit().putLong("profile_${activeUser}_last_spin_time", System.currentTimeMillis()).apply()
        
        // Immediately start the 24 hour timer
        disableSpinButton(24 * 60 * 60 * 1000L)
    }

    override fun onDestroy() {
        super.onDestroy()
        timer?.cancel()
    }
}

enum class PrizeType {
    COIN, JOKER_FIFTY, JOKER_SKIP, JOKER_LIFE, FRAME, NOTHING
}

data class Prize(
    val name: String,
    val emoji: String,
    val type: PrizeType,
    val amount: Int
)
