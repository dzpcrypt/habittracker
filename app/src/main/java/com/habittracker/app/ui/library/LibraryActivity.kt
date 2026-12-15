package com.habittracker.app.ui.library

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.habittracker.app.R
import kotlinx.coroutines.launch

class LibraryActivity : AppCompatActivity() {

    private val vm: LibraryViewModel by viewModels()
    private lateinit var adapter: LibraryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_library)

        val rv = findViewById<RecyclerView>(R.id.rvLibrary)
        val progress = findViewById<ProgressBar>(R.id.progress)
        val layoutError = findViewById<View>(R.id.layoutError)
        val tvError = findViewById<TextView>(R.id.tvError)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnRetry).setOnClickListener { vm.load() }

        adapter = LibraryAdapter { item -> /* 4E: thêm vào Firebase */ }
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.items.collect { adapter.submit(it) } }
                launch {
                    vm.loading.collect { progress.visibility = if (it) View.VISIBLE else View.GONE }
                }
                launch {
                    vm.error.collect { msg ->
                        layoutError.visibility = if (msg != null) View.VISIBLE else View.GONE
                        tvError.text = msg ?: ""
                    }
                }
            }
        }

        if (savedInstanceState == null) vm.load()   // xoay màn hình không tải lại
    }
}