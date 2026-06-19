package com.jeevan.aibookstore

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class FavoritesActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var favoritesRecyclerView: RecyclerView
    private lateinit var emptyFavoritesLayout: LinearLayout
    private val favoriteList = mutableListOf<Story>()
    private lateinit var storyAdapter: StoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorites)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        favoritesRecyclerView = findViewById(R.id.favoritesRecyclerView)
        emptyFavoritesLayout = findViewById(R.id.emptyFavoritesLayout)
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

        favoritesRecyclerView.layoutManager = LinearLayoutManager(this)
        storyAdapter = StoryAdapter(favoriteList)
        favoritesRecyclerView.adapter = storyAdapter

        fetchFavorites()
    }

    private fun fetchFavorites() {
        val uid = auth.currentUser?.uid ?: return
        val favRef = database.reference.child("Users").child(uid).child("Favorites")

        favRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                favoriteList.clear()
                for (storySnapshot in snapshot.children) {
                    val story = storySnapshot.getValue(Story::class.java)
                    if (story != null) {
                        favoriteList.add(story)
                    }
                }
                
                storyAdapter.notifyDataSetChanged()
                
                if (favoriteList.isEmpty()) {
                    emptyFavoritesLayout.visibility = View.VISIBLE
                    favoritesRecyclerView.visibility = View.GONE
                } else {
                    emptyFavoritesLayout.visibility = View.GONE
                    favoritesRecyclerView.visibility = View.VISIBLE
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }
}