package com.jeevan.aibookstore

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.*

class ViewOrdersActivity : AppCompatActivity() {

    private lateinit var database: FirebaseDatabase
    private lateinit var recyclerView: RecyclerView
    private lateinit var adminAdapter: AdminOrdersAdapter
    private val allOrders = mutableListOf<OrderModel>()
    private val filteredOrders = mutableListOf<OrderModel>()

    private lateinit var progressBar: ProgressBar
    private lateinit var emptyState: LinearLayout
    private lateinit var totalRevenueText: TextView

    private var currentFilter = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_view_orders)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            insets
        }

        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        initViews()
        setupFilters()
        fetchAllOrders()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.ordersRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyState = findViewById(R.id.emptyState)
        totalRevenueText = findViewById(R.id.totalRevenueText)
        val backBtn = findViewById<CardView>(R.id.backBtn)

        recyclerView.layoutManager = LinearLayoutManager(this)

        adminAdapter = AdminOrdersAdapter(filteredOrders) { order ->
            showUpdateStatusDialog(order)
        }
        recyclerView.adapter = adminAdapter

        backBtn.setOnClickListener { finish() }
    }

    private fun setupFilters() {
        val filterAll = findViewById<TextView>(R.id.filterAll)
        val filterOrdered = findViewById<TextView>(R.id.filterOrdered)
        val filterDelivered = findViewById<TextView>(R.id.filterDelivered)
        val filterCancelled = findViewById<TextView>(R.id.filterCancelled)

        val filters = listOf(filterAll, filterOrdered, filterDelivered, filterCancelled)

        updateFilterUI(filters, filterAll)

        filters.forEach { textView ->
            textView.setOnClickListener {
                currentFilter = when (textView.text.toString()) {
                    "Pending" -> "Ordered"
                    else -> textView.text.toString()
                }
                updateFilterUI(filters, textView)
                applyFilter()
            }
        }
    }

    private fun updateFilterUI(allFilters: List<TextView>, selected: TextView) {
        val defaultBgColor = ContextCompat.getColor(this, R.color.glass_bg)
        val defaultTextColor = ContextCompat.getColor(this, R.color.nav_item_color)
        val selectedBgColor = ContextCompat.getColor(this, R.color.accent_primary)

        allFilters.forEach {
            it.setBackgroundResource(R.drawable.glass_card)
            it.backgroundTintList = ColorStateList.valueOf(defaultBgColor)
            it.setTextColor(defaultTextColor)
        }
        selected.setBackgroundResource(R.drawable.category_chip)
        selected.backgroundTintList = ColorStateList.valueOf(selectedBgColor)
        selected.setTextColor(Color.WHITE)
    }

    private fun applyFilter() {
        filteredOrders.clear()
        when (currentFilter) {
            "All" -> filteredOrders.addAll(allOrders)
            "Ordered" -> filteredOrders.addAll(allOrders.filter { 
                it.status == "Ordered" || it.status == "Preparing" || it.status == "Processing" || it.status == "Shipped" 
            })
            "Delivered" -> filteredOrders.addAll(allOrders.filter { it.status == "Delivered" })
            "Cancelled" -> filteredOrders.addAll(allOrders.filter { it.status == "Cancelled" })
        }
        adminAdapter.notifyDataSetChanged()

        if (filteredOrders.isEmpty()) {
            emptyState.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
        } else {
            emptyState.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
        }
    }

    private fun fetchAllOrders() {
        progressBar.visibility = View.VISIBLE

        database.reference.child("Orders")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    allOrders.clear()
                    var revenue = 0.0

                    for (data in snapshot.children) {
                        try {
                            val order = data.getValue(OrderModel::class.java)
                            if (order != null) {
                                // Ensure orderId is populated from the key if field is missing
                                val finalOrderId = if (order.orderId.isEmpty()) data.key ?: "" else order.orderId
                                val updatedOrder = order.copy(orderId = finalOrderId)
                                
                                allOrders.add(updatedOrder)
                                revenue += updatedOrder.totalAmount
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }

                    totalRevenueText.text = "₹${String.format("%.2f", revenue)}"
                    
                    allOrders.sortByDescending {
                        when (val t = it.timestamp) {
                            is Long -> t
                            is Map<*, *> -> t[".sv"] as? Long ?: 0L
                            else -> 0L
                        }
                    }
                    applyFilter()
                    progressBar.visibility = View.GONE
                }

                override fun onCancelled(error: DatabaseError) {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this@ViewOrdersActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun showUpdateStatusDialog(order: OrderModel) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_update_status, null)
        val dialog = AlertDialog.Builder(this, R.style.CustomAlertDialog).setView(dialogView).create()

        val statusRadioGroup = dialogView.findViewById<RadioGroup>(R.id.statusRadioGroup)
        val btnSaveStatus = dialogView.findViewById<Button>(R.id.btnSaveStatus)

        when (order.status) {
            "Ordered" -> dialogView.findViewById<RadioButton>(R.id.statusOrdered).isChecked = true
            "Preparing", "Processing" -> dialogView.findViewById<RadioButton>(R.id.statusProcessing).isChecked = true
            "Shipped" -> dialogView.findViewById<RadioButton>(R.id.statusShipped).isChecked = true
            "Delivered" -> dialogView.findViewById<RadioButton>(R.id.statusDelivered).isChecked = true
            "Cancelled" -> dialogView.findViewById<RadioButton>(R.id.statusCancelled).isChecked = true
        }

        btnSaveStatus.setOnClickListener {
            val selectedRadioButtonId = statusRadioGroup.checkedRadioButtonId
            if (selectedRadioButtonId != -1) {
                val selectedStatus = dialogView.findViewById<RadioButton>(selectedRadioButtonId).text.toString()
                updateOrderStatus(order, selectedStatus)
                dialog.dismiss()
            } else {
                Toast.makeText(this, "Please select a status", Toast.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }

    private fun updateOrderStatus(order: OrderModel, newStatus: String) {
        if (order.orderId.isEmpty()) {
            Toast.makeText(this, "Error: Missing Order ID", Toast.LENGTH_SHORT).show()
            return
        }

        val updates = HashMap<String, Any>()
        updates["/Orders/${order.orderId}/status"] = newStatus
        if (order.userId.isNotEmpty()) {
            updates["/Users/${order.userId}/Orders/${order.orderId}/status"] = newStatus
        }

        database.reference.updateChildren(updates)
            .addOnSuccessListener {
                if (order.userId.isNotEmpty()) {
                    sendStatusUpdateNotification(order.userId, order.orderId, newStatus)
                }
                Toast.makeText(this, "Order status updated to $newStatus", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to update status: ${e.message}", Toast.LENGTH_SHORT).show()
            }

    }

    private fun sendStatusUpdateNotification(userId: String, orderId: String, status: String) {
        val notifRef = database.reference.child("Users").child(userId).child("Notifications").push()
        val notification = NotificationModel(
            id = notifRef.key ?: "",
            title = "Order Update: $status",
            message = "The status of your order #$orderId has been updated to: $status.",
            timestamp = System.currentTimeMillis()
        )
        notifRef.setValue(notification)
    }
}