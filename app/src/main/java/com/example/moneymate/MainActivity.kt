package com.example.moneymate

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import android.net.Uri
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var dataManager: DataManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dataManager = DataManager(this)

        val splashLogo = findViewById<ImageView>(R.id.splash_logo)
        val splashName = findViewById<ImageView>(R.id.splash_name)

        // Load animations
        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        val scaleUpWithBounce = AnimationUtils.loadAnimation(this, R.anim.scale_up_with_bounce)
        val slideUpWithFade = AnimationUtils.loadAnimation(this, R.anim.slide_up_with_fade)

        // Apply animations to splash_logo
        splashLogo.startAnimation(scaleUpWithBounce)
        splashLogo.startAnimation(fadeIn)

        // Apply animations to splash_name
        splashName.startAnimation(slideUpWithFade)

        // ✅ Permissions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            !Environment.isExternalStorageManager()) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:$packageName")
                startActivity(intent)
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        }

        // ⏳ Wait 2.5 seconds → then route based on preferences
        Handler(Looper.getMainLooper()).postDelayed({
            val sharedPref = getSharedPreferences("MoneyMatePrefs", MODE_PRIVATE)
            val isFirstLaunch = sharedPref.getBoolean("isFirstLaunch", true)

            if (isFirstLaunch) {
                // Show landing only once (until app is cleared)
                sharedPref.edit().putBoolean("isFirstLaunch", false).apply()
                startActivity(Intent(this, Landing::class.java))
            } else {
                val loggedInEmail = dataManager.getActiveUser()
                if (loggedInEmail.isNullOrEmpty()) {
                    startActivity(Intent(this, LoginSignup::class.java))
                } else {
                    val intent = Intent(this, Home::class.java)
                    intent.putExtra("user_email", loggedInEmail)
                    startActivity(intent)
                }
            }

            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }, 2500)
    }
}