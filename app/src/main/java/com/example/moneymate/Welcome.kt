package com.example.moneymate

import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class Welcome : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_welcome)

        // Find views
        val image = findViewById<ImageView>(R.id.welcome_image)
        val title = findViewById<TextView>(R.id.welcome_title)
        val description = findViewById<TextView>(R.id.welcome_description)
        val getStartedButton = findViewById<Button>(R.id.get_started_button)

        // Load animations
        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        val slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up)

        // Apply animations
        image.startAnimation(fadeIn)
        title.startAnimation(slideUp)
        description.startAnimation(slideUp)
        getStartedButton.startAnimation(slideUp)

        // Get Started button click
        getStartedButton.setOnClickListener {
            startActivity(Intent(this, LoginSignup::class.java))
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }
}