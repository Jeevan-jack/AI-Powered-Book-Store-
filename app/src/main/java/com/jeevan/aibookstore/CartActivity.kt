package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class CartActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var cartRecyclerView: RecyclerView
    private lateinit var cartAdapter: CartAdapter
    private val cartList = mutableListOf<Story>()
    private lateinit var totalAmountText: TextView
    private lateinit var emptyCartLayout: LinearLayout
    private var totalAmountSum: Double = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        totalAmountText = findViewById(R.id.totalAmountValue)
        emptyCartLayout = findViewById(R.id.emptyCartLayout)
        val orderBtn = findViewById<AppCompatButton>(R.id.orderBtn)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)

        cartRecyclerView = findViewById(R.id.cartRecyclerView)
        cartRecyclerView.layoutManager = LinearLayoutManager(this)
        
        cartAdapter = CartAdapter(cartList) { story ->
            removeFromCart(story)
        }
        cartRecyclerView.adapter = cartAdapter

        bottomNav.selectedItemId = R.id.nav_cart
        setupBottomNav(bottomNav)

        fetchCartItems()

        orderBtn.setOnClickListener {
            if (cartList.isEmpty()) {
                Toast.makeText(this, "Your cart is empty!", Toast.LENGTH_SHORT).show()
            } else {
                val intent = Intent(this, OrderActivity::class.java)
                intent.putExtra("STORY_TITLE", "Cart Items")
                intent.putExtra("TOTAL_PRICE", totalAmountSum)
                intent.putExtra("FROM_CART", true)
                startActivity(intent)
            }
        }
    }

    private fun fetchCartItems() {
        val uid = auth.currentUser?.uid ?: return
        val cartRef = database.reference.child("Users").child(uid).child("Cart")

        cartRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                cartList.clear()
                totalAmountSum = 0.0

                for (idSnapshot in snapshot.children) {
                    val story = idSnapshot.getValue(Story::class.java)
                    if (story != null) {
                        // 1. Ensure ID is present from the key
                        if (story.id.isEmpty()) story.id = idSnapshot.key ?: ""

                        // 2. Robust Price Logic: If 0.0, check snapshot manually or fallback to StoryData
                        if (story.price <= 0.0) {
                            val rawPrice = idSnapshot.child("price").value
                            if (rawPrice != null) {
                                story.price = rawPrice.toString().toDoubleOrNull() ?: 0.0
                            }
                            
                            // 3. Absolute Fallback: Search by title in StoryData.kt
                            if (story.price <= 0.0 && story.title.isNotEmpty()) {
                                val fallback = StoryData.getStories().find { 
                                    it.title.trim().equals(story.title.trim(), ignoreCase = true) 
                                }
                                if (fallback != null) {
                                    story.price = fallback.price
                                }
                            }
                        }

                        cartList.add(story)
                        totalAmountSum += story.price
                    }
                }

                cartAdapter.notifyDataSetChanged()
                updateUI()
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun removeFromCart(story: Story) {
        val uid = auth.currentUser?.uid ?: return
        if (story.id.isEmpty()) return

        database.reference.child("Users").child(uid).child("Cart").child(story.id)
            .removeValue()
            .addOnSuccessListener {
                Toast.makeText(this, "${story.title} removed", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateUI() {
        totalAmountText.text = "₹${String.format("%.2f", totalAmountSum)}"
        if (cartList.isEmpty()) {
            emptyCartLayout.visibility = View.VISIBLE
            cartRecyclerView.visibility = View.GONE
        } else {
            emptyCartLayout.visibility = View.GONE
            cartRecyclerView.visibility = View.VISIBLE
        }
    }

    private fun setupBottomNav(nav: BottomNavigationView) {
        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> { startActivity(Intent(this, HomeActivity::class.java)); finish(); true }
                R.id.nav_categories -> { startActivity(Intent(this, CategoriesActivity::class.java)); finish(); true }
                R.id.nav_upload -> { startActivity(Intent(this, UploadStoryActivity::class.java)); finish(); true }
                R.id.nav_cart -> true
                R.id.nav_profile -> { startActivity(Intent(this, ProfileActivity::class.java)); finish(); true }
                else -> false
            }
        }
    }
}
