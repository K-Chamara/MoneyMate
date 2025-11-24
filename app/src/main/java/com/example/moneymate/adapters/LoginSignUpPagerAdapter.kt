package com.example.moneymate.adapters

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.moneymate.fragments.FragmentLogin
import com.example.moneymate.fragments.FragmentSignup

class LoginSignUpPagerAdapter (activity: FragmentActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 2 // Login and Sign Up

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> FragmentLogin()
            1 -> FragmentSignup()
            else -> FragmentLogin()
        }
    }
}