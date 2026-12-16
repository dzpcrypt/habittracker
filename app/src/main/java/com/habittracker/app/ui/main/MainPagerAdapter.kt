package com.habittracker.app.ui.main

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.habittracker.app.ui.StatsFragment
import com.habittracker.app.ui.challenges.ChallengesFragment
import com.habittracker.app.ui.habit.HabitListFragment
<<<<<<< HEAD
=======
import com.habittracker.app.ui.profile.ProfileFragment
>>>>>>> origin/dev
import com.habittracker.app.ui.today.TodayFragment

class MainPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 5

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> TodayFragment()
            1 -> HabitListFragment()
            2 -> StatsFragment()
<<<<<<< HEAD
            3 -> ChallengesFragment()
            else -> PlaceholderFragment.newInstance("Tôi")
=======
            3 -> PlaceholderFragment.newInstance("Thử thách")
            else -> ProfileFragment()
>>>>>>> origin/dev
        }
    }
}
