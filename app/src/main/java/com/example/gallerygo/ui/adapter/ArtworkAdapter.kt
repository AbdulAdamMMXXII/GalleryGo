package com.example.gallerygo.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.gallerygo.R
import com.example.gallerygo.databinding.ItemArtworkCardBinding
import com.example.gallerygo.model.Artwork

/**
 * Adapter for displaying artwork cards in a 2-column grid.
 * Uses ListAdapter for efficient real-time updates.
 */
class ArtworkAdapter(
    private val onItemClick: (Artwork) -> Unit,
    private val onFavoriteClick: ((Artwork) -> Unit)? = null
) : ListAdapter<Artwork, ArtworkAdapter.ArtworkViewHolder>(ArtworkDiffCallback()) {

    inner class ArtworkViewHolder(private val binding: ItemArtworkCardBinding) :
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(artwork: Artwork) {
            binding.tvArtworkTitle.text = artwork.title
            binding.tvArtistName.text = artwork.artist
            
            binding.ivArtworkImage.load(artwork.imageUrl) {
                crossfade(true)
                placeholder(R.color.border_gray)
                error(R.color.border_gray)
            }

            // Update Favorite UI
            if (artwork.isFavorite) {
                binding.btnFavorite.setImageResource(android.R.drawable.btn_star_big_on)
                binding.btnFavorite.setColorFilter(binding.root.context.getColor(R.color.error_red))
            } else {
                binding.btnFavorite.setImageResource(android.R.drawable.btn_star_big_off)
                binding.btnFavorite.setColorFilter(binding.root.context.getColor(R.color.text_hint))
            }

            binding.btnFavorite.setOnClickListener { onFavoriteClick?.invoke(artwork) }
            binding.root.setOnClickListener { onItemClick(artwork) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArtworkViewHolder {
        val binding = ItemArtworkCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ArtworkViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ArtworkViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ArtworkDiffCallback : DiffUtil.ItemCallback<Artwork>() {
        override fun areItemsTheSame(oldItem: Artwork, newItem: Artwork): Boolean {
            return oldItem.documentId == newItem.documentId || (oldItem.id == newItem.id && oldItem.id.isNotBlank())
        }

        override fun areContentsTheSame(oldItem: Artwork, newItem: Artwork): Boolean {
            return oldItem == newItem
        }
    }
}
