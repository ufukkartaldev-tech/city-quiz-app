package com.example.oyun.ui.level

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.oyun.R
import com.example.oyun.databinding.ItemLevelCardBinding

class LevelAdapter(
    private var levels: List<LevelItem>,
    private val onLevelClick: (LevelItem) -> Unit
) : RecyclerView.Adapter<LevelAdapter.LevelViewHolder>() {

    inner class LevelViewHolder(private val binding: ItemLevelCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: LevelItem) {
            val context = binding.root.context

            binding.tvLevelNumber.text = item.levelNumber.toString()

            // Renk paleti seçimi
            val accentColorRes = when (item.levelNumber % 5) {
                1 -> R.color.neon_green
                2 -> R.color.neon_blue
                3 -> R.color.neon_purple
                4 -> R.color.neon_gold
                else -> R.color.neon_pink
            }
            val accentColor = ContextCompat.getColor(context, accentColorRes)
            val secondaryColor = ContextCompat.getColor(context, R.color.text_secondary)

            if (item.isUnlocked) {
                binding.cardLevel.alpha = 1.0f
                binding.cardLevel.isClickable = true
                binding.cardLevel.strokeColor = accentColor
                binding.tvLevelNumber.setTextColor(accentColor)

                // Yıldız gösterimi
                val starCount = item.stars.coerceAtLeast(1)
                binding.tvLevelStatus.text = "⭐".repeat(starCount)
                binding.tvLevelStatus.setTextColor(ContextCompat.getColor(context, R.color.neon_gold))

                // Şu anki seviye rozeti
                binding.tvCurrentBadge.visibility = if (item.isCurrentLevel) View.VISIBLE else View.GONE

                binding.cardLevel.setOnClickListener {
                    onLevelClick(item)
                }
            } else {
                binding.cardLevel.alpha = 0.5f
                binding.cardLevel.isClickable = false
                binding.cardLevel.strokeColor = secondaryColor
                binding.tvLevelNumber.setTextColor(secondaryColor)

                binding.tvLevelStatus.text = "Kilitli 🔒"
                binding.tvLevelStatus.setTextColor(secondaryColor)
                binding.tvCurrentBadge.visibility = View.GONE

                binding.cardLevel.setOnClickListener(null)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LevelViewHolder {
        val binding = ItemLevelCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return LevelViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LevelViewHolder, position: Int) {
        holder.bind(levels[position])
    }

    override fun getItemCount(): Int = levels.size

    fun updateList(newLevels: List<LevelItem>) {
        levels = newLevels
        notifyDataSetChanged()
    }
}
