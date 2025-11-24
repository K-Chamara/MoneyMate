package com.example.moneymate

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.example.moneymate.adapters.LandingPagerAdapter
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class Landing : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs: SharedPreferences = getSharedPreferences("MoneyMatePrefs", MODE_PRIVATE)
        val isFirstLaunch = prefs.getBoolean("first_launch", true)

        if (!isFirstLaunch) {
            startActivity(Intent(this, Welcome::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_landing)

        val viewPager = findViewById<ViewPager2>(R.id.view_pager)
        val adapter = LandingPagerAdapter(this)
        viewPager.adapter = adapter

        val dotsIndicator = findViewById<TabLayout>(R.id.dots_indicator)
        TabLayoutMediator(dotsIndicator, viewPager) { _, _ -> }.attach()

        val nextButton = findViewById<Button>(R.id.next_button)
        val skipButton = findViewById<TextView>(R.id.skip_button)

        // Load scale animation
        val scaleAnimation = AnimationUtils.loadAnimation(this, R.anim.scale_button)

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                if (position == adapter.itemCount - 1) {
                    nextButton.text = "Get Started"
                } else {
                    nextButton.text = "Next"
                }
            }
        })

        nextButton.setOnClickListener {
            nextButton.startAnimation(scaleAnimation)
            if (viewPager.currentItem < adapter.itemCount - 1) {
                viewPager.currentItem += 1
            } else {
                prefs.edit().putBoolean("first_launch", false).apply()
                startActivity(Intent(this, Welcome::class.java))
                finish()
            }
        }

        skipButton.setOnClickListener {
            skipButton.startAnimation(scaleAnimation)
            prefs.edit().putBoolean("first_launch", false).apply()
            startActivity(Intent(this, Welcome::class.java))
            finish()
        }
    }
}