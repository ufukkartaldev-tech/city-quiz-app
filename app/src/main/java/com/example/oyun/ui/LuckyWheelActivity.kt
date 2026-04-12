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
        playEntryAnimations()
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }
        
        binding.btnSpin.setOnClickListener {
            if (!isSpinning) {
                spinWheel()
            }
        }
    }

    private fun playEntryAnimations() {
        // Gümüşhane Usulü: Elemanlar sahneye süzülerek gelsin 🎭🎬
        val anim = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.slide_up_bounce)
        
        binding.tvDescription.startAnimation(anim)
        binding.wheelMainContainer.startAnimation(anim)
        binding.btnSpin.startAnimation(anim)
    }

    private fun checkSpinAvailability() {
        val activeUser = authRepository.getActiveUser()
        val lastSpinTime = getSharedPreferences("quiz_prefs", MODE_PRIVATE).getLong("profile_${activeUser}_last_spin_time", 0)
        val currentTime = System.currentTimeMillis()
        
        if (com.example.oyun.utils.LuckyWheelUtils.isSpinAvailable(lastSpinTime, currentTime)) {
            enableSpinButton()
        } else {
            val remainingMs = com.example.oyun.utils.LuckyWheelUtils.getRemainingTimeMs(lastSpinTime, currentTime)
            disableSpinButton(remainingMs)
        }
    }

    private fun enableSpinButton() {
        binding.btnSpin.isEnabled = true
        binding.btnSpin.alpha = 1.0f
        binding.btnSpin.text = "Çarkı Çevir 🎡"
        binding.tvRemainingTime.visibility = android.view.View.GONE
    }

    private fun disableSpinButton(remainingMs: Long) {
        binding.btnSpin.isEnabled = false
        binding.btnSpin.alpha = 0.5f
        binding.btnSpin.text = "Hakkın Dolmadı ⏳"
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
                    "Hakkın doldu abisi! Bekle: %02d:%02d:%02d",
                    hours, minutes, seconds
                )
            }

            override fun onFinish() {
                enableSpinButton()
                binding.btnSpin.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this@LuckyWheelActivity, R.anim.reward_reveal))
            }
        }.start()
    }

    private fun spinWheel() {
        isSpinning = true
        binding.btnSpin.isEnabled = false
        binding.btnSpin.alpha = 0.5f
        binding.prizeCard.visibility = android.view.View.INVISIBLE

        val randomRotations = (10..15).random()
        val targetIndex = (0 until prizes.size).random()
        val degreesPerItem = 360f / prizes.size
        // Saat yönünde (clockwise) dönüş için derece hesapla
        val targetDegree = (randomRotations * 360f) + (targetIndex * degreesPerItem)

        binding.wheelContainer.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this, R.anim.shake))

        binding.wheelRotatingContent.animate()
            .rotationBy(targetDegree)
            .setDuration(5000)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                isSpinning = false
                val winningPrize = prizes[targetIndex]
                showPrizeResult(winningPrize)
                saveSpinTime()
            }
            .start()
    }

    private fun showPrizeResult(prize: Prize) {
        // Prize Card animasyonla gelsin
        binding.tvPrizeIcon.text = prize.emoji
        binding.tvPrizeText.text = prize.name
        
        binding.prizeCard.visibility = android.view.View.VISIBLE
        binding.prizeCard.startAnimation(android.view.animation.AnimationUtils.loadAnimation(this, R.anim.reward_reveal))
        
        // Konfeti fırlat 🎊
        binding.lottieConfetti.visibility = android.view.View.VISIBLE
        binding.lottieConfetti.playAnimation()

        // Ödülü ekle
        when (prize.type) {
            PrizeType.COIN -> profileManager.addCoins(prize.amount)
            PrizeType.JOKER_FIFTY -> profileManager.addJokerRewards(prize.amount, 0, 0)
            PrizeType.JOKER_SKIP -> profileManager.addJokerRewards(0, prize.amount, 0)
            PrizeType.JOKER_LIFE -> profileManager.addJokerRewards(0, 0, prize.amount)
            else -> {}
        }
        
        Toast.makeText(this, "Bereketli olsun! ✅", Toast.LENGTH_SHORT).show()
    }

    private fun saveSpinTime() {
        val activeUser = authRepository.getActiveUser()
        getSharedPreferences("quiz_prefs", MODE_PRIVATE).edit()
            .putLong("profile_${activeUser}_last_spin_time", System.currentTimeMillis())
            .apply()
        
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
