package com.jeevan.aibookstore

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions

class StoryAdapter(private val storyList: List<Story>) :
    RecyclerView.Adapter<StoryAdapter.StoryViewHolder>() {

    class StoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val title: TextView = itemView.findViewById(R.id.storyTitle)
        val author: TextView = itemView.findViewById(R.id.storyAuthor)
        val genre: TextView = itemView.findViewById(R.id.storyCategory)
        val readBtn: Button = itemView.findViewById(R.id.readBtn)
        val image: ImageView = itemView.findViewById(R.id.storyImage)
        val ratingText: TextView = itemView.findViewById(R.id.storyRatingText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.activity_story_item, parent, false)
        return StoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: StoryViewHolder, position: Int) {
        val story = storyList[position]

        holder.title.text = story.title
        holder.author.text = "By: ${story.author}"
        holder.genre.text = story.genre
        holder.ratingText.text = "⭐ ${String.format("%.1f", story.avgRating)}"

        // Improved Glide loading with centerCrop and better fallback
        val requestOptions = RequestOptions()
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(R.drawable.animated_gradient)
            .error(R.drawable.book_card) // Fallback to a themed card if image fails

        val imageUrl = if (story.imageUrl.isNullOrEmpty()) {
            "https://images.unsplash.com/photo-1543005157-865a503a97e7" // Default book cover
        } else {
            story.imageUrl
        }

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .apply(requestOptions)
            .centerCrop()
            .into(holder.image)

        holder.readBtn.setOnClickListener {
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