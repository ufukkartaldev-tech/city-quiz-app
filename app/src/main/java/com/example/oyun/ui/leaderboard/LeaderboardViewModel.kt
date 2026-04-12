package com.example.oyun.ui.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.oyun.data.HighScore
import com.example.oyun.data.remote.HighScoreRemoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LeaderboardViewModel @Inject constructor(
    private val remoteRepo: HighScoreRemoteRepository
) : ViewModel() {

    sealed class LeaderboardState {
        object Loading : LeaderboardState()
        data class Success(val items: List<Any>) : LeaderboardState()
        data class Error(val message: String) : LeaderboardState()
    }

    private val _state = MutableStateFlow<LeaderboardState>(LeaderboardState.Loading)
    val state: StateFlow<LeaderboardState> = _state.asStateFlow()

    private var currentTab = 0 // 0: Scores, 1: Coins

    fun loadLeaderboard(tab: Int = currentTab) {
        currentTab = tab
        _state.value = LeaderboardState.Loading
        
        viewModelScope.launch {
            val result = if (tab == 0) {
                remoteRepo.getTopHighScores(50)
            } else {
                remoteRepo.getTopCoinLeaderboard(50)
            }

            result.onSuccess { items ->
                _state.value = LeaderboardState.Success(items)
            }.onFailure { e ->
                _state.value = LeaderboardState.Error(e.message ?: "Veriler yüklenemedi!")
            }
        }
    }
}
