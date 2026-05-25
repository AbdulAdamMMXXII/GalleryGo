package com.example.gallerygo.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.gallerygo.R
import com.example.gallerygo.databinding.ItemVenueCardBinding
import com.example.gallerygo.model.Venue

/**
 * Adapter for the horizontal Featured Venues carousel on the Home screen.
 * Uses ListAdapter for efficient updates and smooth animations.
 */
class VenueCardAdapter(
    private val onItemClick: (Venue) -> Unit
) : ListAdapter<Venue, VenueCardAdapter.VenueViewHolder>(VenueDiffCallback()) {

    inner class VenueViewHolder(private val binding: ItemVenueCardBinding) :
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(venue: Venue) {
            binding.tvVenueName.text = venue.name
            binding.tvVenueLocation.text = venue.location
            binding.tvVenueCategory.text = venue.category
            
            // Using Coil to load the venue image
            binding.ivVenueImage.load(venue.imageUrl) {
                crossfade(true)
                placeholder(R.color.border_gray)
                error(R.color.border_gray)
            }

            binding.root.setOnClickListener { onItemClick(venue) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VenueViewHolder {
        val binding = ItemVenueCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VenueViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VenueViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class VenueDiffCallback : DiffUtil.ItemCallback<Venue>() {
        override fun areItemsTheSame(oldItem: Venue, newItem: Venue): Boolean {
            return (oldItem.documentId == newItem.documentId) || (oldItem.id == newItem.id && oldItem.id.isNotBlank())
        }

        override fun areContentsTheSame(oldItem: Venue, newItem: Venue): Boolean {
            return oldItem == newItem
        }
    }
}
