package com.jeevan.aibookstore

import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RatingBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.util.*

class ReviewAdapter(private val reviewList: List<ReviewModel>) :
    RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder>() {

    class ReviewViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val userName: TextView = itemView.findViewById(R.id.reviewUserName)
        val date: TextView = itemView.findViewById(R.id.reviewDate)
        val rating: RatingBar = itemView.findViewById(R.id.reviewRating)
        val comment: TextView = itemView.findViewById(R.id.reviewComment)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_review, parent, false)
        return ReviewViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReviewViewHolder, position: Int) {
        val review = reviewList[position]
        holder.userName.text = review.userName
        holder.rating.rating = review.rating
        holder.comment.text = review.comment
        
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.timeInMillis = review.timestamp
        val dateStr = DateFormat.format("dd MMM yyyy", calendar).toString()
        holder.date.text = dateStr
    }

    override fun getItemCount(): Int = reviewList.size
}