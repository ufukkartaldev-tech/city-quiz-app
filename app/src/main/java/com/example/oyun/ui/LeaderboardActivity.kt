package com.example.oyun.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.oyun.R
import com.example.oyun.data.HighScore
import com.example.oyun.data.remote.HighScoreRemoteRepository
import com.example.oyun.databinding.ActivityLeaderboardBinding
import com.example.oyun.databinding.ItemLeaderboardBinding
import com.example.oyun.ui.leaderboard.LeaderboardViewModel
import com.google.android.material.tabs.TabLayout
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class LeaderboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLeaderboardBinding
    private val viewModel: LeaderboardViewModel by viewModels()
    private val adapter = LeaderboardAdapter()

    @javax.inject.Inject
    lateinit var profileManager: com.example.oyun.ui.main.ProfileManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLeaderboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        observeViewModel()
        viewModel.loadLeaderboard(0)
    }

    private fun setupUI() {
        binding.btnBack.setOnClickListener { finish() }
        
        binding.rvLeaderboard.apply {
            layoutManager = LinearLayoutManager(this@LeaderboardActivity)
            this.adapter = this@LeaderboardActivity.adapter
            isNestedScrollingEnabled = false // Podium ile birlikte kayması için
        }

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                viewModel.loadLeaderboard(tab?.position ?: 0)
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadLeaderboard(binding.tabLayout.selectedTabPosition)
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.swipeRefresh.isRefreshing = false
                    when (state) {
                        is LeaderboardViewModel.LeaderboardState.Loading -> {
                            binding.progressBar.visibility = View.VISIBLE
                        }
                        is LeaderboardViewModel.LeaderboardState.Success -> {
                            binding.progressBar.visibility = View.GONE
                            updatePodiumAndList(state.items)
                        }
                        is LeaderboardViewModel.LeaderboardState.Error -> {
                            binding.progressBar.visibility = View.GONE
                            Toast.makeText(this@LeaderboardActivity, state.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    private fun updatePodiumAndList(items: List<Any>) {
        val tab = binding.tabLayout.selectedTabPosition
        val currentUser = profileManager.getActiveUserDisplayName()

        // 1. Podium ✨
        if (items.isNotEmpty()) {
            fillPodium(items.take(3), tab)
            binding.podiumLayout.visibility = View.VISIBLE
        } else {
            binding.podiumLayout.visibility = View.GONE
        }

        // 2. Rest of the list (4th and beyond) 📜
        val restList = if (items.size > 3) items.drop(3) else emptyList()
        adapter.submitList(restList, tab, offset = 4)

        // 3. User's Own Rank (Bottom Sticky) 👤
        updateUserRankBar(items, currentUser, tab)
    }

    private fun fillPodium(top3: List<Any>, tab: Int) {
        val unit = if (tab == 0) "🏆" else "💰"
        
        // Reset
        binding.tvPodium1Name.text = "-"
        binding.tvPodium1Score.text = "0"
        binding.tvPodium2Name.text = "-"
        binding.tvPodium2Score.text = "0"
        binding.tvPodium3Name.text = "-"
        binding.tvPodium3Score.text = "0"

        // Rank 1
        if (top3.size >= 1) {
            val item = top3[0]
            val name = getName(item)
            val score = getScore(item)
            binding.tvPodium1Name.text = name
            binding.tvPodium1Score.text = "$score $unit"
            binding.tvPodium1Initial.text = name.take(1).uppercase()
        }

        // Rank 2
        if (top3.size >= 2) {
            val item = top3[1]
            val name = getName(item)
            val score = getScore(item)
            binding.tvPodium2Name.text = name
            binding.tvPodium2Score.text = "$score $unit"
            binding.tvPodium2Initial.text = name.take(1).uppercase()
        }

        // Rank 3
        if (top3.size >= 3) {
            val item = top3[2]
            val name = getName(item)
            val score = getScore(item)
            binding.tvPodium3Name.text = name
            binding.tvPodium3Score.text = "$score $unit"
            binding.tvPodium3Initial.text = name.take(1).uppercase()
        }
    }

    private fun updateUserRankBar(items: List<Any>, user: String, tab: Int) {
        val rankPos = items.indexOfFirst { getName(it) == user }
        val unit = if (tab == 0) "🏆" else "💰"

        if (rankPos != -1) {
            val item = items[rankPos]
            binding.tvUserRank.text = "#${rankPos + 1}"
            binding.tvUserScore.text = "${getScore(item)} $unit"
            binding.userRankCard.visibility = View.VISIBLE
        } else {
            // User not in top 50, fetch local stats
            val stats = profileManager.getProfileStats()
            val score = if (tab == 0) stats.highestScore else stats.currentCoins
            binding.tvUserRank.text = "#--"
            binding.tvUserScore.text = "$score $unit"
            binding.userRankCard.visibility = View.VISIBLE
        }
    }

    private fun getName(item: Any): String = when (item) {
        is HighScore -> item.userName
        is com.example.oyun.data.remote.HighScoreRemoteRepository.CoinRecord -> item.userName
        else -> "Anonim"
    }

    private fun getScore(item: Any): Int = when (item) {
        is HighScore -> item.score
        is com.example.oyun.data.remote.HighScoreRemoteRepository.CoinRecord -> item.coins
        else -> 0
    }

    class LeaderboardAdapter : RecyclerView.Adapter<LeaderboardAdapter.ViewHolder>() {
        private var items = listOf<Any>()
        private var currentTab = 0
        private var rankOffset = 4

        fun submitList(newItems: List<Any>, tab: Int, offset: Int) {
            items = newItems
            currentTab = tab
            rankOffset = offset
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemLeaderboardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position], rankOffset + position, currentTab)
        }

        override fun getItemCount() = items.size

        class ViewHolder(private val binding: ItemLeaderboardBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(item: Any, rank: Int, tab: Int) {
                binding.tvRank.text = "#$rank"
                
                if (item is HighScore) {
                    binding.tvUserName.text = item.userName
                    binding.tvScore.text = item.score.toString()
                    binding.tvUnit.text = "🏆"
                } else if (item is com.example.oyun.data.remote.HighScoreRemoteRepository.CoinRecord) {
                    binding.tvUserName.text = item.userName
                    binding.tvScore.text = item.coins.toString()
                    binding.tvUnit.text = "💰"
                }
            }
        }
    }
}
