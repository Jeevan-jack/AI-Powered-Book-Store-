package com.jeevan.aibookstore

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logoCard = findViewById<CardView>(R.id.logoCard)
        val title = findViewById<TextView>(R.id.splashTitle)
        val subtitle = findViewById<TextView>(R.id.splashSubtitle)

        // Reset states for animation
        logoCard.alpha = 0f
        logoCard.scaleX = 0.5f
        logoCard.scaleY = 0.5f

        // 1. Animate Logo Card (Curved Edges) - Smooth entrance without background effects
        logoCard.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(1500)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        // 2. Text Animations
        title.animate()
            .alpha(1f)
            .translationY(-15f)
            .setDuration(1200)
            .setStartDelay(1000)
            .start()

        subtitle.animate()
            .alpha(1f)
            .setDuration(1200)
            .setStartDelay(1400)
            .start()

        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }, 4000)
    }
}

