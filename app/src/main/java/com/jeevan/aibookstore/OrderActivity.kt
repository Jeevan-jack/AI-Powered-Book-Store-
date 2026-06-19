package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.cardview.widget.CardView

class OrderActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order)

        // 1. Retrieve data from Intent
        val storyId = intent.getStringExtra("STORY_ID") ?: ""
        val storyTitle = intent.getStringExtra("STORY_TITLE") ?: "Books Bundle"
        val storyImage = intent.getStringExtra("STORY_IMAGE") ?: ""
        val quantity = intent.getIntExtra("QUANTITY", 1)
        val finishType = intent.getStringExtra("FINISH") ?: "Digital/Standard"
        val totalAmount = intent.getDoubleExtra("TOTAL_PRICE", 0.0)

        // CATCH THE CART FLAG
        val isFromCart = intent.getBooleanExtra("FROM_CART", false)

        val backBtn = findViewById<CardView>(R.id.backBtn)
        val continueBtn = findViewById<AppCompatButton>(R.id.continueToPaymentBtn)
        val previewTitle = findViewById<TextView>(R.id.previewTitle)
        val previewDetails = findViewById<TextView>(R.id.previewDetails)

        val nameInput = findViewById<EditText>(R.id.nameInput)
        val addressInput = findViewById<EditText>(R.id.addressInput)
        val cityInput = findViewById<EditText>(R.id.cityInput)
        val pincodeInput = findViewById<EditText>(R.id.pincodeInput)
        val phoneInput = findViewById<EditText>(R.id.phoneInput)

        // UI Setup
        previewTitle.text = storyTitle
        previewDetails.text = if (isFromCart) {
            getString(R.string.cart_items)
        } else {
            getString(R.string.order_preview_format, quantity, finishType)
        }

        backBtn.setOnClickListener {
            // Add a tiny scale animation for premium feel
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                finish() // Go back
                @Suppress("DEPRECATION")
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }.start()
        }

        continueBtn.setOnClickListener {
            if (validateInputs(nameInput, addressInput, cityInput, pincodeInput, phoneInput)) {
                val intent = Intent(this, PaymentActivity::class.java).apply {
                    putExtra("STORY_ID", storyId)
                    putExtra("STORY_TITLE", storyTitle)
                    putExtra("STORY_IMAGE", storyImage)
                    putExtra("QUANTITY", quantity)
                    putExtra("FINISH", finishType)
                    putExtra("TOTAL_PRICE", totalAmount)

                    // PASS THE CART FLAG TO PAYMENT PAGE
                    putExtra("FROM_CART", isFromCart)

                    putExtra("RECEIVER_NAME", nameInput.text.toString().trim())
                    putExtra("RECEIVER_ADDRESS", addressInput.text.toString().trim())
                    putExtra("RECEIVER_CITY", cityInput.text.toString().trim())
                    putExtra("RECEIVER_PINCODE", pincodeInput.text.toString().trim())
                    putExtra("RECEIVER_PHONE", phoneInput.text.toString().trim())
                }
                startActivity(intent)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }
        }
    }

    private fun validateInputs(n: EditText, a: EditText, c: EditText, p: EditText, ph: EditText): Boolean {
        if (n.text.isEmpty() || a.text.isEmpty() || ph.text.isEmpty() || c.text.isEmpty() || p.text.isEmpty()) {
            Toast.makeText(this, getString(R.string.error_fill_delivery), Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }
}