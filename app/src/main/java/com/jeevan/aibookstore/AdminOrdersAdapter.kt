package com.jeevan.aibookstore

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import java.text.SimpleDateFormat
import java.util.*

class AdminOrdersAdapter(
    private val orderList: List<OrderModel>,
    private val onStatusClick: (OrderModel) -> Unit // Callback for status update
) : RecyclerView.Adapter<AdminOrdersAdapter.ViewHolder>() {

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val orderTitle = v.findViewById<TextView>(R.id.orderTitle)
        val orderDetails = v.findViewById<TextView>(R.id.orderDetails)
        val orderPrice = v.findViewById<TextView>(R.id.orderPrice)
        val orderDate = v.findViewById<TextView>(R.id.orderDate)
        val orderStatus = v.findViewById<TextView>(R.id.orderStatus)
        val customerName = v.findViewById<TextView>(R.id.customerName)
        val orderAddress = v.findViewById<TextView>(R.id.orderAddress) // Display full address
        val bookIcon = v.findViewById<ImageView>(R.id.bookIcon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_order, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(h: ViewHolder, p: Int) {
        val order = orderList[p]
        val context = h.itemView.context
        
        h.orderTitle.text = order.storyTitle
        h.orderDetails.text = "${order.quantity} Copy • ${order.finishType}"
        h.orderPrice.text = "₹${String.format("%.2f", order.totalAmount)}"
        h.customerName.text = "Customer: ${order.customerName}"
        h.orderAddress.text = "Address: ${order.address}"

        // Load image using Glide
        if (order.imageUrl.isNotEmpty()) {
            Glide.with(context)
                .load(order.imageUrl)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.animated_gradient)
                .error(R.drawable.animated_gradient)
                .into(h.bookIcon)
        } else {
            h.bookIcon.setImageResource(R.drawable.animated_gradient)
        }

        val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
        val time = when (val t = order.timestamp) {
            is Long -> t
            is Map<*, *> -> t[".sv"] as? Long ?: 0L
            else -> 0L
        }
        h.orderDate.text = sdf.format(Date(time))

        h.orderStatus.text = "Status: ${order.status}"

        // Set status text color
        when (order.status) {
            "Ordered", "Processing" -> h.orderStatus.setTextColor(Color.parseColor("#FFC107")) // Orange for pending
            "Shipped" -> h.orderStatus.setTextColor(Color.parseColor("#2196F3")) // Blue for shipped
            "Delivered" -> h.orderStatus.setTextColor(Color.parseColor("#4CAF50")) // Green for delivered
            "Cancelled" -> h.orderStatus.setTextColor(Color.parseColor("#F44336")) // Red for cancelled
            else -> h.orderStatus.setTextColor(Color.WHITE)
        }

        // Click listener for status update
        h.orderStatus.setOnClickListener {
            onStatusClick(order)
        }
    }

    override fun getItemCount() = orderList.size
}