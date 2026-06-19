package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ImageButton
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    private lateinit var totalBooksCount: TextView
    private lateinit var totalUsersCount: TextView
    private lateinit var totalOrdersCount: TextView
    private lateinit var revenueText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_dashboard)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initViews()
        setupClickListeners()

        if (auth.currentUser != null) {
            fetchStats()
        } else {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun initViews() {
        totalBooksCount = findViewById(R.id.totalBooksCount)
        totalUsersCount = findViewById(R.id.totalUsersCount)
        totalOrdersCount = findViewById(R.id.totalOrdersCount)
        revenueText = findViewById(R.id.revenueText)
    }

    private fun setupClickListeners() {
        findViewById<ImageButton>(R.id.logoutBtn).setOnClickListener {
            auth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        findViewById<CardView>(R.id.addBookAction).setOnClickListener {
            startActivity(Intent(this, AddBookActivity::class.java))
        }

        findViewById<CardView>(R.id.manageInventoryAction).setOnClickListener {
            startActivity(Intent(this, ManageInventoryActivity::class.java))
        }

        findViewById<CardView>(R.id.viewOrdersAction).setOnClickListener {
            startActivity(Intent(this, ViewOrdersActivity::class.java))
        }

        findViewById<CardView>(R.id.userManagementAction).setOnClickListener {
            startActivity(Intent(this, UserManagementActivity::class.java))
        }
    }

    private fun fetchStats() {
        database.reference.child("Books").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                totalBooksCount.text = snapshot.childrenCount.toString()
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e("AdminDash", "Books Error: ${error.message}")
            }
        })

        database.reference.child("Users").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var realUserCount = 0
                for (userSnapshot in snapshot.children) {
                    val email = userSnapshot.child("email").getValue(String::class.java)
                    if (email != "admin@gmail.com") {
                        realUserCount++
                    }
                }
                totalUsersCount.text = realUserCount.toString()
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e("AdminDash", "Users Error: ${error.message}")
            }
        })

        database.reference.child("Orders").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                totalOrdersCount.text = snapshot.childrenCount.toString()
                var totalRevenue = 0.0
                for (order in snapshot.children) {
                    val amountValue = order.child("totalAmount").value
                    val amount = amountValue?.toString()?.toDoubleOrNull() ?: 0.0
                    totalRevenue += amount
                }
                revenueText.text = "₹${String.format("%.2f", totalRevenue)}"
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e("AdminDash", "Orders Error: ${error.message}")
            }
        })
    }
}