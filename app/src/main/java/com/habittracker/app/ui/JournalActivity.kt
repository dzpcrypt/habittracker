package com.habittracker.app.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

// Màn hình vỏ mở JournalFragment (TV4) từ Tab Tôi và Chi tiết thói quen
class JournalActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(android.R.id.content, JournalFragment())
                .commit()
        }
    }
}
