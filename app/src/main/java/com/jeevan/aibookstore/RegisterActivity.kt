package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.button.MaterialButton

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Initialize Firebase Auth
        auth = FirebaseAuth.getInstance()

        // Initialize Firebase Database with your specific URL
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        // UI Elements
        val nameInput = findViewById<TextInputEditText>(R.id.nameInput)
        val emailInput = findViewById<TextInputEditText>(R.id.emailInput)
        val phoneInput = findViewById<TextInputEditText>(R.id.phoneInput)
        val passwordInput = findViewById<TextInputEditText>(R.id.passwordInput)
        val confirmPasswordInput = findViewById<TextInputEditText>(R.id.confirmPasswordInput)
        val registerBtn = findViewById<MaterialButton>(R.id.registerBtn)
        val loginText = findViewById<TextView>(R.id.loginText)

        // Go to Login Page
        loginText.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        registerBtn.setOnClickListener {
            val name = nameInput.text.toString().trim()
            val email = emailInput.text.toString().trim()
            val phone = phoneInput.text.toString().trim()
            val password = passwordInput.text.toString().trim()
            val confirmPassword = confirmPasswordInput.text.toString().trim()
            val role = "Reader" // Default role

            // Validation
            if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password != confirmPassword) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.length < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Create User in Firebase Auth
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        // Get the Unique ID (UID) created by Firebase for this user
                        val uid = auth.currentUser?.uid ?: ""

                        // Create a Map to store in Realtime Database
                        val userMap = HashMap<String, Any>()
                        userMap["uid"] = uid
                        userMap["name"] = name
                        userMap["email"] = email
                        userMap["phone"] = phone
                        userMap["role"] = role

                        // Store under "Users" -> "UNIQUE_UID"
                        database.reference.child("Users").child(uid)
                            .setValue(userMap)
                            .addOnSuccessListener {
                                // Send Welcome Notification
                                sendWelcomeNotification(uid, name)

                                Toast.makeText(this, "Registration Successful!", Toast.LENGTH_SHORT).show()
                                // Navigate to Login
                                startActivity(Intent(this, LoginActivity::class.java))
                                finish()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(this, "Database Error: ${e.message}", Toast.LENGTH_LONG).show()
                            }

                    } else {
                        Toast.makeText(this, "Registration Failed: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }

    private fun sendWelcomeNotification(uid: String, name: String) {
        val notifRef = database.reference.child("Users").child(uid).child("Notifications").push()
        val notification = NotificationModel(
            id = notifRef.key ?: "",
            title = "Welcome to AI Book Store! 📖",
            message = "Hi $name, welcome to our community! Start exploring and reading amazing stories.",
            timestamp = System.currentTimeMillis()
        )
        notifRef.setValue(notification)
    }
}
