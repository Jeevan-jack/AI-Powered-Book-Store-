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
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.firebase.database.*

class ManageInventoryActivity : AppCompatActivity() {

    private lateinit var database: FirebaseDatabase
    private lateinit var recyclerView: RecyclerView
    private lateinit var adminAdapter: InventoryAdminAdapter
    private val storyList = mutableListOf<Story>()
    private val filteredList = mutableListOf<Story>()

    private lateinit var progressBar: ProgressBar
    private lateinit var emptyState: LinearLayout
    private lateinit var totalCountText: TextView
    private lateinit var searchInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_manage_inventory)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            insets
        }

        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        recyclerView = findViewById(R.id.inventoryRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyState = findViewById(R.id.emptyState)
        totalCountText = findViewById(R.id.totalCountText)
        searchInput = findViewById(R.id.searchInput)
        val backBtn = findViewById<View>(R.id.backBtn)
        val addFab = findViewById<ExtendedFloatingActionButton>(R.id.addBookFab)

        // Setup Admin Adapter with Edit/Delete listeners
        adminAdapter = InventoryAdminAdapter(filteredList,
            onEditClick = { story -> showEditDialog(story) },
            onDeleteClick = { story -> confirmDelete(story) }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adminAdapter

        backBtn.setOnClickListener {
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                finish()
            }.start()
        }
        addFab.setOnClickListener { startActivity(Intent(this, AddBookActivity::class.java)) }

        setupSearch()
        fetchAllBooks()
    }

    private fun fetchAllBooks() {
        progressBar.visibility = View.VISIBLE
        database.reference.child("Books").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                storyList.clear()
                for (data in snapshot.children) {
                    data.getValue(Story::class.java)?.let { storyList.add(it) }
                }
                totalCountText.text = getString(R.string.books_count_format, storyList.size)
                filterBooks(searchInput.text.toString())
                progressBar.visibility = View.GONE
            }
            override fun onCancelled(error: DatabaseError) { progressBar.visibility = View.GONE }
        })
    }

    private fun confirmDelete(story: Story) {
        AlertDialog.Builder(this, R.style.CustomAlertDialog)
            .setTitle(getString(R.string.delete_story_title))
            .setMessage(getString(R.string.delete_story_message, story.title))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                database.reference.child("Books").child(story.id).removeValue()
                    .addOnSuccessListener { Toast.makeText(this, getString(R.string.deleted_successfully), Toast.LENGTH_SHORT).show() }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun showEditDialog(story: Story) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_book, null)
        val dialog = AlertDialog.Builder(this, R.style.CustomAlertDialog).setView(dialogView).create()

        // Bind Dialog Views
        val etTitle = dialogView.findViewById<EditText>(R.id.editTitle)
        val etPrice = dialogView.findViewById<EditText>(R.id.editPrice)
        val etGenre = dialogView.findViewById<EditText>(R.id.editGenre)
        val etAuthor = dialogView.findViewById<EditText>(R.id.editAuthor)
        val btnSave = dialogView.findViewById<Button>(R.id.btnSaveUpdate)

        // Pre-fill current data
        etTitle.setText(story.title)
        etPrice.setText(story.price.toString())
        etGenre.setText(story.genre)
        etAuthor.setText(story.author)

        btnSave.setOnClickListener {
            val updatedMap = mapOf(
                "title" to etTitle.text.toString(),
                "price" to (etPrice.text.toString().toDoubleOrNull() ?: 0.0),
                "genre" to etGenre.text.toString(),
                "author" to etAuthor.text.toString()
            )

            database.reference.child("Books").child(story.id).updateChildren(updatedMap)
                .addOnSuccessListener {
                    Toast.makeText(this, getString(R.string.updated_successfully), Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
        }
        dialog.show()
    }

    private fun setupSearch() {
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filterBooks(s.toString()) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun filterBooks(query: String) {
        filteredList.clear()
        if (query.isEmpty()) filteredList.addAll(storyList)
        else {
            val q = query.lowercase()
            storyList.forEach { if (it.title.lowercase().contains(q) || it.author.lowercase().contains(q)) filteredList.add(it) }
        }
        adminAdapter.notifyDataSetChanged()
        emptyState.visibility = if (filteredList.isEmpty()) View.VISIBLE else View.GONE
        recyclerView.visibility = if (filteredList.isEmpty()) View.GONE else View.VISIBLE
    }
}