package com.habittracker.app.ui.addhabit

import android.app.TimePickerDialog
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.materialswitch.MaterialSwitch
import com.habittracker.app.R
import kotlinx.coroutines.launch

class AddHabitActivity : AppCompatActivity() {

    private val vm: AddHabitViewModel by viewModels()

    // 10 biểu tượng và 5 màu giống thiết kế
    private val iconKeys = listOf("book", "globe", "dumbbell", "moon", "water", "pencil", "music", "heart", "sun", "code")
    private val iconRes = listOf(
        R.drawable.ic_book, R.drawable.ic_globe, R.drawable.ic_dumbbell, R.drawable.ic_moon, R.drawable.ic_water,
        R.drawable.ic_pencil, R.drawable.ic_music, R.drawable.ic_heart, R.drawable.ic_sun, R.drawable.ic_code
    )
    private val colors = listOf("#15803D", "#1D5FB8", "#C2410C", "#6D3FC8", "#B4236E")
    private val softColors = listOf(R.color.soft_green, R.color.soft_blue, R.color.soft_orange, R.color.soft_purple, R.color.soft_pink)

    private lateinit var edtName: EditText
    private lateinit var tvPreviewName: TextView
    private lateinit var ivPreviewIcon: ImageView
    private lateinit var previewIconBox: View
    private lateinit var iconRow1: LinearLayout
    private lateinit var iconRow2: LinearLayout
    private lateinit var colorRow: LinearLayout
    private lateinit var tvTime: TextView
    private lateinit var edtDesc: EditText
    private lateinit var tvDaysError: TextView
    private lateinit var btnSave: Button
    private lateinit var dayChecks: List<CheckBox>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_habit)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.addRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        edtName = findViewById(R.id.edtName)
        tvPreviewName = findViewById(R.id.tvPreviewName)
        ivPreviewIcon = findViewById(R.id.ivPreviewIcon)
        previewIconBox = findViewById(R.id.previewIconBox)
        iconRow1 = findViewById(R.id.iconRow1)
        iconRow2 = findViewById(R.id.iconRow2)
        colorRow = findViewById(R.id.colorRow)
        tvTime = findViewById(R.id.tvTime)
        edtDesc = findViewById(R.id.edtDesc)
        tvDaysError = findViewById(R.id.tvDaysError)
        btnSave = findViewById(R.id.btnSave)
        // Thứ tự T2..CN khớp với repeatDays 1..7
        dayChecks = listOf(
            findViewById(R.id.cbMon), findViewById(R.id.cbTue), findViewById(R.id.cbWed), findViewById(R.id.cbThu),
            findViewById(R.id.cbFri), findViewById(R.id.cbSat), findViewById(R.id.cbSun)
        )
        val switchRemind = findViewById<MaterialSwitch>(R.id.switchRemind)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<View>(R.id.btnLibrary).setOnClickListener {
            // TODO TV3: mở LibraryActivity, nhận thói quen mẫu bằng setResult
            Toast.makeText(this, "Thư viện mẫu (TV3)", Toast.LENGTH_SHORT).show()
        }

        edtName.doAfterTextChanged {
            updatePreview()
            edtName.setBackgroundResource(R.drawable.bg_edit_name)
        }

        // Mới mở màn thì mặc định chọn đủ 7 ngày
        if (savedInstanceState == null) {
            for (cb in dayChecks) cb.isChecked = true
        }
        for (cb in dayChecks) {
            cb.setOnCheckedChangeListener { _, _ -> tvDaysError.visibility = View.GONE }
        }

        btnSave.setOnClickListener { onSaveClick() }

        // Nhắc nhở: tắt thì ẩn ô giờ
        switchRemind.isChecked = vm.remind
        tvTime.text = vm.time
        tvTime.visibility = if (vm.remind) View.VISIBLE else View.GONE
        switchRemind.setOnCheckedChangeListener { _, isChecked ->
            vm.remind = isChecked
            tvTime.visibility = if (isChecked) View.VISIBLE else View.GONE
        }
        tvTime.setOnClickListener { showTimePicker() }

        showIcons()
        showColors()
        updatePreview()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.saving.collect { isSaving ->
                        btnSave.isEnabled = !isSaving
                        btnSave.text = if (isSaving) "Đang lưu..." else "Lưu thói quen"
                    }
                }
                launch {
                    vm.saved.collect { isSaved -> if (isSaved) finish() }
                }
                launch {
                    vm.error.collect { message ->
                        if (message.isNotEmpty()) {
                            Snackbar.make(btnSave, message, Snackbar.LENGTH_LONG).show()
                            vm.clearError()
                        }
                    }
                }
            }
        }
    }

    private fun onSaveClick() {
        val name = edtName.text.toString().trim()
        val days = mutableListOf<Int>()
        for (i in dayChecks.indices) {
            if (dayChecks[i].isChecked) days.add(i + 1)
        }

        if (name.isEmpty()) {
            showNameError("Vui lòng nhập tên thói quen")
            return
        }
        if (vm.isDuplicate(name)) {
            showNameError("Tên này đã có, hãy đặt tên khác")
            return
        }
        if (days.isEmpty()) {
            tvDaysError.visibility = View.VISIBLE
            return
        }
        if (!isOnline()) {
            Snackbar.make(btnSave, "Không có kết nối mạng", Snackbar.LENGTH_LONG).show()
            return
        }

        vm.save(
            name,
            edtDesc.text.toString().trim(),
            iconKeys[vm.iconIndex],
            colors[vm.colorIndex],
            days
        )
    }

    private fun showNameError(message: String) {
        edtName.setBackgroundResource(R.drawable.bg_edit_name_error)
        edtName.error = message
        edtName.requestFocus()
    }

    // Mất mạng thì Firebase không gọi callback, nút Lưu sẽ treo nên phải kiểm tra trước
    private fun isOnline(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // Khung "Xem trước" đổi theo tên, icon, màu đang chọn
    private fun updatePreview() {
        val name = edtName.text.toString().trim()
        tvPreviewName.text = if (name.isEmpty()) "Tên thói quen" else name
        ivPreviewIcon.setImageResource(iconRes[vm.iconIndex])
        ivPreviewIcon.setColorFilter(Color.parseColor(colors[vm.colorIndex]))
        previewIconBox.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(this, softColors[vm.colorIndex]))
    }

    // Vẽ 10 ô biểu tượng, 5 ô mỗi hàng
    private fun showIcons() {
        iconRow1.removeAllViews()
        iconRow2.removeAllViews()
        val color = Color.parseColor(colors[vm.colorIndex])
        val soft = ContextCompat.getColor(this, softColors[vm.colorIndex])
        val ink = ContextCompat.getColor(this, R.color.ink)
        val muted = ContextCompat.getColor(this, R.color.muted)

        for (i in iconRes.indices) {
            val selected = i == vm.iconIndex
            val box = ImageView(this)
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            if (i % 5 != 0) params.marginStart = dpToPx(8)
            box.layoutParams = params
            box.setImageResource(iconRes[i])
            box.setPadding(dpToPx(14), dpToPx(14), dpToPx(14), dpToPx(14))
            box.contentDescription = iconKeys[i]

            // Ô đang chọn: nền nhạt + viền theo màu đã chọn; ô khác: trắng viền đen
            val bg = GradientDrawable()
            bg.cornerRadius = dpToPx(12).toFloat()
            if (selected) {
                bg.setColor(soft)
                bg.setStroke(dpToPx(2), color)
                box.setColorFilter(color)
            } else {
                bg.setColor(Color.WHITE)
                bg.setStroke(dpToPx(2), ink)
                box.setColorFilter(muted)
            }
            box.background = bg

            box.setOnClickListener {
                vm.iconIndex = i
                showIcons()
                updatePreview()
            }
            if (i < 5) iconRow1.addView(box) else iconRow2.addView(box)
        }
    }

    // Vẽ 5 chấm màu, chấm đang chọn có viền đen 3dp
    private fun showColors() {
        colorRow.removeAllViews()
        for (i in colors.indices) {
            val dot = View(this)
            val params = LinearLayout.LayoutParams(dpToPx(44), dpToPx(44))
            if (i > 0) params.marginStart = dpToPx(10)
            dot.layoutParams = params

            val bg = GradientDrawable()
            bg.shape = GradientDrawable.OVAL
            bg.setColor(Color.parseColor(colors[i]))
            if (i == vm.colorIndex) {
                bg.setStroke(dpToPx(3), ContextCompat.getColor(this, R.color.ink))
            } else {
                bg.setStroke(dpToPx(3), Color.WHITE)
            }
            dot.background = bg

            dot.setOnClickListener {
                vm.colorIndex = i
                showColors()
                showIcons()
                updatePreview()
            }
            colorRow.addView(dot)
        }
    }

    private fun showTimePicker() {
        val parts = vm.time.split(":")
        val dialog = TimePickerDialog(this, { _, hour, minute ->
            vm.time = String.format("%02d:%02d", hour, minute)
            tvTime.text = vm.time
        }, parts[0].toInt(), parts[1].toInt(), true)
        dialog.show()
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}
