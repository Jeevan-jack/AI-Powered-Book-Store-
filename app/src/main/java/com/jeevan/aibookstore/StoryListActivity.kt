package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.database.*

class StoryListActivity : AppCompatActivity() {

    private lateinit var database: FirebaseDatabase
    private lateinit var storyRecyclerView: RecyclerView
    private lateinit var adapter: StoryAdapter
    private val storyList = mutableListOf<Story>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_story_list)

        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        // 1. Get Intent Data
        val selectedGenre = intent.getStringExtra("SELECTED_GENRE")
        val searchQuery = intent.getStringExtra("SEARCH_QUERY")

        val titleText = findViewById<TextView>(R.id.categoryTitle)

        // Update title based on what we are doing
        if (!searchQuery.isNullOrEmpty()) {
            titleText.text = "Results: $searchQuery"
        } else {
            titleText.text = selectedGenre ?: "All Stories"
        }

        val backBtn = findViewById<CardView>(R.id.backBtn)
        backBtn.setOnClickListener {
            // Add a tiny scale animation for premium feel
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                finish() // Go back
                @Suppress("DEPRECATION")
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }.start()
        }

        // RecyclerView Setup
        storyRecyclerView = findViewById(R.id.storyRecyclerView)
        storyRecyclerView.layoutManager = LinearLayoutManager(this)
        adapter = StoryAdapter(storyList)
        storyRecyclerView.adapter = adapter

        // 2. Fetch Logic
        if (!searchQuery.isNullOrEmpty()) {
            searchStoriesInFirebase(searchQuery)
        } else {
            fetchStoriesByGenre(selectedGenre ?: "Romance")
        }

        // Bottom Nav
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        bottomNav.selectedItemId = R.id.nav_categories
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> { startActivity(Intent(this, HomeActivity::class.java)); finish(); true }
                R.id.nav_categories -> { startActivity(Intent(this, CategoriesActivity::class.java)); finish(); true }
                R.id.nav_upload -> { startActivity(Intent(this, UploadStoryActivity::class.java)); finish(); true }
                R.id.nav_cart -> { startActivity(Intent(this, CartActivity::class.java)); finish(); true }
                R.id.nav_profile -> { startActivity(Intent(this, ProfileActivity::class.java)); finish(); true }
                else -> false
            }
        }
    }

    private fun fetchStoriesByGenre(genre: String) {
        database.reference.child("Books")
            .orderByChild("genre")
            .equalTo(genre)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    storyList.clear()
                    for (data in snapshot.children) {
                        data.getValue(Story::class.java)?.let { storyList.add(it) }
                    }
                    adapter.notifyDataSetChanged()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun searchStoriesInFirebase(query: String) {
        database.reference.child("Books")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    storyList.clear()
                    val lowerQuery = query.lowercase()
                    for (data in snapshot.children) {
                        val story = data.getValue(Story::class.java)
                        if (story != null) {
                            // Local filtering for Search (covers title, author, and genre)
                            if (story.title.lowercase().contains(lowerQuery) ||
                                story.author.lowercase().contains(lowerQuery) ||
                                story.genre.lowercase().contains(lowerQuery)) {
                                storyList.add(story)
                            }
                        }
                    }
                    adapter.notifyDataSetChanged()
                    if (storyList.isEmpty()) {
                        Toast.makeText(this@StoryListActivity, "No matches found", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }
}
