package com.habittracker.app.ui.onboarding

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.habittracker.app.R

// icon: drawable; tint: màu vòng tròn; ink: màu icon
data class OnboardingPage(val icon: Int, val tint: Int, val ink: Int, val title: String, val desc: String)

// ViewPager2 dùng Adapter giống RecyclerView (A10)
class OnboardingAdapter(private val pages: List<OnboardingPage>) :
    RecyclerView.Adapter<OnboardingAdapter.PageViewHolder>() {

    class PageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val circle: View = view.findViewById(R.id.circle)
        val ivIcon: ImageView = view.findViewById(R.id.ivIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvTitle)
        val tvDesc: TextView = view.findViewById(R.id.tvDesc)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_onboarding_page, parent, false)
        return PageViewHolder(view)
    }

    override fun getItemCount(): Int = pages.size

    override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
        val page = pages[position]
        val context = holder.itemView.context
        holder.circle.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, page.tint))
        holder.ivIcon.setImageResource(page.icon)
        holder.ivIcon.setColorFilter(ContextCompat.getColor(context, page.ink))
        holder.tvTitle.text = page.title
        holder.tvDesc.text = page.desc
    }
}
