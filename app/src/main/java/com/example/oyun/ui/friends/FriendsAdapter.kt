package com.example.oyun.ui.friends

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.oyun.data.remote.Friend
import com.example.oyun.databinding.ItemFriendBinding

class FriendsAdapter(
    private var friends: List<Friend>,
    private val onInviteClick: (Friend) -> Unit,
    private val onRemoveClick: (Friend) -> Unit = {}
) : RecyclerView.Adapter<FriendsAdapter.FriendViewHolder>() {

    inner class FriendViewHolder(private val binding: ItemFriendBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(friend: Friend) {
            val displayName = friend.username.ifEmpty { "İsimsiz Arkadaş" }
            binding.friendName.text = displayName

            val onlineStatus = if (friend.isOnline) "Çevrimiçi" else "Çevrimdışı"
            val info = "Seviye ${friend.level} • ${friend.score} Puan • $onlineStatus"
            binding.tvFriendInfo.text = info

            binding.inviteButton.setOnClickListener { onInviteClick(friend) }
            binding.btnRemoveFriend.setOnClickListener { onRemoveClick(friend) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FriendViewHolder {
        val binding = ItemFriendBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FriendViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FriendViewHolder, position: Int) {
        holder.bind(friends[position])
    }

    override fun getItemCount() = friends.size

    fun updateList(newList: List<Friend>) {
        friends = newList
        notifyDataSetChanged()
    }
}
