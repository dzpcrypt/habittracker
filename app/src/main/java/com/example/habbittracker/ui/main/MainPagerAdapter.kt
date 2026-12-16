package com.example.habbittracker.ui.main

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.habbittracker.ui.challenges.ChallengesFragment
import com.example.habbittracker.ui.today.TodayFragment

class MainPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 5

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> TodayFragment()
            1 -> PlaceholderFragment.newInstance("Thói quen của tôi")
            2 -> PlaceholderFragment.newInstance("Thống kê")
            3 -> ChallengesFragment()
            else -> PlaceholderFragment.newInstance("Tôi")
        }
    }
}