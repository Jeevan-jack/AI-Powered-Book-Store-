package com.jeevan.aibookstore

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class NotificationActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private val notifications = mutableListOf<NotificationModel>()
    private lateinit var adapter: NotificationAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notification)

        val backBtn = findViewById<View>(R.id.backBtn)
        backBtn.setOnClickListener {
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                finish()
                @Suppress("DEPRECATION")
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }.start()
        }

        recyclerView = findViewById(R.id.notifRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = NotificationAdapter(notifications)
        recyclerView.adapter = adapter

        val markAllReadBtn = findViewById<TextView>(R.id.markAllReadBtn)
        markAllReadBtn.setOnClickListener {
            markAllAsRead()
        }

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        db.reference.child("Users").child(uid).child("Notifications")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    notifications.clear()
                    var hasUnread = false
                    for (data in snapshot.children) {
                        val notif = data.getValue(NotificationModel::class.java)
                        if (notif != null) {
                            val notifWithId = if (notif.id.isEmpty()) {
                                notif.copy(id = data.key ?: "")
                            } else {
                                notif
                            }
                            notifications.add(notifWithId)
                            if (!notifWithId.isRead) hasUnread = true
                        }
                    }
                    notifications.sortByDescending { it.timestamp }
                    adapter.notifyDataSetChanged()

                    findViewById<LinearLayout>(R.id.emptyState).visibility =
                        if (notifications.isEmpty()) View.VISIBLE else View.GONE
                    
                    markAllReadBtn.visibility = if (hasUnread) View.VISIBLE else View.GONE
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun markAllAsRead() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")
        val ref = db.reference.child("Users").child(uid).child("Notifications")

        val updates = mutableMapOf<String, Any>()
        for (notif in notifications) {
            if (!notif.isRead) {
                updates["${notif.id}/isRead"] = true
            }
        }

        if (updates.isNotEmpty()) {
            ref.updateChildren(updates).addOnSuccessListener {
                Toast.makeText(this, "All notifications marked as read", Toast.LENGTH_SHORT).show()
            }
        }
    }
}