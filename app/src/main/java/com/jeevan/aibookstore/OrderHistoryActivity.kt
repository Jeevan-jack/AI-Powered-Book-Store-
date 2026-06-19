package com.jeevan.aibookstore

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class OrderHistoryActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var orderRecyclerView: RecyclerView
    private lateinit var adapter: OrderHistoryAdapter
    private val orderList = mutableListOf<OrderModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_history)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        val backBtn = findViewById<View>(R.id.backBtn)
        val activeCountText = findViewById<TextView>(R.id.activeCountText)
        val completedCountText = findViewById<TextView>(R.id.completedCountText)

        // Setup RecyclerView
        orderRecyclerView = findViewById(R.id.orderRecyclerView)
        orderRecyclerView.layoutManager = LinearLayoutManager(this)
        adapter = OrderHistoryAdapter(orderList)
        orderRecyclerView.adapter = adapter

        backBtn.setOnClickListener {
            // Add a tiny scale animation for premium feel
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                finish() // Go back
                @Suppress("DEPRECATION")
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }.start()
        }

        // Fetch user's unique order history
        fetchUserOrders(activeCountText, completedCountText)
    }

    private fun fetchUserOrders(activeTxt: TextView, completedTxt: TextView) {
        val uid = auth.currentUser?.uid ?: return

        // Listening to the User's unique Orders folder
        database.reference.child("Users").child(uid).child("Orders")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    orderList.clear()
                    var activeCount = 0
                    var completedCount = 0

                    for (orderSnapshot in snapshot.children) {
                        val order = orderSnapshot.getValue(OrderModel::class.java)
                        if (order != null) {
                            orderList.add(order)
                            // Logic: If status is 'Delivered', it's completed. Otherwise, it's active.
                            if (order.status == "Delivered") completedCount++ else activeCount++
                        }
                    }

                    // Sort: Newest orders at the top
                    orderList.sortByDescending {
                        if (it.timestamp is Long) it.timestamp else 0L
                    }

                    adapter.notifyDataSetChanged()

                    // Update the Stat Cards at the top
                    activeTxt.text = activeCount.toString()
                    completedTxt.text = completedCount.toString()
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@OrderHistoryActivity, getString(R.string.error_database), Toast.LENGTH_SHORT).show()
                }
            })
    }
}
