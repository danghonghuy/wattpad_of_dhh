package com.example.tinhhi.adapters

import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.tinhhi.fragments.AdminCollectionsFragment
import com.example.tinhhi.fragments.AdminStoriesFragment

class AdminPagerAdapter(activity: AppCompatActivity) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> AdminStoriesFragment()
            1 -> AdminCollectionsFragment()
            else -> throw IllegalStateException("Invalid position $position")
        }
    }
}