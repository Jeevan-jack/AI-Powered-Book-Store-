package com.jeevan.aibookstore

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.text.SimpleDateFormat
import java.util.*

class OrderHistoryAdapter(private val orderList: List<OrderModel>) :
    RecyclerView.Adapter<OrderHistoryAdapter.ViewHolder>() {

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val title = v.findViewById<TextView>(R.id.orderTitle)
        val price = v.findViewById<TextView>(R.id.orderPrice)
        val details = v.findViewById<TextView>(R.id.orderDetails)
        val date = v.findViewById<TextView>(R.id.orderDate)
        val image = v.findViewById<ImageView>(R.id.orderBookImage)

        // Stepper Views
        val dot1 = v.findViewById<View>(R.id.step1_dot)
        val dot2 = v.findViewById<View>(R.id.step2_dot)
        val dot3 = v.findViewById<View>(R.id.step3_dot)
        val dot4 = v.findViewById<View>(R.id.step4_dot)
        val line1 = v.findViewById<View>(R.id.line1)
        val line2 = v.findViewById<View>(R.id.line2)
        val line3 = v.findViewById<View>(R.id.line3)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_order_history, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(h: ViewHolder, p: Int) {
        val o = orderList[p]
        h.title.text = o.storyTitle
        h.price.text = "₹${o.totalAmount}"
        h.details.text = "${o.quantity} Copy • ${o.finishType}"

        // Set Image
        Glide.with(h.itemView.context)
            .load(o.imageUrl)
            .placeholder(R.drawable.book_card)
            .into(h.image)

        // Set Date
        if (o.timestamp is Long) {
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            h.date.text = "Ordered on: ${sdf.format(Date(o.timestamp))}"
        }

        // --- STEPPER LOGIC ---
        resetStepper(h)
        when (o.status) {
            "Ordered" -> { setCompleted(h.dot1) }
            "Preparing" -> { setCompleted(h.dot1, h.line1, h.dot2) }
            "Shipped" -> { setCompleted(h.dot1, h.line1, h.dot2, h.line2, h.dot3) }
            "Delivered" -> { setCompleted(h.dot1, h.line1, h.dot2, h.line2, h.dot3, h.line3, h.dot4) }
            "Cancelled" -> { setCancelled(h.dot1, h.dot2, h.dot3, h.dot4) }
        }
    }

    private fun setCompleted(vararg views: View) {
        val green = Color.parseColor("#4CAF50")
        views.forEach { it.backgroundTintList = ColorStateList.valueOf(green) }
    }

    private fun setCancelled(vararg views: View) {
        val red = Color.parseColor("#F44336")
        views.forEach { it.backgroundTintList = ColorStateList.valueOf(red) }
    }

    private fun resetStepper(h: ViewHolder) {
        val gray = Color.parseColor("#33FFFFFF")
        listOf(h.dot1, h.dot2, h.dot3, h.dot4, h.line1, h.line2, h.line3).forEach {
            it.backgroundTintList = ColorStateList.valueOf(gray)
        }
    }

    override fun getItemCount() = orderList.size
}