package com.jeevan.aibookstore

import android.content.ContentValues
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.BlockThreshold
import com.google.ai.client.generativeai.type.HarmCategory
import com.google.ai.client.generativeai.type.SafetySetting
import com.google.ai.client.generativeai.type.generationConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.util.*

class ReadStoryActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var isBookmarked = false
    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private var storyId: String = ""
    private var storyTitle: String = ""
    private var storyAuthor: String = ""
    private var storyContent: String = ""
    private var storyPrice: Double = 0.0
    private var storyImage: String = ""

    // AI Audiobook properties
    private lateinit var tts: TextToSpeech
    private var isPlaying = false
    private lateinit var audioBtn: CardView
    private lateinit var audioIcon: ImageView
    private lateinit var contentTextView: TextView

    // AI Translation properties
    private lateinit var originalContent: String
    private var currentContent: String = ""
    private val apiKeyGemini = "AIzaSyCOkpnhGU2T9dd7ihulZnbTXQHQEde6SY8"

    private val config = generationConfig {
        temperature = 0.1f 
        topK = 32
        topP = 1f
    }

    // Safety settings set to NONE to prevent translation blocks for fictional content
    private val generativeModel by lazy {
        GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = apiKeyGemini,
            generationConfig = config,
            safetySettings = listOf(
                SafetySetting(HarmCategory.HARASSMENT, BlockThreshold.NONE),
                SafetySetting(HarmCategory.HATE_SPEECH, BlockThreshold.NONE),
                SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, BlockThreshold.NONE),
                SafetySetting(HarmCategory.DANGEROUS_CONTENT, BlockThreshold.NONE)
            )
        )
    }

    // Reviews properties
    private lateinit var reviewAdapter: ReviewAdapter
    private val reviewList = mutableListOf<ReviewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeHelper.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_read_story)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance("https://ai-book-store-22e55-default-rtdb.firebaseio.com/")

        val titleTextView = findViewById<TextView>(R.id.storyTitle)
        val authorTextView = findViewById<TextView>(R.id.storyAuthor)
        contentTextView = findViewById(R.id.storyContent)
        val storyImageView = findViewById<ImageView>(R.id.storyImage)
        val addCartBtn = findViewById<Button>(R.id.addCartBtn)
        val buyBtn = findViewById<Button>(R.id.buyBtn)
        val backBtn = findViewById<CardView>(R.id.backBtn)
        val bookmarkBtn = findViewById<CardView>(R.id.bookmarkBtn)
        val bookmarkIcon = findViewById<ImageView>(R.id.bookmarkIcon)
        val translateBtn = findViewById<CardView>(R.id.translateBtn)
        val pdfBtn = findViewById<CardView>(R.id.pdfBtn)

        audioBtn = findViewById(R.id.audioBtn)
        audioIcon = findViewById(R.id.audioIcon)

        storyId = intent.getStringExtra("STORY_ID") ?: ""
        storyTitle = intent.getStringExtra("STORY_TITLE") ?: "Unknown Title"
        storyContent = intent.getStringExtra("STORY_CONTENT") ?: ""
        storyAuthor = intent.getStringExtra("STORY_AUTHOR") ?: "Unknown Author"
        storyImage = intent.getStringExtra("STORY_IMAGE") ?: ""

        storyPrice = intent.getDoubleExtra("STORY_PRICE", 0.0)

        // Fallback logic if data is missing from Intent
        if (storyPrice <= 0.0 || storyContent.isEmpty()) {
            val fallback = StoryData.getStories().find { it.title.equals(storyTitle, ignoreCase = true) }
            if (fallback != null) {
                if (storyPrice <= 0.0) storyPrice = fallback.price
                if (storyImage.isEmpty()) storyImage = fallback.imageUrl
                if (storyId.isEmpty()) storyId = storyTitle.replace(Regex("[.#$\\[\\]]"), "_")
                if (storyContent.isEmpty()) storyContent = fallback.content
            }
        }

        originalContent = storyContent
        currentContent = storyContent

        titleTextView.text = storyTitle
        authorTextView?.text = "by $storyAuthor"
        contentTextView.text = currentContent

        // Improved Glide loading with fallback for Read Story
        val requestOptions = RequestOptions()
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(R.drawable.animated_gradient)
            .error(R.drawable.book_card)

        val imageUrl = if (storyImage.isNullOrEmpty()) {
            "https://images.unsplash.com/photo-1543005157-865a503a97e7"
        } else {
            storyImage
        }

        Glide.with(this)
            .load(imageUrl)
            .apply(requestOptions)
            .centerCrop()
            .into(storyImageView)

        tts = TextToSpeech(this, this)

        audioBtn.setOnClickListener {
            if (!isPlaying) startSpeaking() else stopSpeaking()
        }

        translateBtn.setOnClickListener { showLanguageDialog() }
        pdfBtn.setOnClickListener { exportStoryToPDF() }

        if (storyId.isEmpty()) storyId = storyTitle.replace(Regex("[.#$\\[\\]]"), "_")
        checkBookmarkStatus(bookmarkIcon)

        backBtn.setOnClickListener {
            it.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                finish()
                @Suppress("DEPRECATION")
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }.start()
        }
        
        bookmarkBtn.setOnClickListener { toggleBookmark(bookmarkIcon) }

        addCartBtn.setOnClickListener {
            addToCart(storyTitle, storyAuthor, storyPrice, storyImage, originalContent)
        }

        buyBtn.setOnClickListener {
            val intent = Intent(this, HardCopyActivity::class.java)
            intent.putExtra("STORY_ID", storyId)
            intent.putExtra("STORY_TITLE", storyTitle)
            intent.putExtra("STORY_PRICE", storyPrice)
            intent.putExtra("STORY_IMAGE", storyImage)
            startActivity(intent)
        }

        val inputRating = findViewById<RatingBar>(R.id.inputRating)
        val inputReview = findViewById<EditText>(R.id.inputReview)
        val submitBtn = findViewById<Button>(R.id.submitReviewBtn)
        val reviewsRecyclerView = findViewById<RecyclerView>(R.id.reviewsRecyclerView)

        reviewAdapter = ReviewAdapter(reviewList)
        reviewsRecyclerView.layoutManager = LinearLayoutManager(this)
        reviewsRecyclerView.adapter = reviewAdapter

        loadReviews()

        submitBtn.setOnClickListener {
            val rating = inputRating.rating
            val comment = inputReview.text.toString().trim()

            if (rating == 0f) {
                Toast.makeText(this, "Please select stars", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            submitUserReview(rating, comment)
        }
    }

    private fun loadReviews() {
        if (storyId.isEmpty()) return
        database.reference.child("Reviews").child(storyId)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    reviewList.clear()
                    for (child in snapshot.children) {
                        val review = child.getValue(ReviewModel::class.java)
                        if (review != null) reviewList.add(review)
                    }
                    reviewList.reverse()
                    reviewAdapter.notifyDataSetChanged()
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun submitUserReview(rating: Float, comment: String) {
        val uid = auth.currentUser?.uid ?: return

        database.reference.child("Users").child(uid).child("name").get().addOnSuccessListener { snapshot ->
            val userName = snapshot.value?.toString() ?: "Reader"
            val reviewId = database.reference.child("Reviews").child(storyId).push().key ?: return@addOnSuccessListener
            val review = ReviewModel(reviewId, uid, userName, rating, comment, System.currentTimeMillis())

            database.reference.child("Reviews").child(storyId).child(reviewId).setValue(review)
                .addOnSuccessListener {
                    Toast.makeText(this, "Review posted successfully!", Toast.LENGTH_SHORT).show()
                    findViewById<EditText>(R.id.inputReview).text.clear()
                    findViewById<RatingBar>(R.id.inputRating).rating = 0f
                    updateBookAverageRating()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failed: Check Database Rules", Toast.LENGTH_LONG).show()
                }
        }
    }

    private fun updateBookAverageRating() {
        database.reference.child("Reviews").child(storyId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    var totalRating = 0f
                    val count = snapshot.childrenCount
                    for (child in snapshot.children) {
                        val r = child.child("rating").getValue(Float::class.java) ?: 0f
                        totalRating += r
                    }
                    val average = totalRating / count
                    database.reference.child("Books").child(storyId).child("avgRating").setValue(average)
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun exportStoryToPDF() {
        val pdfDocument = PdfDocument()
        val paint = Paint()
        val textPaint = TextPaint()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        paint.textSize = 24f
        paint.isFakeBoldText = true
        canvas.drawText(storyTitle, 50f, 50f, paint)

        textPaint.textSize = 14f
        val staticLayout = StaticLayout.Builder.obtain(currentContent, 0, currentContent.length, textPaint, 500).build()
        canvas.save()
        canvas.translate(50f, 80f)
        staticLayout.draw(canvas)
        canvas.restore()

        pdfDocument.finishPage(page)
        val fileName = "${storyTitle.replace(" ", "_")}_${System.currentTimeMillis()}.pdf"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }

        val uri = contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
        try {
            uri?.let {
                val outputStream: OutputStream? = contentResolver.openOutputStream(it)
                pdfDocument.writeTo(outputStream)
                outputStream?.close()
                Toast.makeText(this, "Saved to Downloads", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "PDF Error: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            pdfDocument.close()
        }
    }

    private fun showLanguageDialog() {
        val languages = arrayOf("Hindi", "Kannada", "Telugu", "Tamil", "Spanish", "French", "English (Original)")
        val builder = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
        builder.setTitle("Select Language")
        builder.setItems(languages) { _, which ->
            val selectedLang = languages[which]
            if (selectedLang == "English (Original)") {
                currentContent = originalContent
                contentTextView.text = currentContent
                Toast.makeText(this, "Switched to Original", Toast.LENGTH_SHORT).show()
            } else {
                translateStory(selectedLang)
            }
        }
        builder.show()
    }

    private fun translateStory(language: String) {
        if (originalContent.isNullOrBlank()) {
            Toast.makeText(this, "Story content is empty!", Toast.LENGTH_SHORT).show()
            return
        }

        val progressDialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setMessage("AI is translating to $language...")
            .setCancelable(false)
            .show()

        lifecycleScope.launch {
            try {
                // Improved prompt to ensure AI only outputs the translation
                val prompt = "Translate the following text to $language. Provide only the translated text, no other commentary, greetings or quotes: $originalContent"
                val response = generativeModel.generateContent(prompt)
                
                val result = response.text
                if (!result.isNullOrBlank()) {
                    currentContent = result
                    contentTextView.text = currentContent
                    Toast.makeText(this@ReadStoryActivity, "Translated to $language", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@ReadStoryActivity, "AI returned an empty response. Try again.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ReadStoryActivity, "Translation Error: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                progressDialog.dismiss()
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
            tts.setPitch(1.0f)
            tts.setSpeechRate(0.9f)
        }
    }

    private fun startSpeaking() {
        if (currentContent.isNotEmpty()) {
            val params = Bundle()
            tts.speak(currentContent, TextToSpeech.QUEUE_FLUSH, params, "ID")
            audioIcon.setImageResource(android.R.drawable.ic_media_pause)
            isPlaying = true
        }
    }

    private fun stopSpeaking() {
        tts.stop()
        audioIcon.setImageResource(android.R.drawable.ic_media_play)
        isPlaying = false
    }

    private fun addToCart(title: String, author: String, price: Double, imageUrl: String, content: String) {
        val uid = auth.currentUser?.uid ?: return
        val cartItem = Story(id = storyId, title = title, author = author, price = price, imageUrl = imageUrl, content = content)
        database.reference.child("Users").child(uid).child("Cart").child(storyId).setValue(cartItem)
            .addOnSuccessListener {
                Toast.makeText(this, "Added to Cart!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, CartActivity::class.java))
            }
    }

    private fun checkBookmarkStatus(icon: ImageView) {
        val uid = auth.currentUser?.uid ?: return
        if (storyId.isEmpty()) return

        database.reference.child("Users").child(uid).child("Favorites").child(storyId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        isBookmarked = true
                        icon.setImageResource(R.drawable.ic_star_filled)
                    } else {
                        isBookmarked = false
                        icon.setImageResource(R.drawable.ic_star_outline)
                    }
                } override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun toggleBookmark(icon: ImageView) {
        val uid = auth.currentUser?.uid ?: return
        if (storyId.isEmpty()) {
            Toast.makeText(this, "Cannot bookmark: Missing ID", Toast.LENGTH_SHORT).show()
            return
        }

        val favRef = database.reference.child("Users").child(uid).child("Favorites").child(storyId)

        if (isBookmarked) {
            favRef.removeValue().addOnSuccessListener {
                isBookmarked = false
                icon.setImageResource(R.drawable.ic_star_outline)
                Toast.makeText(this, "Removed from Favorites", Toast.LENGTH_SHORT).show()
            }
        } else {
            val favoriteStory = Story(
                id = storyId,
                title = storyTitle,
                author = storyAuthor,
                content = originalContent,
                price = storyPrice,
                imageUrl = storyImage
            )
            favRef.setValue(favoriteStory).addOnSuccessListener {
                isBookmarked = true
                icon.setImageResource(R.drawable.ic_star_filled)
                Toast.makeText(this, "Added to Favorites", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }
}