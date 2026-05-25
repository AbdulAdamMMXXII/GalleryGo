package com.example.gallerygo.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.gallerygo.databinding.ItemEventCardBinding
import com.example.gallerygo.model.Event

/**
 * Adapter for the vertical list of upcoming events.
 * Uses ListAdapter for efficient real-time updates.
 */
class EventAdapter(
    private val onItemClick: (Event) -> Unit
) : ListAdapter<Event, EventAdapter.EventViewHolder>(EventDiffCallback()) {

    inner class EventViewHolder(private val binding: ItemEventCardBinding) :
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(event: Event) {
            // Map event data to the view components
            binding.tvEventMonth.text = event.dateMonth
            binding.tvEventDay.text = event.dateDay
            binding.tvEventTitle.text = event.title
            binding.tvEventVenue.text = event.venueName
            binding.tvEventTime.text = event.timeRange
            binding.tvEventCategoryBadge.text = event.category
            
            binding.root.setOnClickListener { onItemClick(event) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val binding = ItemEventCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return EventViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class EventDiffCallback : DiffUtil.ItemCallback<Event>() {
        override fun areItemsTheSame(oldItem: Event, newItem: Event): Boolean {
            return oldItem.documentId == newItem.documentId || (oldItem.id == newItem.id && oldItem.id.isNotBlank())
        }

        override fun areContentsTheSame(oldItem: Event, newItem: Event): Boolean {
            return oldItem == newItem
        }
    }
}
