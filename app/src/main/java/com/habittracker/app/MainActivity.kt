package com.habittracker.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import com.habittracker.app.ui.auth.LoginActivity
import com.habittracker.app.ui.main.MainPagerAdapter
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var pager: ViewPager2
    private val fontSelected by lazy { ResourcesCompat.getFont(this, R.font.lexend_semibold) }
    private val fontNormal by lazy { ResourcesCompat.getFont(this, R.font.lexend_medium) }

    private val titles = listOf("Hôm nay", "Thói quen", "Thống kê", "Thử thách", "Tôi")
    private val icons = listOf(
        R.drawable.ic_home, R.drawable.ic_list, R.drawable.ic_chart, R.drawable.ic_group, R.drawable.ic_person
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val bottomBar = findViewById<View>(R.id.bottomBar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, 0)
            // Đẩy thanh tab lên trên thanh điều hướng của hệ thống
            bottomBar.setPadding(0, 0, 0, bars.bottom)
            insets
        }

        // Chưa đăng nhập thì chuyển sang màn Đăng nhập
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        setupTabs()
    }

    // Phải đăng nhập xong mới tạo tab, vì màn Hôm nay cần uid để đọc Firebase
    private fun setupTabs() {
        pager = findViewById(R.id.pager)
        val tabs = findViewById<TabLayout>(R.id.tabs)
        pager.adapter = MainPagerAdapter(this)
        pager.isUserInputEnabled = false

        TabLayoutMediator(tabs, pager) { tab, position ->
            val tabView = layoutInflater.inflate(R.layout.item_tab, tabs, false)
            tabView.findViewById<ImageView>(R.id.tabIcon).setImageResource(icons[position])
            tabView.findViewById<TextView>(R.id.tabText).text = titles[position]
            tab.customView = tabView
        }.attach()

        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                setTabStyle(tab, true)
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {
                setTabStyle(tab, false)
            }

            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
        for (i in 0 until tabs.tabCount) {
            setTabStyle(tabs.getTabAt(i)!!, i == 0)
        }
    }

    // Tab đang chọn: nền xanh nhạt sau icon, chữ xanh đậm
    private fun setTabStyle(tab: TabLayout.Tab, selected: Boolean) {
        val tabView = tab.customView!!
        val pill = tabView.findViewById<View>(R.id.tabPill)
        val icon = tabView.findViewById<ImageView>(R.id.tabIcon)
        val text = tabView.findViewById<TextView>(R.id.tabText)

        if (selected) {
            val color = ContextCompat.getColor(this, R.color.primary)
            pill.setBackgroundResource(R.drawable.bg_tab_indicator)
            icon.setColorFilter(color)
            text.setTextColor(color)
            text.typeface = fontSelected
        } else {
            val color = ContextCompat.getColor(this, R.color.muted)
            pill.background = null
            icon.setColorFilter(color)
            text.setTextColor(color)
            text.typeface = fontNormal
        }
    }

    fun openTab(index: Int) {
        pager.currentItem = index
    }
}
