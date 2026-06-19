package com.jeevan.aibookstore

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class PdfViewerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pdf_viewer)

        val uriString = intent.getStringExtra("PDF_URI") ?: return
        val name = intent.getStringExtra("PDF_NAME") ?: "Reading"
        
        findViewById<TextView>(R.id.pdfTitle).text = name
        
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

        val container = findViewById<LinearLayout>(R.id.pdfPagesContainer)
        renderPdf(Uri.parse(uriString), container)
    }

    private fun renderPdf(uri: Uri, container: LinearLayout) {
        try {
            val fileDescriptor = contentResolver.openFileDescriptor(uri, "r") ?: return
            val renderer = PdfRenderer(fileDescriptor)

            for (i in 0 until renderer.pageCount) {
                val page = renderer.openPage(i)
                
                // Using 2x scale for better clarity on high-res screens
                val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                
                val imageView = ImageView(this)
                imageView.setImageBitmap(bitmap)
                imageView.adjustViewBounds = true
                
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 0, 0, 24) // Spacing between pages
                imageView.layoutParams = params
                
                // Add a slight elevation or background for "paper" look
                imageView.setBackgroundColor(android.graphics.Color.WHITE)
                imageView.elevation = 4f
                
                container.addView(imageView)
                page.close()
            }
            renderer.close()
            fileDescriptor.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}