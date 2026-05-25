package com.example.gallerygo.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.gallerygo.R
import com.example.gallerygo.databinding.ItemVenueRowBinding
import com.example.gallerygo.model.Venue

/**
 * Adapter for the vertical list of venues.
 * Uses ListAdapter for efficient real-time updates.
 */
class VenueRowAdapter(
    private val onItemClick: (Venue) -> Unit
) : ListAdapter<Venue, VenueRowAdapter.VenueViewHolder>(VenueDiffCallback()) {

    inner class VenueViewHolder(private val binding: ItemVenueRowBinding) :
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(venue: Venue) {
            binding.tvVenueName.text = venue.name
            binding.tvDistance.text = venue.distance
            
            binding.ivThumbnail.load(venue.imageUrl) {
                crossfade(true)
                placeholder(R.drawable.bg_circle_light_gray)
                error(R.drawable.bg_circle_light_gray)
            }

            binding.root.setOnClickListener { onItemClick(venue) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VenueViewHolder {
        val binding = ItemVenueRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VenueViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VenueViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class VenueDiffCallback : DiffUtil.ItemCallback<Venue>() {
        override fun areItemsTheSame(oldItem: Venue, newItem: Venue): Boolean {
            return oldItem.documentId == newItem.documentId || (oldItem.id == newItem.id && oldItem.id.isNotBlank())
        }

        override fun areContentsTheSame(oldItem: Venue, newItem: Venue): Boolean {
            return oldItem == newItem
        }
    }
}
