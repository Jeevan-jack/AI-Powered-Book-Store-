package com.jeevan.aibookstore

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy

class InventoryAdminAdapter(
    private val bookList: List<Story>,
    private val onEditClick: (Story) -> Unit,
    private val onDeleteClick: (Story) -> Unit
) : RecyclerView.Adapter<InventoryAdminAdapter.ViewHolder>() {

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val title: TextView = v.findViewById(R.id.itemTitle)
        val author: TextView = v.findViewById(R.id.itemAuthor)
        val price: TextView = v.findViewById(R.id.itemPrice)
        val image: ImageView = v.findViewById(R.id.itemImage)
        val editBtn: View = v.findViewById(R.id.editBtn)
        val deleteBtn: View = v.findViewById(R.id.deleteBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_inventory_admin, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(h: ViewHolder, p: Int) {
        val book = bookList[p]
        val context = h.itemView.context
        h.title.text = book.title
        h.author.text = context.getString(R.string.book_author_genre_format, book.author, book.genre)
        h.price.text = context.getString(R.string.price_format, book.price)

        if (book.imageUrl.isNotEmpty()) {
            Glide.with(context)
                .load(book.imageUrl)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.animated_gradient)
                .error(R.drawable.animated_gradient)
                .into(h.image)
        } else {
            h.image.setImageResource(R.drawable.animated_gradient)
        }

        h.editBtn.setOnClickListener {
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                onEditClick(book)
            }.start()
        }

        h.deleteBtn.setOnClickListener {
            it.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                it.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                onDeleteClick(book)
            }.start()
        }
    }

    override fun getItemCount() = bookList.size
}