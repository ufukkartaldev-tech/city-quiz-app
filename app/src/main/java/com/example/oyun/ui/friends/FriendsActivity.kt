package com.example.oyun.ui.friends

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.oyun.data.remote.Friend
import com.example.oyun.data.remote.FriendRequest
import com.example.oyun.databinding.ActivityFriendsBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class FriendsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFriendsBinding
    private val viewModel: FriendsViewModel by viewModels()

    private lateinit var friendsAdapter: FriendsAdapter
    private lateinit var requestsAdapter: FriendRequestsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFriendsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerViews()
        setupAddFriendButton()
        observeViewModel()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupRecyclerViews() {
        // Arkadaşlar Listesi
        friendsAdapter = FriendsAdapter(
            friends = emptyList(),
            onInviteClick = { friend -> inviteFriend(friend) },
            onRemoveClick = { friend -> confirmRemoveFriend(friend) }
        )
        binding.friendsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.friendsRecyclerView.adapter = friendsAdapter

        // Gelen İstekler Listesi
        requestsAdapter = FriendRequestsAdapter(
            requests = emptyList(),
            onAcceptClick = { request -> viewModel.acceptFriendRequest(request.id) },
            onRejectClick = { request -> viewModel.rejectFriendRequest(request.id) }
        )
        binding.requestsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.requestsRecyclerView.adapter = requestsAdapter
    }

    private fun setupAddFriendButton() {
        binding.addFriendFab.setOnClickListener {
            showAddFriendDialog()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        renderUiState(state)
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is FriendsUiEvent.ShowToast -> {
                                Toast.makeText(this@FriendsActivity, event.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun renderUiState(state: FriendsUiState) {
        binding.progressBar.visibility = if (state.isLoading && state.friends.isEmpty()) View.VISIBLE else View.GONE

        // Gelen İstekler
        if (state.incomingRequests.isNotEmpty()) {
            binding.layoutIncomingRequests.visibility = View.VISIBLE
            binding.tvRequestsHeader.text = "Gelen İstekler (${state.incomingRequests.size})"
            requestsAdapter.updateList(state.incomingRequests)
        } else {
            binding.layoutIncomingRequests.visibility = View.GONE
        }

        // Arkadaşlar
        friendsAdapter.updateList(state.friends)
        binding.tvFriendsHeader.text = "Arkadaşlarım (${state.friends.size})"
        binding.tvEmptyFriends.visibility = if (!state.isLoading && state.friends.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showAddFriendDialog() {
        val input = EditText(this).apply {
            hint = "Kullanıcı Adı veya E-posta"
            setSingleLine()
            setPadding(48, 32, 48, 32)
        }

        AlertDialog.Builder(this)
            .setTitle("Arkadaş Ekle")
            .setMessage("Eklemek istediğiniz kullanıcının kullanıcı adını veya e-postasını girin:")
            .setView(input)
            .setPositiveButton("İstek Gönder") { _, _ ->
                val query = input.text.toString().trim()
                if (query.isNotEmpty()) {
                    viewModel.sendFriendRequest(query)
                }
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun confirmRemoveFriend(friend: Friend) {
        val name = friend.username.ifEmpty { "bu kullanıcıyı" }
        AlertDialog.Builder(this)
            .setTitle("Arkadaşı Sil")
            .setMessage("$name arkadaş listenizden silinsin mi?")
            .setPositiveButton("Sil") { _, _ ->
                viewModel.removeFriend(friend.uid)
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    private fun inviteFriend(friend: Friend) {
        val name = friend.username.ifEmpty { "Arkadaşınız" }
        Toast.makeText(this, "$name oyuna davet edildi!", Toast.LENGTH_SHORT).show()
    }
}
