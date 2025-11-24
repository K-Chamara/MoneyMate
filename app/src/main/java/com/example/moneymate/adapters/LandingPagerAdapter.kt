package com.example.moneymate.adapters

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.moneymate.fragments.LandingPage1
import com.example.moneymate.fragments.LandingPage2
import com.example.moneymate.fragments.LandingPage3

class LandingPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> LandingPage1()
            1 -> LandingPage2()
            2 -> LandingPage3()
            else -> LandingPage1()
        }
    }
}