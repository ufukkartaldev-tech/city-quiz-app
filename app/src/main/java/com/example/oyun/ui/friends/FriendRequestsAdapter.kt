package com.example.oyun.ui.friends

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.oyun.data.remote.FriendRequest
import com.example.oyun.databinding.ItemFriendRequestBinding

class FriendRequestsAdapter(
    private var requests: List<FriendRequest>,
    private val onAcceptClick: (FriendRequest) -> Unit,
    private val onRejectClick: (FriendRequest) -> Unit
) : RecyclerView.Adapter<FriendRequestsAdapter.RequestViewHolder>() {

    inner class RequestViewHolder(private val binding: ItemFriendRequestBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(request: FriendRequest) {
            val displayName = request.fromUsername.ifEmpty { "İsimsiz Kullanıcı" }
            binding.tvRequesterName.text = displayName
            binding.btnAcceptRequest.setOnClickListener { onAcceptClick(request) }
            binding.btnRejectRequest.setOnClickListener { onRejectClick(request) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
        val binding = ItemFriendRequestBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RequestViewHolder, position: Int) {
        holder.bind(requests[position])
    }

    override fun getItemCount() = requests.size

    fun updateList(newList: List<FriendRequest>) {
        requests = newList
        notifyDataSetChanged()
    }
}
