package com.jeevan.aibookstore

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions

class TrendingStoryAdapter(private val storyList: List<Story>) :
    RecyclerView.Adapter<TrendingStoryAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val title: TextView = itemView.findViewById(R.id.trendingTitle)
        val author: TextView = itemView.findViewById(R.id.trendingAuthor)
        val genre: TextView = itemView.findViewById(R.id.trendingGenreChip)
        val image: ImageView = itemView.findViewById(R.id.trendingImage)
        val ratingText: TextView = itemView.findViewById(R.id.storyRatingText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_trending_story, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val story = storyList[position]
        holder.title.text = story.title
        holder.author.text = story.author
        holder.genre.text = story.genre
        holder.ratingText.text = "⭐ ${String.format("%.1f", story.avgRating)}"

        // Load image using Glide with improved error handling
        val requestOptions = RequestOptions()
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(R.drawable.animated_gradient)
            .error(R.drawable.book_card)

        val imageUrl = if (story.imageUrl.isNullOrEmpty()) {
            "https://images.unsplash.com/photo-1543005157-865a503a97e7" // Fallback cover
        } else {
            story.imageUrl
        }

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .apply(requestOptions)
            .centerCrop()
            .into(holder.image)

        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, ReadStoryActivity::class.java)
            intent.putExtra("STORY_ID", story.id)
            intent.putExtra("STORY_TITLE", story.title)
            intent.putExtra("STORY_CONTENT", story.content)
            intent.putExtra("STORY_AUTHOR", story.author)
            intent.putExtra("STORY_PRICE", story.price)
            intent.putExtra("STORY_IMAGE", story.imageUrl)
            context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = storyList.size
}