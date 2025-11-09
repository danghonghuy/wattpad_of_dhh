package com.example.tinhhi.adapters

import android.util.Base64
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.tinhhi.R
import com.example.tinhhi.databinding.ItemCollectionCardBinding
import com.example.tinhhi.models.StoryCollection

class CollectionCardAdapter(
    private val collections: List<StoryCollection>,
    private val onCollectionClick: (StoryCollection) -> Unit
) : RecyclerView.Adapter<CollectionCardAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemCollectionCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCollectionCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val collection = collections[position]
        holder.binding.textViewCollectionTitle.text = collection.title

        if (collection.coverImageBase64.isNotEmpty()) {
            try {
                val imageBytes = Base64.decode(collection.coverImageBase64, Base64.DEFAULT)
                Glide.with(holder.itemView.context).asBitmap().load(imageBytes)
                    .placeholder(R.drawable.ic_image_placeholder).error(R.drawable.ic_broken_image)
                    .into(holder.binding.imageViewCover)
            } catch (e: Exception) {
                holder.binding.imageViewCover.setImageResource(R.drawable.ic_broken_image)
            }
        } else {
            holder.binding.imageViewCover.setImageResource(R.drawable.ic_image_placeholder)
        }

        holder.itemView.setOnClickListener { onCollectionClick(collection) }
    }

    override fun getItemCount(): Int = collections.size
}