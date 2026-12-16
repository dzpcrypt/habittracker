package com.habittracker.app.ui.library

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.habittracker.app.R
import com.habittracker.app.util.Extras
import kotlinx.coroutines.launch

class LibraryActivity : AppCompatActivity() {

    private val vm: LibraryViewModel by viewModels()
    private lateinit var adapter: LibraryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_library)

        val root = findViewById<View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val rv = findViewById<RecyclerView>(R.id.rvLibrary)
        val progress = findViewById<ProgressBar>(R.id.progress)
        val layoutError = findViewById<View>(R.id.layoutError)
        val tvError = findViewById<TextView>(R.id.tvError)
        val tvEmpty = findViewById<TextView>(R.id.tvEmpty)
        val searchView = findViewById<SearchView>(R.id.searchView)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnRetry).setOnClickListener { vm.load() }

        val isPicker = callingActivity != null
        adapter = LibraryAdapter(isPickerMode = isPicker) { item ->
            if (isPicker) {
                // Được mở bằng registerForActivityResult (từ AddHabitActivity): trả mẫu về rồi đóng
                val data = Intent()
                    .putExtra(Extras.HABIT_NAME, item.name)
                    .putExtra(Extras.HABIT_DESC, item.description)
                    .putExtra(Extras.HABIT_ICON, item.icon)
                    .putExtra(Extras.HABIT_COLOR, item.color)
                setResult(RESULT_OK, data)
                finish()
            } else {
                // Mở trực tiếp: thêm nhanh vào danh sách thói quen trên Firebase (A15.3)
                vm.addToHabits(item) { err ->
                    val msg = if (err == null) "Đã thêm “${item.name}”" else "Không thêm được: $err"
                    Snackbar.make(rv, msg, Snackbar.LENGTH_SHORT).show()
                }
            }
        }
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        // Ô tìm kiếm (A10): gõ chữ nào lọc ngay chữ đó
        searchView.setQuery(vm.query.value, false)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(q: String?) = false
            override fun onQueryTextChange(q: String?): Boolean {
                vm.setQuery(q ?: "")
                return true
            }
        })

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.items.collect { list ->
                        adapter.submit(list)
                        val q = vm.query.value.trim()
                        tvEmpty.text = if (q.isEmpty()) "Không tìm thấy mẫu phù hợp"
                        else "Không tìm thấy “$q”"
                        tvEmpty.visibility =
                            if (list.isEmpty() && !vm.loading.value && vm.error.value == null)
                                View.VISIBLE else View.GONE
                    }
                }
                launch { vm.addedNames.collect { adapter.setAddedNames(it) } }
                launch { vm.categories.collect { buildChips(it) } }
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

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // Tạo các nút danh mục: "Tất cả" + mỗi nhóm trong JSON
    private fun buildChips(cats: List<String>) {
        val group = findViewById<RadioGroup>(R.id.radioCategories)
        group.setOnCheckedChangeListener(null)
        group.removeAllViews()
        for (c in listOf("") + cats) {
            val rb = RadioButton(this)
            rb.id = View.generateViewId()
            rb.tag = c
            rb.text = if (c.isEmpty()) "Tất cả" else c
            rb.setButtonDrawable(null)
            rb.background = ContextCompat.getDrawable(this, R.drawable.bg_chip)
            rb.setTextColor(ContextCompat.getColorStateList(this, R.color.chip_text))
            rb.textSize = 15f
            rb.typeface = ResourcesCompat.getFont(this, R.font.lexend_semibold)
            rb.gravity = Gravity.CENTER
            rb.setPadding(dp(16), 0, dp(16), 0)
            val lp = RadioGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40))
            lp.marginEnd = dp(8)
            rb.layoutParams = lp
            group.addView(rb)
            if (c == vm.category.value) rb.isChecked = true
        }
        group.setOnCheckedChangeListener { g, id ->
            val rb = g.findViewById<RadioButton>(id)
            vm.setCategory(rb.tag as String)
        }
    }
}
