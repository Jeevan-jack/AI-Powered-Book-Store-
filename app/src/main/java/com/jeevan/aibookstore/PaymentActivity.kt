package com.jeevan.aibookstore

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue

class PaymentActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        // 1. Get Data from previous activities
        val storyId = intent.getStringExtra("STORY_ID") ?: "MULTIPLE_ITEMS"
        val storyTitle = intent.getStringExtra("STORY_TITLE") ?: "Cart Bundle"
        val storyImage = intent.getStringExtra("STORY_IMAGE") ?: ""
        val quantity = intent.getIntExtra("QUANTITY", 1)
        val finishType = intent.getStringExtra("FINISH") ?: "Standard"
        val totalAmount = intent.getDoubleExtra("TOTAL_PRICE", 0.0)
        val isFromCart = intent.getBooleanExtra("FROM_CART", false)

        // Get Address Details
        val name = intent.getStringExtra("RECEIVER_NAME") ?: ""
        val address = intent.getStringExtra("RECEIVER_ADDRESS") ?: ""
        val city = intent.getStringExtra("RECEIVER_CITY") ?: ""
        val pincode = intent.getStringExtra("RECEIVER_PINCODE") ?: ""
        val phone = intent.getStringExtra("RECEIVER_PHONE") ?: ""

        // Find views
        val backBtn = findViewById<androidx.cardview.widget.CardView>(R.id.backBtn)
        val summaryTitle = findViewById<TextView>(R.id.summaryTitle)
        val summaryQty = findViewById<TextView>(R.id.summaryQty)
        val summaryFinish = findViewById<TextView>(R.id.summaryFinish)
        val subtotalPrice = findViewById<TextView>(R.id.subtotalPrice)
        val totalAmountText = findViewById<TextView>(R.id.totalAmountText)
        val payNowBtn = findViewById<AppCompatButton>(R.id.payNowBtn)

        val upiOption = findViewById<MaterialCardView>(R.id.upiOption)
        val qrOption = findViewById<MaterialCardView>(R.id.qrOption)
        val cardOption = findViewById<MaterialCardView>(R.id.cardOption)
        
        val upiRadio = findViewById<RadioButton>(R.id.upiRadio)
        val qrRadio = findViewById<RadioButton>(R.id.qrRadio)
        val cardRadio = findViewById<RadioButton>(R.id.cardRadio)
        
        val upiDetailsContainer = findViewById<LinearLayout>(R.id.upiDetailsContainer)
        val qrDetailsContainer = findViewById<LinearLayout>(R.id.qrDetailsContainer)
        val cardDetailsContainer = findViewById<LinearLayout>(R.id.cardDetailsContainer)
        
        val qrAmountMsg = findViewById<TextView>(R.id.qrAmountMsg)
        val upiIdEdit = findViewById<TextInputEditText>(R.id.upiIdEdit)
        val cardNumberEdit = findViewById<TextInputEditText>(R.id.cardNumberEdit)
        val cardExpiryEdit = findViewById<TextInputEditText>(R.id.cardExpiryEdit)
        val cardCvvEdit = findViewById<TextInputEditText>(R.id.cardCvvEdit)

        // Set UI Data
        summaryTitle.text = storyTitle
        summaryQty.text = if (isFromCart) "Items from Cart" else "x$quantity"
        summaryFinish.text = if (isFromCart) "Premium Bundle" else "$finishType Finish"
        subtotalPrice.text = "₹${String.format("%.2f", totalAmount)}"
        totalAmountText.text = "₹${String.format("%.2f", totalAmount)}"
        qrAmountMsg.text = "Scan this QR to pay ₹${String.format("%.2f", totalAmount)}"

        backBtn.setOnClickListener { finish() }

        // Selection Logic for 3 options
        upiOption.setOnClickListener {
            selectPaymentMethod(upiRadio, qrRadio, cardRadio, upiDetailsContainer, qrDetailsContainer, cardDetailsContainer)
            updateUIState(upiOption, listOf(qrOption, cardOption))
        }

        qrOption.setOnClickListener {
            selectPaymentMethod(qrRadio, upiRadio, cardRadio, qrDetailsContainer, upiDetailsContainer, cardDetailsContainer)
            updateUIState(qrOption, listOf(upiOption, cardOption))
        }

        cardOption.setOnClickListener {
            selectPaymentMethod(cardRadio, upiRadio, qrRadio, cardDetailsContainer, upiDetailsContainer, qrDetailsContainer)
            updateUIState(cardOption, listOf(upiOption, qrOption))
        }

        payNowBtn.setOnClickListener {
            if (totalAmount <= 0) {
                Toast.makeText(this, "Amount Error", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // Validation
            if (upiRadio.isChecked) {
                if (upiIdEdit.text.isNullOrBlank()) {
                    upiIdEdit.error = "Enter UPI ID"
                    return@setOnClickListener
                }
            } else if (cardRadio.isChecked) {
                if (cardNumberEdit.text.isNullOrBlank() || cardNumberEdit.text?.length != 16) {
                    cardNumberEdit.error = "Enter valid 16-digit card number"
                    return@setOnClickListener
                }
                if (cardExpiryEdit.text.isNullOrBlank()) {
                    cardExpiryEdit.error = "Enter expiry"
                    return@setOnClickListener
                }
                if (cardCvvEdit.text.isNullOrBlank() || cardCvvEdit.text?.length != 3) {
                    cardCvvEdit.error = "Enter 3-digit CVV"
                    return@setOnClickListener
                }
            } else if (qrRadio.isChecked) {
                // For QR, we assume they scan and pay, then click confirm
                Toast.makeText(this, "Verifying QR Payment...", Toast.LENGTH_SHORT).show()
            }

            processPayment(storyId, storyTitle, storyImage, quantity, finishType, totalAmount, name, address, city, pincode, phone, isFromCart, payNowBtn)
        }
    }

    private fun selectPaymentMethod(
        selectedRadio: RadioButton, 
        unselectedRadio1: RadioButton, 
        unselectedRadio2: RadioButton,
        selectedContainer: View,
        unselectedContainer1: View,
        unselectedContainer2: View
    ) {
        selectedRadio.isChecked = true
        unselectedRadio1.isChecked = false
        unselectedRadio2.isChecked = false
        
        selectedContainer.visibility = View.VISIBLE
        unselectedContainer1.visibility = View.GONE
        unselectedContainer2.visibility = View.GONE
    }

    private fun updateUIState(selected: MaterialCardView, unselectedList: List<MaterialCardView>) {
        // Selected State (Purple glow)
        selected.setCardBackgroundColor(Color.parseColor("#33BB86FC"))
        selected.strokeWidth = 4 
        selected.strokeColor = Color.parseColor("#BB86FC")
        
        // Unselected State (Glass look)
        for (unselected in unselectedList) {
            unselected.setCardBackgroundColor(Color.parseColor("#1AFFFFFF"))
            unselected.strokeWidth = 2
            unselected.strokeColor = Color.parseColor("#26FFFFFF")
        }
    }

    private fun processPayment(
        storyId: String, title: String, imageUrl: String, qty: Int, finish: String, total: Double,
        name: String, addr: String, city: String, pin: String, phone: String,
        isFromCart: Boolean, btn: AppCompatButton
    ) {
        btn.isEnabled = false
        btn.text = "Processing..."

        val uid = auth.currentUser?.uid ?: return

        val orderId = database.reference.child("Orders").push().key ?: ""
        val orderMap = HashMap<String, Any>()
        orderMap["orderId"] = orderId
        orderMap["userId"] = uid
        orderMap["storyId"] = storyId
        orderMap["storyTitle"] = title
        orderMap["imageUrl"] = imageUrl
        orderMap["quantity"] = qty
        orderMap["finishType"] = finish
        orderMap["totalAmount"] = total
        orderMap["customerName"] = name
        orderMap["address"] = "$addr, $city - $pin"
        orderMap["phone"] = phone
        orderMap["status"] = "Preparing"
        orderMap["timestamp"] = ServerValue.TIMESTAMP

        database.reference.child("Orders").child(orderId).setValue(orderMap)
            .addOnSuccessListener {
                database.reference.child("Users").child(uid).child("Orders").child(orderId).setValue(orderMap)
                    .addOnSuccessListener {
                        if (isFromCart) {
                            database.reference.child("Users").child(uid).child("Cart").removeValue()
                        }
                        sendOrderNotification(uid, orderId)
                        Toast.makeText(this, "Order Confirmed! ✨", Toast.LENGTH_LONG).show()
                        val intent = Intent(this, HomeActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    }
            }
            .addOnFailureListener {
                btn.isEnabled = true
                btn.text = "Pay Securely"
                Toast.makeText(this, "Order failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun sendOrderNotification(uid: String, orderId: String) {
        val notifRef = database.reference.child("Users").child(uid).child("Notifications").push()
        val notification = NotificationModel(
            id = notifRef.key ?: "",
            title = "Order Placed! 🎉",
            message = "Your order #$orderId has been placed successfully and is being prepared.",
            timestamp = System.currentTimeMillis()
        )
        notifRef.setValue(notification)
    }
}