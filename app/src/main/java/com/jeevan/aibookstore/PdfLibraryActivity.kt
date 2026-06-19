package com.jeevan.aibookstore

import android.content.ContentUris
import android.content.Intent
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfLibraryActivity : AppCompatActivity() {

    private val pdfList = mutableListOf<PdfModel>()
    private lateinit var adapter: PdfAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pdf_library)

        val backBtn = findViewById<CardView>(R.id.backBtn)
        backBtn.setOnClickListener {
            // Add a tiny scale animation for premium feel
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                finish() // Go back
                @Suppress("DEPRECATION")
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }.start()
        }

        val recyclerView = findViewById<RecyclerView>(R.id.pdfRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        
        adapter = PdfAdapter(pdfList, { pdf ->
            val intent = Intent(this, PdfViewerActivity::class.java)
            intent.putExtra("PDF_URI", pdf.uri.toString())
            intent.putExtra("PDF_NAME", pdf.name)
            startActivity(intent)
        }, { pdf ->
            showDeleteDialog(pdf)
        })
        recyclerView.adapter = adapter

        loadSavedPdfs()
    }

    private fun showDeleteDialog(pdf: PdfModel) {
        AlertDialog.Builder(this)
            .setTitle("Delete E-Book")
            .setMessage("Are you sure you want to delete '${pdf.name}'? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                deletePdf(pdf)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deletePdf(pdf: PdfModel) {
        try {
            val deletedRows = contentResolver.delete(pdf.uri, null, null)
            if (deletedRows > 0) {
                pdfList.remove(pdf)
                adapter.notifyDataSetChanged()
                Toast.makeText(this, "File deleted", Toast.LENGTH_SHORT).show()
                if (pdfList.isEmpty()) {
                    findViewById<LinearLayout>(R.id.emptyState).visibility = View.VISIBLE
                }
            } else {
                Toast.makeText(this, "Could not delete file", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadSavedPdfs() {
        pdfList.clear()
        val projection = arrayOf(
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.DATE_ADDED
        )

        // Only search for PDFs
        val selection = "${MediaStore.Files.FileColumns.MIME_TYPE} = ?"
        val selectionArgs = arrayOf("application/pdf")
        val collection = MediaStore.Files.getContentUri("external")

        contentResolver.query(collection, projection, selection, selectionArgs, "${MediaStore.Files.FileColumns.DATE_ADDED} DESC")?.use { cursor ->
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
            
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameCol)
                val id = cursor.getLong(idCol)
                val sizeInBytes = cursor.getLong(sizeCol)
                val dateAdded = cursor.getLong(dateCol)
                
                val uri = ContentUris.withAppendedId(collection, id)
                
                val sizeStr = formatFileSize(sizeInBytes)
                val dateStr = formatDate(dateAdded)
                
                pdfList.add(PdfModel(name, uri, sizeStr, dateStr))
            }
        }
        
        if (pdfList.isEmpty()) {
            findViewById<LinearLayout>(R.id.emptyState).visibility = View.VISIBLE
        } else {
            findViewById<LinearLayout>(R.id.emptyState).visibility = View.GONE
        }
        adapter.notifyDataSetChanged()
    }

    private fun formatFileSize(size: Long): String {
        if (size <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
        return DecimalFormat("#,##0.#").format(size / Math.pow(1024.0, digitGroups.toDouble())) + " " + units[digitGroups]
    }

    private fun formatDate(seconds: Long): String {
        val date = Date(seconds * 1000)
        return SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(date)
    }
}