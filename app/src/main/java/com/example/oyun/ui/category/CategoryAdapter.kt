package com.example.oyun.ui.category

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.oyun.R
import com.example.oyun.databinding.ItemCategoryBinding

/**
 * Kategori RecyclerView Adapter'ı
 */
class CategoryAdapter(
    private val onCategoryClick: (QuestionCategory) -> Unit
) : ListAdapter<QuestionCategory, CategoryAdapter.CategoryViewHolder>(CategoryDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CategoryViewHolder(binding, onCategoryClick)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class CategoryViewHolder(
        private val binding: ItemCategoryBinding,
        private val onCategoryClick: (QuestionCategory) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(category: QuestionCategory) {
            binding.apply {
                // Kategori adı
                tvCategoryName.text = category.name
                
                // İkon (emoji)
                tvCategoryIcon.text = category.icon
                
                // Soru sayısı
                tvQuestionCount.text = "${category.questionCount} Soru"
                
                // Renkleri uygula (Glass altındaki glow/bg için)
                viewCategoryBg.background?.setTint(category.color)
                viewIconGlow.background?.setTint(category.color)
                
                // Kilitli mi?
                if (category.isLocked) {
                    layoutLock.visibility = android.view.View.VISIBLE
                    tvRequiredLevel.text = "Level ${category.requiredLevel}"
                    cardCategory.isClickable = false
                } else {
                    layoutLock.visibility = android.view.View.GONE
                    cardCategory.isClickable = true
                    
                    // Tıklama
                    cardCategory.setOnClickListener {
                        onCategoryClick(category)
                    }
                }
                
                // Giriş Animasyonu
                root.alpha = 0f
                root.translationY = 50f
                root.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(400)
                    .setStartDelay(adapterPosition * 50L)
                    .start()
            }
        }
    }

    private class CategoryDiffCallback : DiffUtil.ItemCallback<QuestionCategory>() {
        override fun areItemsTheSame(oldItem: QuestionCategory, newItem: QuestionCategory): Boolean {
            return oldItem.code == newItem.code
        }

        override fun areContentsTheSame(oldItem: QuestionCategory, newItem: QuestionCategory): Boolean {
            return oldItem == newItem
        }
    }
}
