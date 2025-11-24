package com.example.moneymate.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.airbnb.lottie.LottieAnimationView
import com.example.moneymate.R

class LandingPage2 : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.activity_landing_page2, container, false)

        // Find views
        val lottieAnimationView = view.findViewById<LottieAnimationView>(R.id.landing_image)
        val title = view.findViewById<TextView>(R.id.landing_title)
        val description = view.findViewById<TextView>(R.id.landing_description)

        // Load animations
        val fadeIn = AnimationUtils.loadAnimation(requireContext(), R.anim.fade_in)
        val slideUp = AnimationUtils.loadAnimation(requireContext(), R.anim.slide_up)

        // Apply animations
        lottieAnimationView.startAnimation(fadeIn)
        title.startAnimation(slideUp)
        description.startAnimation(slideUp)

        return view
    }
}