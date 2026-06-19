package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class MyPublishedStoriesActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: StoryAdapter
    private val storyList = mutableListOf<Story>()
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyState: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_published_stories)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        recyclerView = findViewById(R.id.storiesRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyState = findViewById(R.id.emptyState)
        val backBtn = findViewById<CardView>(R.id.backBtn)
        val startWritingBtn = findViewById<AppCompatButton>(R.id.startWritingBtn)

        recyclerView.layoutManager = LinearLayoutManager(this)
        // We reuse your existing StoryAdapter
        adapter = StoryAdapter(storyList)
        recyclerView.adapter = adapter

        backBtn.setOnClickListener {
            // Add a tiny scale animation for premium feel
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                finish() // Go back
                @Suppress("DEPRECATION")
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }.start()
        }

        startWritingBtn.setOnClickListener {
            startActivity(Intent(this, UploadStoryActivity::class.java))
            finish()
        }

        fetchUserStories()
    }

    private fun fetchUserStories() {
        val uid = auth.currentUser?.uid ?: return
        progressBar.visibility = View.VISIBLE

        // Querying the "Books" table where "userId" matches the logged-in user
        database.reference.child("Books")
            .orderByChild("userId")
            .equalTo(uid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    storyList.clear()
                    progressBar.visibility = View.GONE

                    if (snapshot.exists()) {
                        for (data in snapshot.children) {
                            val story = data.getValue(Story::class.java)
                            if (story != null) {
                                storyList.add(story)
                            }
                        }
                        adapter.notifyDataSetChanged()
                        emptyState.visibility = View.GONE
                        recyclerView.visibility = View.VISIBLE
                    } else {
                        emptyState.visibility = View.VISIBLE
                        recyclerView.visibility = View.GONE
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this@MyPublishedStoriesActivity, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }
}