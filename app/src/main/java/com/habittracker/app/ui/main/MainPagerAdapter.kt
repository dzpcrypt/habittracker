package com.habittracker.app.ui.main

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.habittracker.app.ui.today.TodayFragment

class MainPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 5

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> TodayFragment()
            1 -> PlaceholderFragment.newInstance("Thói quen của tôi")
            2 -> PlaceholderFragment.newInstance("Thống kê")
            3 -> PlaceholderFragment.newInstance("Thử thách")
            else -> PlaceholderFragment.newInstance("Tôi")
        }
    }
}
