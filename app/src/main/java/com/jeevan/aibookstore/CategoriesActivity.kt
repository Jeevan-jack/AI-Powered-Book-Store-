package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

class CategoriesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_categories)

        val loveBtn = findViewById<Button>(R.id.loveBtn)
        val horrorBtn = findViewById<Button>(R.id.horrorBtn)
        val fantasyBtn = findViewById<Button>(R.id.fantasyBtn)
        val motivationBtn = findViewById<Button>(R.id.motivationBtn)
        val thrillerBtn = findViewById<Button>(R.id.thrillerBtn)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)

        // Set Categories as selected in the navigation bar
        bottomNav.selectedItemId = R.id.nav_categories

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_categories -> true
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

        /**
         * Function to open StoryListActivity.
         * We pass the "SELECTED_GENRE" extra so the next page
         * knows to filter the "Books" table by this genre.
         */
        fun openGenre(genre: String) {
            val intent = Intent(this, StoryListActivity::class.java)
            intent.putExtra("SELECTED_GENRE", genre)
            startActivity(intent)
        }

        // Mapping buttons to the Categories used in AddBookActivity
        loveBtn.setOnClickListener { openGenre("Romance") }
        horrorBtn.setOnClickListener { openGenre("Horror") }
        fantasyBtn.setOnClickListener { openGenre("Fantasy") }
        motivationBtn.setOnClickListener { openGenre("Motivation") }
        thrillerBtn.setOnClickListener { openGenre("Thriller") }
    }
}