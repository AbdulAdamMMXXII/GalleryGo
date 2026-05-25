package com.example.gallerygo.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.gallerygo.R
import com.example.gallerygo.data.local.SavedItemEntity
import com.example.gallerygo.databinding.ItemVenueRowBinding

/**
 * Adapter for displaying saved items from Room.
 */
class SavedItemAdapter(
    private var items: List<SavedItemEntity>,
    private val onDeleteClick: (SavedItemEntity) -> Unit,
    private val onItemClick: (SavedItemEntity) -> Unit
) : RecyclerView.Adapter<SavedItemAdapter.SavedViewHolder>() {

    fun updateItems(newItems: List<SavedItemEntity>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class SavedViewHolder(private val binding: ItemVenueRowBinding) :
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(item: SavedItemEntity) {
            binding.tvVenueName.text = item.name
            binding.tvDistance.text = item.subtext
            
            binding.ivThumbnail.load(item.imageUrl) {
                crossfade(true)
                placeholder(R.drawable.bg_circle_light_gray)
                error(R.drawable.bg_circle_light_gray)
            }

            binding.root.setOnClickListener { onItemClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SavedViewHolder {
        val binding = ItemVenueRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SavedViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SavedViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size
}
