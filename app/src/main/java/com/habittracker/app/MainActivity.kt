package com.habittracker.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import com.example.habbittracker.util.NotificationHelper
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.firebase.auth.FirebaseAuth
import com.habittracker.app.ui.main.MainPagerAdapter

class MainActivity : AppCompatActivity() {

    private lateinit var pager: ViewPager2

    private val titles = listOf("Hôm nay", "Thói quen", "Thống kê", "Thử thách", "Tôi")
    private val icons = listOf(
        R.drawable.ic_home, R.drawable.ic_list, R.drawable.ic_chart, R.drawable.ic_group, R.drawable.ic_person
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        NotificationHelper.createChannel(this)
        requestNotificationPermissionIfNeeded()

        val bottomBar = findViewById<View>(R.id.bottomBar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, 0)
            // Đẩy thanh tab lên trên thanh điều hướng của hệ thống
            bottomBar.setPadding(0, 0, 0, bars.bottom)
            insets
        }

        // Đã có người đăng nhập thì vào app luôn
        if (FirebaseAuth.getInstance().currentUser != null) {
            setupTabs()
        } else {
            signInTest()
        }
    }

    // TODO TV2: xoa khi co man Dang nhap
    private fun signInTest() {
        FirebaseAuth.getInstance().signInWithEmailAndPassword("test@habit.com", "123456")
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    setupTabs()
                } else {
                    showLoginError(task.exception?.message ?: "Lỗi không xác định")
                }
            }
    }

    // Không để màn hình trắng: báo lỗi và cho thử lại hoặc thoát
    private fun showLoginError(message: String) {
        AlertDialog.Builder(this)
            .setTitle("Không đăng nhập được")
            .setMessage("Không đăng nhập được: $message")
            .setCancelable(false)
            .setPositiveButton("Thử lại") { _, _ -> signInTest() }
            .setNegativeButton("Thoát") { _, _ -> finish() }
            .show()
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
                    REQ_POST_NOTIFICATIONS
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_POST_NOTIFICATIONS) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            if (granted) {
                NotificationHelper.show(
                    c = this,
                    id = 1001,
                    title = "Đã bật thông báo thói quen",
                    text = "Nhắc nhở đã sẵn sàng hoạt động."
                )
            } else {
                Toast.makeText(
                    this,
                    "Bạn đã từ chối quyền thông báo. Có thể bật lại trong Cài đặt ứng dụng.",
                    Toast.LENGTH_LONG
                ).show()
            }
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
            text.typeface = ResourcesCompat.getFont(this, R.font.lexend_semibold)
        } else {
            val color = ContextCompat.getColor(this, R.color.muted)
            pill.background = null
            icon.setColorFilter(color)
            text.setTextColor(color)
            text.typeface = ResourcesCompat.getFont(this, R.font.lexend_medium)
        }
    }

    fun openTab(index: Int) {
        pager.currentItem = index
    }

    companion object {
        private const val REQ_POST_NOTIFICATIONS = 1001
    }
}