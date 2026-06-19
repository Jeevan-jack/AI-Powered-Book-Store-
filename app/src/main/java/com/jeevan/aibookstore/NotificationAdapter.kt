package com.jeevan.aibookstore

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class NotificationAdapter(private val notifications: List<NotificationModel>) :
    RecyclerView.Adapter<NotificationAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.notifTitle)
        val message: TextView = view.findViewById(R.id.notifMessage)
        val time: TextView = view.findViewById(R.id.notifTime)
        val icon: ImageView = view.findViewById(R.id.notifIcon)
        val unreadDot: View = view.findViewById(R.id.unreadDot)

    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val notification = notifications[position]
        holder.title.text = notification.title
        holder.message.text = notification.message
        
        val timeAgo = DateUtils.getRelativeTimeSpanString(
            notification.timestamp,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS
        )
        holder.time.text = timeAgo
        
        // Premium indicator handling

        
        // Set icon based on title
        when {
            notification.title.contains("Order", true) -> {
                holder.icon.setImageResource(android.R.drawable.ic_menu_agenda)
            }
            notification.title.contains("Welcome", true) -> {
                holder.icon.setImageResource(android.R.drawable.ic_menu_myplaces)
            }
            else -> {
                holder.icon.setImageResource(android.R.drawable.ic_popup_reminder)
            }
        }


    }

    private fun markNotificationAsRead(notificationId: String) {
        if (notificationId.isEmpty()) return
        
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")
        
        db.reference.child("Users").child(uid).child("Notifications")
            .child(notificationId).child("isRead").setValue(true)
    }

    override fun getItemCount() = notifications.size
}