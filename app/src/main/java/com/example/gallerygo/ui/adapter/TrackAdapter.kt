package com.example.gallerygo.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.gallerygo.R
import com.example.gallerygo.databinding.ItemTrackBinding
import com.example.gallerygo.model.Track

/**
 * Adapter for the track list in the Audio Guide screen.
 * Uses ListAdapter for efficient real-time updates of track status.
 */
class TrackAdapter(
    private val onTrackClick: (Track, Int) -> Unit
) : ListAdapter<Track, TrackAdapter.TrackViewHolder>(TrackDiffCallback()) {

    inner class TrackViewHolder(private val binding: ItemTrackBinding) :
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(track: Track, position: Int) {
            binding.tvTrackNumber.text = track.number.toString()
            binding.tvTrackName.text = track.title
            binding.tvTrackArtist.text = track.artist
            binding.tvTrackDuration.text = track.duration
            
            // Highlight active track
            if (track.isActive) {
                binding.llTrackContainer.setBackgroundResource(R.color.background_light)
                binding.tvTrackName.setTextColor(binding.root.context.getColor(R.color.primary))
            } else {
                binding.llTrackContainer.setBackgroundResource(R.color.surface_white)
                binding.tvTrackName.setTextColor(binding.root.context.getColor(R.color.text_primary))
            }

            binding.root.setOnClickListener { onTrackClick(track, position) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrackViewHolder {
        val binding = ItemTrackBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return TrackViewHolder(binding)
    }

    // Binds data from the list item to the UI views for a specific position
    override fun onBindViewHolder(holder: TrackViewHolder, position: Int) {
        holder.bind(getItem(position), position)
    }

    // Optimises RecyclerView updates by calculating the difference between two lists
    class TrackDiffCallback : DiffUtil.ItemCallback<Track>() {
        override fun areItemsTheSame(oldItem: Track, newItem: Track): Boolean {
            return oldItem.documentId == newItem.documentId || (oldItem.id == newItem.id && oldItem.id.isNotBlank())
        }

        override fun areContentsTheSame(oldItem: Track, newItem: Track): Boolean {
            return oldItem == newItem
        }
    }
}
