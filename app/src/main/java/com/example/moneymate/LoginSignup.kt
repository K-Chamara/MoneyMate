package com.example.moneymate

import android.os.Bundle
import android.view.animation.AnimationUtils
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.airbnb.lottie.LottieAnimationView
import com.example.moneymate.adapters.LoginSignUpPagerAdapter
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.example.moneymate.R

class LoginSignup : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login_signup)

        // Find the LottieAnimationView for the header
        val headerAnimationView = findViewById<LottieAnimationView>(R.id.header_image)
        val tabLayout = findViewById<TabLayout>(R.id.tab_layout)
        val viewPager = findViewById<ViewPager2>(R.id.view_pager)

        // Load and apply fade-in animation to the LottieAnimationView
        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        headerAnimationView.startAnimation(fadeIn)

        // Add error handling for Lottie animation loading
        headerAnimationView.addLottieOnCompositionLoadedListener { composition ->
            if (composition == null) {
                // Fallback to a static image if the Lottie animation fails to load
                headerAnimationView.setImageResource(R.drawable.login_image)
            }
        }

        // Set up ViewPager2 and TabLayout
        val adapter = LoginSignUpPagerAdapter(this)
        viewPager.adapter = adapter

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = if (position == 0) "Login" else "Sign Up"
        }.attach()
    }
}