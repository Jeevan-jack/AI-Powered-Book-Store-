package com.jeevan.aibookstore

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class AddBookActivity : AppCompatActivity() {

    private lateinit var database: FirebaseDatabase
    private val categories = arrayOf("Romance", "Horror", "Fantasy", "Motivation", "Thriller")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_book)

        // Initialize Database with your specific URL
        val dbUrl = "https://ai-book-store-22e55-default-rtdb.firebaseio.com/"
        database = FirebaseDatabase.getInstance(dbUrl)

        // Handle Window Insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val backBtn = findViewById<CardView>(R.id.backBtn)
        val bookTitleInput = findViewById<EditText>(R.id.bookTitleInput)
        val authorInput = findViewById<EditText>(R.id.authorInput)
        val categorySpinner = findViewById<Spinner>(R.id.categorySpinner)
        val priceInput = findViewById<EditText>(R.id.priceInput)
        val imageUrlInput = findViewById<EditText>(R.id.imageUrlInput)
        val storyInput = findViewById<EditText>(R.id.storyInput)
        val addBookBtn = findViewById<AppCompatButton>(R.id.addBookBtn)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)

        // Setup Spinner
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        categorySpinner.adapter = adapter

        backBtn.setOnClickListener { finish() }

        addBookBtn.setOnClickListener {
            val title = bookTitleInput.text.toString().trim()
            val author = authorInput.text.toString().trim()
            val category = categorySpinner.selectedItem.toString()
            val priceStr = priceInput.text.toString().trim()
            val imageUrl = imageUrlInput.text.toString().trim()
            val storyContent = storyInput.text.toString().trim()

            // 1. Validation
            if (title.isEmpty() || author.isEmpty() || priceStr.isEmpty() || imageUrl.isEmpty() || storyContent.isEmpty()) {
                Toast.makeText(this, getString(R.string.error_fill_fields), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Auth Check
            val currentUser = FirebaseAuth.getInstance().currentUser
            if (currentUser == null) {
                Toast.makeText(this, getString(R.string.error_must_login), Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            val price = priceStr.toDoubleOrNull() ?: 0.0

            // Show loading state
            progressBar.visibility = View.VISIBLE
            addBookBtn.visibility = View.INVISIBLE
            addBookBtn.isEnabled = false

            // 3. Generate Unique Key
            val bookRef = database.reference.child("Books").push()
            val bookId = bookRef.key ?: ""

            // 4. Create the Story Object
            val book = Story(
                id = bookId,
                userId = currentUser.uid,
                title = title,
                author = author,
                genre = category,
                price = price,
                imageUrl = imageUrl,
                content = storyContent
            )

            // 5. Save to Firebase Books node
            bookRef.setValue(book)
                .addOnSuccessListener {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this, getString(R.string.book_added_success), Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    progressBar.visibility = View.GONE
                    addBookBtn.visibility = View.VISIBLE
                    addBookBtn.isEnabled = true
                    Log.e("FirebaseError", "Failed: ${e.message}")

                    if (e.message?.contains("Permission denied") == true) {
                        Toast.makeText(this, getString(R.string.permission_denied_admin), Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, getString(R.string.error_generic, e.message ?: "Unknown error"), Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
}