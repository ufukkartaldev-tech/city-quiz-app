package com.example.oyun.ui.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.oyun.data.remote.Friend
import com.example.oyun.data.remote.FriendRequest
import com.example.oyun.data.remote.FriendsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FriendsUiState(
    val isLoading: Boolean = true,
    val friends: List<Friend> = emptyList(),
    val incomingRequests: List<FriendRequest> = emptyList(),
    val error: String? = null
)

sealed interface FriendsUiEvent {
    data class ShowToast(val message: String) : FriendsUiEvent
}

@HiltViewModel
class FriendsViewModel @Inject constructor(
    private val friendsRepository: FriendsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FriendsUiState())
    val uiState: StateFlow<FriendsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<FriendsUiEvent>()
    val events: SharedFlow<FriendsUiEvent> = _events.asSharedFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            launch {
                friendsRepository.getFriends()
                    .catch { e ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = e.message
                        )
                    }
                    .collect { friendsList ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            friends = friendsList
                        )
                    }
            }

            launch {
                friendsRepository.getIncomingRequests()
                    .catch { /* ignore error or keep previous */ }
                    .collect { requestsList ->
                        _uiState.value = _uiState.value.copy(
                            incomingRequests = requestsList
                        )
                    }
            }
        }
    }

    fun sendFriendRequest(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            viewModelScope.launch {
                _events.emit(FriendsUiEvent.ShowToast("Lütfen bir kullanıcı adı veya e-posta girin"))
            }
            return
        }

        viewModelScope.launch {
            val result = friendsRepository.sendFriendRequestByQuery(trimmed)
            result.onSuccess { targetUsername ->
                _events.emit(FriendsUiEvent.ShowToast("$targetUsername kullanıcısına arkadaşlık isteği gönderildi!"))
            }.onFailure { error ->
                val message = when (error.message) {
                    "Already friends" -> "Bu kullanıcı ile zaten arkadaşsınız."
                    "Request already sent" -> "Bu kullanıcıya zaten bekleyen bir istek gönderilmiş."
                    "Not logged in" -> "İstek gönderebilmek için giriş yapmalısınız."
                    else -> error.message ?: "İstek gönderilemedi."
                }
                _events.emit(FriendsUiEvent.ShowToast(message))
            }
        }
    }

    fun acceptFriendRequest(requestId: String) {
        viewModelScope.launch {
            val result = friendsRepository.acceptFriendRequest(requestId)
            result.onSuccess {
                _events.emit(FriendsUiEvent.ShowToast("Arkadaşlık isteği kabul edildi!"))
            }.onFailure { error ->
                _events.emit(FriendsUiEvent.ShowToast(error.message ?: "İstek kabul edilemedi"))
            }
        }
    }

    fun rejectFriendRequest(requestId: String) {
        viewModelScope.launch {
            val result = friendsRepository.rejectFriendRequest(requestId)
            result.onSuccess {
                _events.emit(FriendsUiEvent.ShowToast("Arkadaşlık isteği reddedildi"))
            }.onFailure { error ->
                _events.emit(FriendsUiEvent.ShowToast(error.message ?: "İşlem başarısız"))
            }
        }
    }

    fun removeFriend(friendUid: String) {
        viewModelScope.launch {
            val result = friendsRepository.removeFriend(friendUid)
            result.onSuccess {
                _events.emit(FriendsUiEvent.ShowToast("Arkadaş silindi"))
            }.onFailure { error ->
                _events.emit(FriendsUiEvent.ShowToast(error.message ?: "Arkadaş silinemedi"))
            }
        }
    }
}
