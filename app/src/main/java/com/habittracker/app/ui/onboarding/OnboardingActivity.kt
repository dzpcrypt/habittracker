package com.habittracker.app.ui.onboarding

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import com.habittracker.app.R
import com.habittracker.app.ui.auth.LoginActivity
import com.habittracker.app.ui.auth.RegisterActivity

class OnboardingActivity : AppCompatActivity() {

    private lateinit var pager: ViewPager2
    private lateinit var btnNext: Button
    private lateinit var btnSkip: View
    private lateinit var dots: List<View>

    private val pages = listOf(
        OnboardingPage(
            R.drawable.ic_check, R.color.soft_green, R.color.primary,
            "Tạo thói quen chỉ 10 giây",
            "Chọn từ thư viện mẫu hoặc tự đặt tên, biểu tượng và giờ nhắc."
        ),
        OnboardingPage(
            R.drawable.ic_flame, R.color.soft_orange, R.color.orange,
            "Giữ lửa chuỗi ngày",
            "Làm đều mỗi ngày để chuỗi tăng dần. Đạt mốc 7 – 14 – 30 ngày để nhận huy hiệu."
        ),
        OnboardingPage(
            R.drawable.ic_chart, R.color.soft_teal, R.color.teal,
            "Thấy rõ mình tiến bộ",
            "Lịch tháng, biểu đồ tuần và nhật ký cho bạn biết mình đang ở đâu."
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_onboarding)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.onboardingRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        pager = findViewById(R.id.pager)
        btnNext = findViewById(R.id.btnNext)
        btnSkip = findViewById(R.id.btnSkip)
        dots = listOf(findViewById(R.id.dot0), findViewById(R.id.dot1), findViewById(R.id.dot2))

        // Lướt ngang có sẵn trong ViewPager2, không cần tự viết
        pager.adapter = OnboardingAdapter(pages)
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                showPage(position)
            }
        })
        showPage(pager.currentItem)

        btnNext.setOnClickListener {
            if (pager.currentItem < pages.size - 1) {
                pager.currentItem = pager.currentItem + 1
            } else {
                saveSeen()
                // Đặt LoginActivity nằm dưới RegisterActivity để bấm "Đăng nhập" hoặc Back không bị thoát app
                startActivities(
                    arrayOf(
                        Intent(this, LoginActivity::class.java),
                        Intent(this, RegisterActivity::class.java)
                    )
                )
                finish()
            }
        }
        btnSkip.setOnClickListener { openLogin() }
        findViewById<View>(R.id.btnLogin).setOnClickListener { openLogin() }
    }

    // Trang cuối: nút đổi chữ "Bắt đầu ngay" và ẩn "Bỏ qua"; chấm đang chọn dài 28dp
    private fun showPage(position: Int) {
        val isLast = position == pages.size - 1
        btnNext.text = if (isLast) "Bắt đầu ngay" else "Tiếp tục"
        btnSkip.visibility = if (isLast) View.INVISIBLE else View.VISIBLE

        for (i in dots.indices) {
            val params = dots[i].layoutParams
            params.width = dpToPx(if (i == position) 28 else 10)
            dots[i].layoutParams = params
            val color = if (i == position) R.color.primary else R.color.disabled
            dots[i].backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, color))
        }
    }

    // Lưu đã xem giới thiệu (A12 SharedPreferences) để lần sau màn chờ không mở lại
    private fun saveSeen() {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_SEEN, true).apply()
    }

    private fun openLogin() {
        saveSeen()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    companion object {
        const val PREFS = "habit_prefs"
        const val KEY_SEEN = "seen_onboarding"
    }
}
