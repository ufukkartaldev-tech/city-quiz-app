package com.example.oyun.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.oyun.databinding.ActivityAchievementsBinding
import com.example.oyun.data.AchievementData
import com.example.oyun.data.Achievement

@dagger.hilt.android.AndroidEntryPoint
class AchievementsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAchievementsBinding
    private lateinit var achievementAdapter: AchievementAdapter

    @javax.inject.Inject
    lateinit var profileManager: com.example.oyun.ui.main.ProfileManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAchievementsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        setupRecyclerView()
        loadAchievements()
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        achievementAdapter = AchievementAdapter(emptyList())
        binding.achievementsRecyclerView.adapter = achievementAdapter
        binding.achievementsRecyclerView.layoutManager = LinearLayoutManager(this)
    }

    private fun loadAchievements() {
        val user = profileManager.getActiveUserDisplayName()
        val prefs = profileManager.getPrefs()

        val achievementsWithStatus = AchievementData.achievements.map { achievement ->
            val isUnlocked = prefs.getBoolean("profile_${user}_achievement_${achievement.id}", false)
            achievement.copy(isUnlocked = isUnlocked)
        }

        achievementAdapter.updateAchievements(achievementsWithStatus)
    }
}
