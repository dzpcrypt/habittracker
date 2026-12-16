package com.habittracker.app.ui.splash

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.habittracker.app.MainActivity
import com.habittracker.app.R
import com.habittracker.app.ui.auth.LoginActivity
import com.habittracker.app.ui.onboarding.OnboardingActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    private var opened = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Nền xanh đậm nên icon thanh trạng thái phải màu trắng
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContentView(R.layout.activity_splash)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.splashRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // Chạm để vào luôn, không cần chờ
        findViewById<View>(R.id.splashRoot).setOnClickListener { openNext() }

        // Chờ 1,5 giây bằng coroutine (A05.a, A14.2), không dùng Thread.sleep vì sẽ treo giao diện
        lifecycleScope.launch {
            delay(1500)
            openNext()
        }
    }

    private fun openNext() {
        if (opened) return   // chạm và hết giờ cùng lúc thì chỉ mở 1 lần
        opened = true
        // Chưa xem giới thiệu thì mở Giới thiệu, rồi mới vào app
        val prefs = getSharedPreferences(OnboardingActivity.PREFS, MODE_PRIVATE)
        val seen = prefs.getBoolean(OnboardingActivity.KEY_SEEN, false)
        if (!seen) {
            startActivity(Intent(this, OnboardingActivity::class.java))
        } else if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
        } else {
            startActivity(Intent(this, MainActivity::class.java))
        }
        finish()   // bấm Back không quay lại màn chờ
    }
}
