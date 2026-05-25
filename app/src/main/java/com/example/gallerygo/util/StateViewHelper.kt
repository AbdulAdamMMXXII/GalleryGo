package com.example.gallerygo.util

import android.view.View
import androidx.annotation.DrawableRes
import com.example.gallerygo.databinding.LayoutStatePlaceholderBinding

/**
 * Helper to manage the visibility and content of the reusable empty/error state layout.
 */
object StateViewHelper {

    fun showEmptyState(
        binding: LayoutStatePlaceholderBinding,
        @DrawableRes iconRes: Int,
        title: String,
        description: String,
        actionText: String? = null,
        onActionClick: (() -> Unit)? = null
    ) {
        binding.llStateContainer.visibility = View.VISIBLE
        binding.ivStateIcon.setImageResource(iconRes)
        binding.tvStateTitle.text = title
        binding.tvStateDescription.text = description
        
        if (actionText != null) {
            binding.btnStateAction.visibility = View.VISIBLE
            binding.btnStateAction.text = actionText
            binding.btnStateAction.setOnClickListener { onActionClick?.invoke() }
        } else {
            binding.btnStateAction.visibility = View.GONE
        }
    }

    fun showErrorState(
        binding: LayoutStatePlaceholderBinding,
        onRetryClick: () -> Unit
    ) {
        binding.llStateContainer.visibility = View.VISIBLE
        binding.ivStateIcon.setImageResource(android.R.drawable.ic_dialog_alert)
        binding.tvStateTitle.text = "Connection Error"
        binding.tvStateDescription.text = "We couldn't load the data. Please check your internet connection."
        binding.btnStateAction.visibility = View.VISIBLE
        binding.btnStateAction.text = "Retry"
        binding.btnStateAction.setOnClickListener { onRetryClick() }
    }

    fun hide(binding: LayoutStatePlaceholderBinding) {
        binding.llStateContainer.visibility = View.GONE
    }
}
