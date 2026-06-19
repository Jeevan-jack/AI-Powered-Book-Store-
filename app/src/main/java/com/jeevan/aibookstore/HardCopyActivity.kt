package com.jeevan.aibookstore

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.cardview.widget.CardView
import com.google.firebase.auth.FirebaseAuth

class HardCopyActivity : AppCompatActivity() {
    private var quantity = 1
    private var basePrice = 299.0 // Changed from hardcoded 1299 to a variable
    private var selectedFinish = "Soft Matte" // Default selection
    private var storyId: String = ""
    private var storyImage: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hard_copy)

        // 1. Get data from previous screen
        storyId = intent.getStringExtra("STORY_ID") ?: ""
        val storyTitle = intent.getStringExtra("STORY_TITLE") ?: "YOUR STORY"
        storyImage = intent.getStringExtra("STORY_IMAGE") ?: ""
        
        // --- FIX: GET PRICE FROM INTENT ---
        // This ensures the price from StoryData or Firebase travels here correctly.
        basePrice = intent.getDoubleExtra("STORY_PRICE", 299.0)
        if (basePrice <= 0) {
            // Fallback to StoryData if price is missing in Intent
            val match = StoryData.getStories().find { it.title == storyTitle }
            basePrice = match?.price ?: 299.0
        }

        val backBtn = findViewById<CardView>(R.id.backBtn)
        val previewTitle = findViewById<TextView>(R.id.previewTitle)
        val confirmOrderBtn = findViewById<AppCompatButton>(R.id.confirmOrderBtn)

        val plusBtn = findViewById<CardView>(R.id.plusBtn)
        val minusBtn = findViewById<CardView>(R.id.minusBtn)
        val quantityText = findViewById<TextView>(R.id.quantityText)
        val priceText = findViewById<TextView>(R.id.priceText)

        val matteOption = findViewById<CardView>(R.id.matteOption)
        val glossyOption = findViewById<CardView>(R.id.glossyOption)

        // Set Initial Values
        previewTitle.text = storyTitle
        updatePrice(priceText, quantityText)
        updateFinishSelection(matteOption, glossyOption)

        backBtn.setOnClickListener { finish() }

        // Quantity Plus
        plusBtn.setOnClickListener {
            if (quantity < 10) {
                quantity++
                updatePrice(priceText, quantityText)
            } else {
                Toast.makeText(this, "Maximum 10 copies allowed", Toast.LENGTH_SHORT).show()
            }
        }

        // Quantity Minus
        minusBtn.setOnClickListener {
            if (quantity > 1) {
                quantity--
                updatePrice(priceText, quantityText)
            }
        }

        // Style Selection
        matteOption.setOnClickListener {
            selectedFinish = "Soft Matte"
            updateFinishSelection(matteOption, glossyOption)
        }

        glossyOption.setOnClickListener {
            selectedFinish = "High Gloss"
            updateFinishSelection(matteOption, glossyOption)
        }

        // 2. Pass all Unique Data to OrderActivity
        confirmOrderBtn.setOnClickListener {
            val intent = Intent(this, OrderActivity::class.java).apply {
                putExtra("STORY_ID", storyId)
                putExtra("STORY_TITLE", storyTitle)
                putExtra("STORY_IMAGE", storyImage)
                putExtra("QUANTITY", quantity)
                putExtra("FINISH", selectedFinish)
                putExtra("TOTAL_PRICE", (basePrice * quantity)) // Using the traveling basePrice
                putExtra("ORDER_TYPE", "HARD_COPY")
            }
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    private fun updateFinishSelection(matte: CardView, glossy: CardView) {
        val defaultColor = Color.parseColor("#1AFFFFFF") // Glass background
        val activeColor = Color.parseColor("#33BB86FC") // Accent background

        if (selectedFinish == "Soft Matte") {
            matte.setCardBackgroundColor(activeColor)
            glossy.setCardBackgroundColor(defaultColor)
            matte.cardElevation = 12f
            glossy.cardElevation = 0f
        } else {
            matte.setCardBackgroundColor(defaultColor)
            glossy.setCardBackgroundColor(activeColor)
            matte.cardElevation = 0f
            glossy.cardElevation = 12f
        }
    }

    private fun updatePrice(priceTextView: TextView, quantityTextView: TextView) {
        quantityTextView.text = quantity.toString()
        val total = basePrice * quantity
        priceTextView.text = "₹${String.format("%.2f", total)}"
    }
}
