package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.*

class UserManagementActivity : AppCompatActivity() {

    private lateinit var database: FirebaseDatabase
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: UserManagementAdapter
    private val userList = mutableListOf<Map<String, Any>>()
    private val filteredList = mutableListOf<Map<String, Any>>()

    private lateinit var progressBar: ProgressBar
    private lateinit var emptyState: LinearLayout
    private lateinit var totalUsersText: TextView
    private lateinit var searchInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_user_management)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            insets
        }

        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        initViews()
        setupSearch()
        fetchAllUsers()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.usersRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyState = findViewById(R.id.emptyState)
        totalUsersText = findViewById(R.id.totalUsersText)
        searchInput = findViewById(R.id.searchInput)
        val backBtn = findViewById<CardView>(R.id.backBtn)

        recyclerView.layoutManager = LinearLayoutManager(this)

        // Initialize Adapter with Click Listener for Management
        adapter = UserManagementAdapter(filteredList) { userMap ->
            showUserManagementDialog(userMap)
        }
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
    }

    private fun fetchAllUsers() {
        progressBar.visibility = View.VISIBLE
        database.reference.child("Users").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                userList.clear()
                for (data in snapshot.children) {
                    val user = data.value as? Map<String, Any>
                    if (user != null && user["email"] != "admin@gmail.com") {
                        userList.add(user)
                    }
                }
                totalUsersText.text = "${userList.size} Users"
                filterUsers(searchInput.text.toString())
                progressBar.visibility = View.GONE
            }
            override fun onCancelled(error: DatabaseError) { progressBar.visibility = View.GONE }
        })
    }

    private fun showUserManagementDialog(user: Map<String, Any>) {
        val uid = user["uid"].toString()
        val name = user["name"].toString()

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_manage_user, null)
        val dialog = AlertDialog.Builder(this, R.style.CustomAlertDialog).setView(dialogView).create()

        val tvName = dialogView.findViewById<TextView>(R.id.manageUserName)
        val tvStats = dialogView.findViewById<TextView>(R.id.manageUserStats)
        val roleSpinner = dialogView.findViewById<Spinner>(R.id.roleSpinner)
        val btnSave = dialogView.findViewById<Button>(R.id.btnUpdateUser)
        val btnDelete = dialogView.findViewById<View>(R.id.btnDeleteUserRecord)

        tvName.text = name

        // Fetch User Stats (How many books they published)
        database.reference.child("Books").orderByChild("userId").equalTo(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(s: DataSnapshot) {
                    tvStats.text = "Published Stories: ${s.childrenCount}"
                }
                override fun onCancelled(p0: DatabaseError) {}
            })

        // Setup Role Spinner
        val roles = arrayOf("Reader", "Author", "Moderator")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, roles)
        roleSpinner.adapter = adapter
        roleSpinner.setSelection(roles.indexOf(user["role"]?.toString() ?: "Reader"))

        btnSave.setOnClickListener {
            val newRole = roleSpinner.selectedItem.toString()
            database.reference.child("Users").child(uid).child("role").setValue(newRole)
                .addOnSuccessListener {
                    Toast.makeText(this, "User role updated to $newRole", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
        }

        btnDelete.setOnClickListener {
            it.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                it.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                
                AlertDialog.Builder(this)
                    .setTitle("Delete User Data?")
                    .setMessage("This will remove their profile and data from the store. Continue?")
                    .setPositiveButton("Delete") { _, _ ->
                        database.reference.child("Users").child(uid).removeValue()
                        dialog.dismiss()
                    }.setNegativeButton("Cancel", null).show()
            }.start()
        }

        dialog.show()
    }

    private fun setupSearch() {
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filterUsers(s.toString()) }
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}
        })
    }

    private fun filterUsers(query: String) {
        filteredList.clear()
        val q = query.lowercase()
        if (q.isEmpty()) filteredList.addAll(userList)
        else {
            userList.forEach {
                if (it["name"].toString().lowercase().contains(q) || it["email"].toString().lowercase().contains(q))
                    filteredList.add(it)
            }
        }
        adapter.notifyDataSetChanged()
        emptyState.visibility = if (filteredList.isEmpty()) View.VISIBLE else View.GONE
        recyclerView.visibility = if (filteredList.isEmpty()) View.GONE else View.VISIBLE
    }
}