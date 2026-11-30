package com.example.oyun.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.example.oyun.databinding.ActivityLevelSelectionBinding
import com.example.oyun.ui.level.LevelAdapter
import com.example.oyun.ui.level.LevelSelectionViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class LevelSelectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLevelSelectionBinding
    private val viewModel: LevelSelectionViewModel by viewModels()
    private lateinit var levelAdapter: LevelAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLevelSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Toolbar navigation
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        setupRecyclerView()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        // Oyundan dönüldüğünde açılan yeni seviyeleri yenile
        viewModel.loadLevels()
    }

    private fun setupRecyclerView() {
        levelAdapter = LevelAdapter(emptyList()) { levelItem ->
            startLevel(levelItem.levelNumber)
        }
        binding.levelsRecyclerView.layoutManager = GridLayoutManager(this, 2)
        binding.levelsRecyclerView.adapter = levelAdapter
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.levels.collect { levelList ->
                    levelAdapter.updateList(levelList)
                }
            }
        }
    }

    private fun startLevel(level: Int) {
        val intent = Intent(this, GameActivity::class.java).apply {
            putExtra(com.example.oyun.utils.IntentKeys.LEVEL, level)
            putExtra(com.example.oyun.utils.IntentKeys.IS_NEW_GAME, true)
        }
        startActivity(intent)
    }
}
