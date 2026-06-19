package com.jeevan.aibookstore

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions

class CartAdapter(
    private val cartList: List<Story>,
    private val onRemoveClick: (Story) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    class CartViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.cartStoryTitle)
        val author: TextView = view.findViewById(R.id.cartStoryAuthor)
        val price: TextView = view.findViewById(R.id.cartStoryPrice)
        val image: ImageView = view.findViewById(R.id.cartStoryImage)
        val removeBtn: View = view.findViewById(R.id.removeCartBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.activity_cart_item, parent, false)
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val story = cartList[position]
        holder.title.text = story.title
        holder.author.text = story.author
        holder.price.text = "₹${story.price}"

        // Improved Glide loading
        val requestOptions = RequestOptions()
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(R.drawable.animated_gradient)
            .error(R.drawable.book_card)

        val imageUrl = if (story.imageUrl.isNullOrEmpty()) {
            "https://images.unsplash.com/photo-1543005157-865a503a97e7"
        } else {
            story.imageUrl
        }

        Glide.with(holder.itemView.context)
            .load(imageUrl)
            .apply(requestOptions)
            .centerCrop()
            .into(holder.image)
        
        holder.removeBtn.setOnClickListener {
            it.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                it.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                onRemoveClick(story)
            }.start()
        }
    }

    override fun getItemCount() = cartList.size
}