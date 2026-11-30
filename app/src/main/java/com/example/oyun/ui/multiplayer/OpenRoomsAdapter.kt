package com.example.oyun.ui.multiplayer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.oyun.data.GameRoom
import com.example.oyun.databinding.ItemOpenRoomBinding

/**
 * Displays active public multiplayer rooms waiting for an opponent.
 */
class OpenRoomsAdapter(
    private val onRoomClick: (GameRoom) -> Unit
) : ListAdapter<GameRoom, OpenRoomsAdapter.RoomViewHolder>(RoomDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoomViewHolder {
        val binding = ItemOpenRoomBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RoomViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RoomViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class RoomViewHolder(
        private val binding: ItemOpenRoomBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(room: GameRoom) {
            binding.hostNameText.text = room.hostName.ifBlank { "Misafir" }
            binding.joinButton.setOnClickListener { onRoomClick(room) }
            binding.root.setOnClickListener { onRoomClick(room) }
        }
    }

    private class RoomDiffCallback : DiffUtil.ItemCallback<GameRoom>() {
        override fun areItemsTheSame(oldItem: GameRoom, newItem: GameRoom): Boolean {
            return oldItem.roomId == newItem.roomId
        }

        override fun areContentsTheSame(oldItem: GameRoom, newItem: GameRoom): Boolean {
            return oldItem == newItem
        }
    }
}
