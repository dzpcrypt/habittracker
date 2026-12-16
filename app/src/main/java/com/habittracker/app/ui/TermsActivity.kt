package com.habittracker.app.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.webkit.WebView
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.habittracker.app.R

class TermsActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var tvTitle: TextView
    private lateinit var tvUrl: TextView
    private lateinit var btnTerms: Button
    private lateinit var btnPrivacy: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_terms)

        webView = findViewById(R.id.webView)
        tvTitle = findViewById(R.id.tvTitle)
        tvUrl = findViewById(R.id.tvUrl)
        btnTerms = findViewById(R.id.btnTerms)
        btnPrivacy = findViewById(R.id.btnPrivacy)

        webView.settings.javaScriptEnabled = false
        webView.settings.allowFileAccess = true

        findViewById<ImageButton>(R.id.btnClose).setOnClickListener {
            finish()
        }

        btnTerms.setOnClickListener { showTerms() }
        btnPrivacy.setOnClickListener { showPrivacy() }

        if (intent.getStringExtra("tab") == "privacy") {
            showPrivacy()
        } else {
            showTerms()
        }
    }

    private fun showTerms() {
        val url = "file:///android_asset/terms.html"
        tvTitle.text = "Điều khoản sử dụng"
        tvUrl.text = url
        updateTabState(isTerms = true)
        webView.loadUrl(url)
    }

    private fun showPrivacy() {
        val url = "file:///android_asset/privacy.html"
        tvTitle.text = "Quyền riêng tư"
        tvUrl.text = url
        updateTabState(isTerms = false)
        webView.loadUrl(url)
    }

    private fun updateTabState(isTerms: Boolean) {
        val primaryRes = resources.getIdentifier("primary", "color", packageName)
        val activeBg = if (primaryRes != 0) ContextCompat.getColor(this, primaryRes) else Color.parseColor("#11261D")
        val inactiveBg = Color.parseColor("#F1F5F3")
        val activeText = Color.WHITE
        val inactiveText = Color.parseColor("#111814")

        btnTerms.backgroundTintList = ColorStateList.valueOf(if (isTerms) activeBg else inactiveBg)
        btnTerms.setTextColor(if (isTerms) activeText else inactiveText)

        btnPrivacy.backgroundTintList = ColorStateList.valueOf(if (!isTerms) activeBg else inactiveBg)
        btnPrivacy.setTextColor(if (!isTerms) activeText else inactiveText)
    }
}