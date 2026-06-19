package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class UploadStoryActivity : AppCompatActivity() {

    private lateinit var database: FirebaseDatabase
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_upload_story)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        // Initialize UI Elements
        val storyTitle = findViewById<EditText>(R.id.storyTitle)
        val authorName = findViewById<EditText>(R.id.authorName)
        val storyCategory = findViewById<EditText>(R.id.storyCategory)
        val storyPrice = findViewById<EditText>(R.id.storyPrice)
        val imageUrlInput = findViewById<EditText>(R.id.imageUrlInput)
        val storyContent = findViewById<EditText>(R.id.storyContent)
        val publishBtn = findViewById<AppCompatButton>(R.id.publishBtn)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)

        // Set 'Upload' as selected in navigation
        bottomNav.selectedItemId = R.id.nav_upload

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> { startActivity(Intent(this, HomeActivity::class.java)); finish(); true }
                R.id.nav_categories -> { startActivity(Intent(this, CategoriesActivity::class.java)); finish(); true }
                R.id.nav_upload -> true
                R.id.nav_cart -> { startActivity(Intent(this, CartActivity::class.java)); finish(); true }
                R.id.nav_profile -> { startActivity(Intent(this, ProfileActivity::class.java)); finish(); true }
                else -> false
            }
        }

        publishBtn.setOnClickListener {
            val title = storyTitle.text.toString().trim()
            val author = authorName.text.toString().trim()
            val category = storyCategory.text.toString().trim()
            val priceStr = storyPrice.text.toString().trim()
            val imageUrl = imageUrlInput.text.toString().trim()
            val content = storyContent.text.toString().trim()
            val currentUser = auth.currentUser

            // 1. Check if user is logged in
            if (currentUser == null) {
                Toast.makeText(this, "Please login to publish", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Validation
            if (title.isEmpty() || author.isEmpty() || category.isEmpty() || content.isEmpty() || priceStr.isEmpty()) {
                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 3. Prepare Data
            val price = priceStr.toDoubleOrNull() ?: 0.0
            val finalImageUrl = if (imageUrl.isEmpty()) "https://images.unsplash.com/photo-1543005157-865a503a97e7" else imageUrl

            // 4. Generate Unique Book ID
            val storyId = database.reference.child("Books").push().key ?: return@setOnClickListener

            // 5. Create the Story Object (MUST include userId to be visible in "My Stories")
            val newStory = Story(
                id = storyId,
                userId = currentUser.uid, // THIS LINKS THE BOOK TO THE USER
                title = title,
                author = author,
                genre = category,
                content = content,
                price = price,
                imageUrl = finalImageUrl
            )

            // 6. Save to Realtime Database
            database.reference.child("Books").child(storyId).setValue(newStory)
                .addOnSuccessListener {
                    // Send notification to the user
                    sendUploadNotification(currentUser.uid, title)

                    Toast.makeText(this, "Story Published Successfully!", Toast.LENGTH_SHORT).show()

                    // Go back to the 'My Published Stories' page to see the result
                    startActivity(Intent(this, MyPublishedStoriesActivity::class.java))
                    finish()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failed to publish: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun sendUploadNotification(uid: String, title: String) {
        val notifRef = database.reference.child("Users").child(uid).child("Notifications").push()
        val notification = NotificationModel(
            id = notifRef.key ?: "",
            title = "Story Published! 📚",
            message = "Congratulations! Your story '$title' has been published successfully.",
            timestamp = System.currentTimeMillis()
        )
        notifRef.setValue(notification)
    }
}