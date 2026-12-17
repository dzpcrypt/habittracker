package com.habittracker.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import com.habittracker.app.ui.auth.LoginActivity
import com.habittracker.app.ui.main.MainPagerAdapter
import com.habittracker.app.util.NotificationHelper
import com.habittracker.app.util.Prefs
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var pager: ViewPager2
    private val fontSelected by lazy { ResourcesCompat.getFont(this, R.font.lexend_semibold) }
    private val fontNormal by lazy { ResourcesCompat.getFont(this, R.font.lexend_medium) }
    private var appliedThemeKey: String = "default"
    private var appliedTextSizeKey: String = "large"

    // Áp dụng cỡ chữ đã chọn trong Giao diện & chủ đề (A12 SharedPreferences)
    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("habit_prefs", Context.MODE_PRIVATE)
        val sizeKey = prefs.getString("text_size_key", "large") ?: "large"
        val scale = when (sizeKey) {
            "medium" -> 0.92f
            "xlarge" -> 1.14f
            else -> 1.0f
        }
        val config = Configuration(newBase.resources.configuration)
        config.fontScale = scale
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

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

        // Ghi nhận chủ đề màu và cỡ chữ hiện tại
        val prefs = getSharedPreferences("habit_prefs", Context.MODE_PRIVATE)
        appliedThemeKey = prefs.getString("theme_key", "default") ?: "default"
        appliedTextSizeKey = prefs.getString("text_size_key", "large") ?: "large"

        // Tạo kênh thông báo ưu tiên cao và đồng bộ trạng thái bật/tắt nhắc nhở
        NotificationHelper.createChannel(this)
        Prefs.setRemindersOn(this, prefs.getBoolean("allow_notification", true))
        requestNotificationPermissionIfNeeded()

        // Chưa đăng nhập thì chuyển sang màn Đăng nhập
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        setupTabs()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences("habit_prefs", Context.MODE_PRIVATE)
        val themeNow = prefs.getString("theme_key", "default") ?: "default"
        val sizeNow = prefs.getString("text_size_key", "large") ?: "large"
        if (themeNow != appliedThemeKey || sizeNow != appliedTextSizeKey) {
            recreate()
        }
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

    private fun themeAccentColor(): Int {
        return when (appliedThemeKey) {
            "mono" -> Color.parseColor("#1E2923")
            "matcha" -> Color.parseColor("#4D7C0F")
            "sunset" -> Color.parseColor("#C2410C")
            "sweet" -> Color.parseColor("#BE185D")
            "night_blue" -> Color.parseColor("#0F172A")
            else -> ContextCompat.getColor(this, R.color.primary)
        }
    }

    private fun themeSoftColor(): Int {
        return when (appliedThemeKey) {
            "mono" -> Color.parseColor("#E5E7EB")
            "matcha" -> Color.parseColor("#ECFCCB")
            "sunset" -> Color.parseColor("#FFEDD5")
            "sweet" -> Color.parseColor("#FCE7F3")
            "night_blue" -> Color.parseColor("#E2E8F0")
            else -> ContextCompat.getColor(this, R.color.soft_green)
        }
    }

    // Tab đang chọn: đổi theo chủ đề màu đã chọn trong Giao diện & chủ đề
    private fun setTabStyle(tab: TabLayout.Tab, selected: Boolean) {
        val tabView = tab.customView!!
        val pill = tabView.findViewById<View>(R.id.tabPill)
        val icon = tabView.findViewById<ImageView>(R.id.tabIcon)
        val text = tabView.findViewById<TextView>(R.id.tabText)

        if (selected) {
            val color = themeAccentColor()
            pill.setBackgroundResource(R.drawable.bg_tab_indicator)
            pill.backgroundTintList = ColorStateList.valueOf(themeSoftColor())
            icon.setColorFilter(color)
            text.setTextColor(color)
            text.typeface = fontSelected
        } else {
            val color = ContextCompat.getColor(this, R.color.muted)
            pill.background = null
            pill.backgroundTintList = null
            icon.setColorFilter(color)
            text.setTextColor(color)
            text.typeface = fontNormal
        }
    }

    fun openTab(index: Int) {
        pager.currentItem = index
    }
}
