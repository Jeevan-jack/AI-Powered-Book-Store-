package com.jeevan.aibookstore

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.firebase.storage.FirebaseStorage

class ProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private lateinit var storage: FirebaseStorage

    private lateinit var profileName: TextView
    private lateinit var profileEmail: TextView
    private lateinit var profilePhone: TextView
    private lateinit var profileImage: ImageView

    private var imageUri: Uri? = null

    companion object {
        private const val TAG = "ProfileActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")
        storage = FirebaseStorage.getInstance()

        // Find views
        profileName = findViewById(R.id.profileName)
        profileEmail = findViewById(R.id.profileEmail)
        profilePhone = findViewById(R.id.profilePhone)
        profileImage = findViewById(R.id.profileImageView)

        val avatarCard = findViewById<androidx.cardview.widget.CardView>(R.id.avatarCard)
        val editProfileBtn = findViewById<ImageView>(R.id.editProfileBtn)
        val myLibraryBtn = findViewById<Button>(R.id.myLibraryBtn)
        val myStoriesBtn = findViewById<Button>(R.id.myStoriesBtn)
        val myFavoritesBtn = findViewById<Button>(R.id.myFavoritesBtn)
        val myOrdersBtn = findViewById<Button>(R.id.myOrdersBtn)
        val logoutBtn = findViewById<Button>(R.id.logoutBtn)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)

        bottomNav.selectedItemId = R.id.nav_profile
        setupBottomNav(bottomNav)

        fetchUserData()

        val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val selectedUri = result.data?.data
                if (selectedUri != null) {
                    imageUri = selectedUri
                    Glide.with(this).load(imageUri).circleCrop().into(profileImage)
                    uploadImageToFirebase(imageUri!!)
                }
            }
        }

        avatarCard.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            pickImageLauncher.launch(intent)
        }

        editProfileBtn.setOnClickListener { showEditDialog() }

        myLibraryBtn.setOnClickListener {
            startActivity(Intent(this, PdfLibraryActivity::class.java))
        }
        myOrdersBtn.setOnClickListener { startActivity(Intent(this, OrderHistoryActivity::class.java)) }
        myStoriesBtn.setOnClickListener { startActivity(Intent(this, MyPublishedStoriesActivity::class.java)) }
        myFavoritesBtn.setOnClickListener { startActivity(Intent(this, FavoritesActivity::class.java)) }

        logoutBtn.setOnClickListener {
            auth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun fetchUserData() {
        val uid = auth.currentUser?.uid ?: return

        database.reference.child("Users").child(uid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val name = snapshot.child("name").getValue(String::class.java) ?: "User"
                        val email = snapshot.child("email").getValue(String::class.java) ?: "Email not set"
                        val phone = snapshot.child("phone").getValue(String::class.java) ?: "Phone not set"
                        val pPic = snapshot.child("profilePic").getValue(String::class.java)

                        profileName.text = name
                        profileEmail.text = email
                        profilePhone.text = "Phone: $phone"

                        if (!pPic.isNullOrEmpty()) {
                            Glide.with(this@ProfileActivity)
                                .load(pPic)
                                .circleCrop()
                                .placeholder(android.R.drawable.ic_menu_myplaces)
                                .into(profileImage)
                        } else {
                            profileImage.setImageResource(android.R.drawable.ic_menu_myplaces)
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {
                    Log.e(TAG, "Database error: ${error.message}")
                }
            })
    }

    private fun uploadImageToFirebase(uri: Uri) {
        val uid = auth.currentUser?.uid ?: return
        val fileRef = storage.reference.child("profile_pics/$uid.jpg")

        Toast.makeText(this, "Uploading photo...", Toast.LENGTH_SHORT).show()

        fileRef.putFile(uri)
            .addOnSuccessListener {
                fileRef.downloadUrl.addOnSuccessListener { downloadUrl ->
                    val url = downloadUrl.toString()
                    database.reference.child("Users").child(uid).child("profilePic")
                        .setValue(url)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Profile Photo Updated!", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Upload failed: ${e.message}")
                Toast.makeText(this, "Upload failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun showEditDialog() {
        val builder = AlertDialog.Builder(this)
        val inflater = layoutInflater
        val dialogView = inflater.inflate(R.layout.dialog_edit_profile, null)
        builder.setView(dialogView)

        val editName = dialogView.findViewById<EditText>(R.id.editName)
        val editPhone = dialogView.findViewById<EditText>(R.id.editPhone)
        val saveBtn = dialogView.findViewById<Button>(R.id.saveChangesBtn)

        editName.setText(profileName.text.toString())
        editPhone.setText(profilePhone.text.toString().replace("Phone: ", ""))

        val dialog = builder.create()
        dialog.show()

        saveBtn.setOnClickListener {
            val newName = editName.text.toString().trim()
            val newPhone = editPhone.text.toString().trim()

            if (newName.isNotEmpty() && newPhone.isNotEmpty()) {
                val uid = auth.currentUser?.uid ?: return@setOnClickListener
                val updates = HashMap<String, Any>()
                updates["name"] = newName
                updates["phone"] = newPhone

                database.reference.child("Users").child(uid).updateChildren(updates)
                    .addOnSuccessListener {
                        dialog.dismiss()
                    }
            } else {
                Toast.makeText(this, "Fields cannot be empty", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupBottomNav(nav: BottomNavigationView) {
        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                    true
                }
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
                R.id.nav_profile -> true
                else -> false
            }
        }
    }
}
