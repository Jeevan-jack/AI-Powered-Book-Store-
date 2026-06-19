package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.lifecycle.lifecycleScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.BlockThreshold
import com.google.ai.client.generativeai.type.HarmCategory
import com.google.ai.client.generativeai.type.SafetySetting
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.launch

class AIStoryActivity : AppCompatActivity() {

    private val apiKeyGemini = "AIzaSyCOkpnhGU2T9dd7ihulZnbTXQHQEde6SY8"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_aistory)

        val promptInput = findViewById<EditText>(R.id.promptInput)
        val generateBtn = findViewById<AppCompatButton>(R.id.generateBtn)
        val storyOutput = findViewById<TextView>(R.id.storyOutput)
        val buyBtn = findViewById<AppCompatButton>(R.id.buyBtn)
        val backBtn = findViewById<View>(R.id.backBtn)

        backBtn.setOnClickListener { finish() }

        val config = generationConfig {
            temperature = 1.0f
            topK = 40
            topP = 0.95f
            maxOutputTokens = 8192
        }

        val safetySettings = listOf(
            SafetySetting(HarmCategory.HARASSMENT, BlockThreshold.ONLY_HIGH),
            SafetySetting(HarmCategory.HATE_SPEECH, BlockThreshold.ONLY_HIGH),
            SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, BlockThreshold.ONLY_HIGH),
            SafetySetting(HarmCategory.DANGEROUS_CONTENT, BlockThreshold.ONLY_HIGH)
        )

        val generativeModel = GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = apiKeyGemini,
            generationConfig = config,
            safetySettings = safetySettings
        )

        generateBtn.setOnClickListener {
            val userPrompt = promptInput.text.toString().trim()

            if (userPrompt.isEmpty()) {
                Toast.makeText(this, "Please enter a story topic!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            storyOutput.text = "✨ Weaving your story... please wait."
            generateBtn.isEnabled = false
            generateBtn.text = "Generating..."

            lifecycleScope.launch {
                try {
                    val finalPrompt = """
                        Write a very simple and easy-to-read short story about '$userPrompt'. 
                        Rules for the story:
                        1. Use simple, everyday English words.
                        2. Keep sentences short and clear.
                        3. Focus on action and feelings.
                        4. Format with short, clear paragraphs.
                    """.trimIndent()
                    val response = generativeModel.generateContent(finalPrompt)

                    if (response.text != null) {
                        storyOutput.text = response.text
                    } else {
                        storyOutput.text = "The AI was unable to generate text. Please try a different topic."
                    }
                } catch (e: Exception) {
                    storyOutput.text = "Error: ${e.message}"
                } finally {
                    generateBtn.isEnabled = true
                    generateBtn.text = "✨ Generate Magic"
                }
            }
        }

        buyBtn.setOnClickListener {
            val storyContent = storyOutput.text.toString()
            if (storyContent.isEmpty() || storyContent.contains("Your generated story will appear here")) {
                Toast.makeText(this, "Please generate a story first!", Toast.LENGTH_SHORT).show()
            } else {
                val intent = Intent(this, HardCopyActivity::class.java)
                intent.putExtra("STORY_TITLE", promptInput.text.toString().ifEmpty { "My AI Story" })
                startActivity(intent)
            }
        }
    }
}