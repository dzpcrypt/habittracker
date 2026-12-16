package com.habittracker.app.ui.auth

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.habittracker.app.R

class RegisterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Nút quay lại và "Đăng nhập" đều đóng màn này; LoginActivity nằm ngay bên dưới (A04: back stack)
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.tvGoLogin).setOnClickListener { finish() }
    }
}