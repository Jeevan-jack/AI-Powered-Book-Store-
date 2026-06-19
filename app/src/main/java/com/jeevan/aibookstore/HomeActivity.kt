package com.jeevan.aibookstore

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import android.view.animation.AnimationUtils
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.util.*

class HomeActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var trendingRecyclerView: RecyclerView
    private lateinit var trendingAdapter: TrendingStoryAdapter
    private val trendingStories = mutableListOf<Story>()
    private lateinit var searchInput: EditText

    // 1. Define the Voice Result Launcher
    private val voiceResultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.get(0)
            if (!spokenText.isNullOrEmpty()) {
                searchInput.setText(spokenText)
                // Automatically trigger search after speaking
                performSearch(spokenText)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        val welcomeText = findViewById<TextView>(R.id.welcomeText)
        val aiBtn = findViewById<Button>(R.id.aiBtn)
        val categoryBtn = findViewById<TextView>(R.id.categoryBtn)
        val uploadBtn = findViewById<View>(R.id.uploadBtn)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
        val voiceBtn = findViewById<ImageButton>(R.id.voiceSearchBtn)
        val filterBtn = findViewById<View>(R.id.filterBtn)

        // Premium Notification Button Logic
        val notifBtn = findViewById<View>(R.id.notifBtn)
        val notifIcon = findViewById<ImageView>(R.id.notifIcon)
        val notifBadge = findViewById<View>(R.id.notifBadge)

        // Professional subtle animation (fade_in as requested, or you can use a custom shake)
        val shake = AnimationUtils.loadAnimation(this, android.R.anim.fade_in)
        notifIcon.startAnimation(shake)

        notifBtn.setOnClickListener {
            // Hide badge when clicked
            notifBadge.visibility = View.GONE
            
            val intent = Intent(this, NotificationActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right)
        }

        searchInput = findViewById(R.id.searchInput)

        val romanceBtn = findViewById<TextView>(R.id.romanceHomeBtn)
        val horrorBtn = findViewById<TextView>(R.id.horrorHomeBtn)
        val fantasyBtn = findViewById<TextView>(R.id.fantasyHomeBtn)
        val motivationBtn = findViewById<TextView>(R.id.motivationHomeBtn)

        // Setup Trending RecyclerView (Horizontal)
        trendingRecyclerView = findViewById(R.id.trendingRecyclerView)
        trendingRecyclerView.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        trendingAdapter = TrendingStoryAdapter(trendingStories)
        trendingRecyclerView.adapter = trendingAdapter

        fetchUserData(welcomeText)
        fetchTrendingStories()
        listenForOrderUpdates()

        // 2. Mic Button Click Logic
        voiceBtn.setOnClickListener {
            startVoiceInput()
        }

        // Filter Button Logic
        filterBtn.setOnClickListener {
            startActivity(Intent(this, CategoriesActivity::class.java))
        }

        // Search Logic
        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = searchInput.text.toString().trim()
                if (query.isNotEmpty()) {
                    performSearch(query)
                }
                true
            } else false
        }

        // Navigation
        bottomNav.selectedItemId = R.id.nav_home
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_categories -> {
                    startActivity(Intent(this, CategoriesActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_upload -> {
                    startActivity(Intent(this, UploadStoryActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_cart -> {
                    startActivity(Intent(this, CartActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }

        aiBtn.setOnClickListener { startActivity(Intent(this, AIStoryActivity::class.java)) }
        categoryBtn.setOnClickListener { startActivity(Intent(this, CategoriesActivity::class.java)) }
        uploadBtn.setOnClickListener { startActivity(Intent(this, UploadStoryActivity::class.java)) }

        fun openGenre(genre: String) {
            val intent = Intent(this, StoryListActivity::class.java)
            intent.putExtra("SELECTED_GENRE", genre)
            startActivity(intent)
        }

        romanceBtn.setOnClickListener { openGenre("Romance") }
        horrorBtn.setOnClickListener { openGenre("Horror") }
        fantasyBtn.setOnClickListener { openGenre("Fantasy") }
        motivationBtn.setOnClickListener { openGenre("Motivation") }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak the book title...")

        try {
            voiceResultLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Voice search not supported on your device", Toast.LENGTH_SHORT).show()
        }
    }

    private fun performSearch(query: String) {
        val intent = Intent(this, StoryListActivity::class.java)
        intent.putExtra("SEARCH_QUERY", query)
        startActivity(intent)
    }

    private fun fetchUserData(welcomeText: TextView) {
        val uid = auth.currentUser?.uid ?: return
        database.reference.child("Users").child(uid).child("name")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(s: DataSnapshot) {
                    val name = s.getValue(String::class.java)
                    if (!name.isNullOrEmpty()) welcomeText.text = "Welcome back, $name"
                }
                override fun onCancelled(e: DatabaseError) {}
            })
    }

    private fun fetchTrendingStories() {
        database.reference.child("Books")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val allStories = mutableListOf<Story>()
                    for (data in snapshot.children) {
                        data.getValue(Story::class.java)?.let { allStories.add(it) }
                    }
                    
                    // Filter: 1 story from each genre, total 5
                    val genres = listOf("Thriller", "Romance", "Horror", "Fantasy", "Motivation")
                    val filteredStories = mutableListOf<Story>()
                    
                    for (genre in genres) {
                        val storyFromGenre = allStories.find { it.genre?.equals(genre, ignoreCase = true) == true }
                        if (storyFromGenre != null) {
                            filteredStories.add(storyFromGenre)
                        }
                    }
                    
                    // If we have less than 5, add others that are not in the list yet
                    if (filteredStories.size < 5) {
                        for (s in allStories.reversed()) {
                            if (!filteredStories.contains(s)) {
                                filteredStories.add(s)
                            }
                            if (filteredStories.size >= 5) break
                        }
                    }

                    trendingStories.clear()
                    trendingStories.addAll(filteredStories.take(5))
                    trendingAdapter.notifyDataSetChanged()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun listenForOrderUpdates() {
        val uid = auth.currentUser?.uid ?: return
        val ordersRef = database.reference.child("Users").child(uid).child("Orders")

        ordersRef.addChildEventListener(object : ChildEventListener {
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                val status = snapshot.child("status").getValue(String::class.java)
                val title = snapshot.child("storyTitle").getValue(String::class.java)
                
                if (status != null && title != null) {
                    showLocalNotification("Order Updated!", "Your book '$title' is now: $status")
                }
            }
            
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun showLocalNotification(title: String, body: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "order_updates"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Order Updates", NotificationManager.IMPORTANCE_HIGH).apply {
                enableLights(true)
                lightColor = Color.CYAN
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.app_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setColor(Color.parseColor("#00BCD4"))
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
