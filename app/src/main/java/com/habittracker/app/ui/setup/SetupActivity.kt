package com.habittracker.app.ui.setup

import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.habittracker.app.MainActivity
import com.habittracker.app.R
import com.habittracker.app.ui.auth.LoginActivity
import kotlinx.coroutines.launch

class SetupActivity : AppCompatActivity() {

    private val vm: SetupViewModel by viewModels()

    private lateinit var goalChecks: List<CheckBox>
    private lateinit var tvSuggestTitle: View
    private lateinit var btnStart: Button
    private lateinit var adapter: SuggestAdapter

    // Các thói quen đang hiện trong danh sách gợi ý
    private var shown = listOf<Suggest>()

    // Mỗi mục 2 thói quen gợi ý (chữ lấy đúng Setup.dc.html), thứ tự giống 6 ô ở trên
    private val goalSuggests = listOf(
        listOf(Suggest("Học tiếng Anh 30 phút", "globe", "#15803D"), Suggest("Ôn bài 1 tiếng", "book", "#15803D")),
        listOf(Suggest("Uống đủ 2 lít nước", "water", "#B4236E"), Suggest("Ăn sáng trước 8 giờ", "heart", "#B4236E")),
        listOf(Suggest("Ngủ trước 23:00", "moon", "#6D3FC8"), Suggest("Không lướt điện thoại sau 22:30", "moon", "#6D3FC8")),
        listOf(Suggest("Tập thể dục 30 phút", "dumbbell", "#C2410C"), Suggest("Đi bộ 6.000 bước", "dumbbell", "#C2410C")),
        listOf(Suggest("Thiền 10 phút", "sun", "#1D5FB8"), Suggest("Viết 3 điều biết ơn", "pencil", "#1D5FB8")),
        listOf(Suggest("Code 1 tiếng", "code", "#15803D"), Suggest("Đọc sách 20 phút", "book", "#15803D"))
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_setup)

        // Thanh dưới nền trắng kéo xuống sát đáy, chỉ cộng thêm phần thanh điều hướng vào padding
        val bottomBar = findViewById<View>(R.id.bottomBar)
        val barPadding = bottomBar.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.setupRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, 0)
            bottomBar.setPadding(bottomBar.paddingLeft, bottomBar.paddingTop, bottomBar.paddingRight, barPadding + bars.bottom)
            insets
        }

        // Chưa đăng nhập thì chuyển về màn Đăng nhập
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        tvSuggestTitle = findViewById(R.id.tvSuggestTitle)
        btnStart = findViewById(R.id.btnStart)
        goalChecks = listOf(
            findViewById(R.id.cbStudy), findViewById(R.id.cbHealth), findViewById(R.id.cbSleep),
            findViewById(R.id.cbSport), findViewById(R.id.cbMind), findViewById(R.id.cbSkill)
        )

        adapter = SuggestAdapter(vm.selected) { updateButton() }
        val rvSuggest = findViewById<RecyclerView>(R.id.rvSuggest)
        rvSuggest.layoutManager = LinearLayoutManager(this)
        rvSuggest.adapter = adapter

        // Icon trong thiết kế là 26dp, icon có sẵn là 24dp nên đặt lại kích thước
        val iconSize = (26 * resources.displayMetrics.density).toInt()
        for (cb in goalChecks) {
            val icon = cb.compoundDrawablesRelative[1]
            icon.setBounds(0, 0, iconSize, iconSize)
            cb.setCompoundDrawablesRelative(null, icon, null, null)
            cb.setOnCheckedChangeListener { _, _ -> showSuggests() }
        }
        showSuggests()

        btnStart.setOnClickListener { onStartClick() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.saving.collect { isSaving ->
                        btnStart.isEnabled = !isSaving
                        updateButton()
                    }
                }
                launch {
                    vm.done.collect { isDone -> if (isDone) openMain() }
                }
                launch {
                    vm.error.collect { message ->
                        if (message.isNotEmpty()) {
                            Snackbar.make(btnStart, message, Snackbar.LENGTH_LONG).show()
                            vm.clearError()
                        }
                    }
                }
            }
        }
    }

    // Gom gợi ý của các mục đang chọn
    private fun showSuggests() {
        val list = ArrayList<Suggest>()
        for (i in goalChecks.indices) {
            if (goalChecks[i].isChecked) list.addAll(goalSuggests[i])
        }
        shown = list
        adapter.setItems(list)
        tvSuggestTitle.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
        updateButton()
    }

    // Chỉ đếm thói quen đã tick mà đang hiện (bỏ chọn mục thì gợi ý của mục đó không tính)
    private fun updateButton() {
        if (vm.saving.value) {
            btnStart.text = "Đang tạo..."
            return
        }
        val n = shown.count { vm.selected.contains(it.name) }
        btnStart.text = if (n > 0) "Bắt đầu với $n thói quen" else "Bỏ qua, tự tạo sau"
    }

    private fun onStartClick() {
        val list = shown.filter { vm.selected.contains(it.name) }
        if (list.isEmpty()) {
            openMain()
            return
        }
        // Mất mạng thì Firebase giữ lệnh ghi lại, callback không về nên phải kiểm tra trước
        if (!isOnline()) {
            Snackbar.make(btnStart, "Không có kết nối mạng", Snackbar.LENGTH_LONG).show()
            return
        }
        vm.createHabits(list)
    }

    // Xóa back stack để bấm Back ở màn chính không quay lại màn này
    private fun openMain() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }

    private fun isOnline(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
