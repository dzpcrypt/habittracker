package com.habittracker.app.ui.addhabit

import android.app.TimePickerDialog
import android.content.Intent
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
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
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
import com.habittracker.app.data.model.Habit
import com.habittracker.app.ui.library.LibraryActivity
import com.habittracker.app.util.Extras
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
    private lateinit var switchRemind: MaterialSwitch
    private var isEdit = false

    // Nhận thói quen mẫu khi chọn từ màn Thư viện (TV3)
    private val libraryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val data = result.data ?: return@registerForActivityResult

        val name = data.getStringExtra(Extras.HABIT_NAME)
        if (!name.isNullOrBlank()) {
            edtName.setText(name)
        }
        val desc = data.getStringExtra(Extras.HABIT_DESC)
        if (desc != null) {
            edtDesc.setText(desc)
        }
        val icon = data.getStringExtra(Extras.HABIT_ICON)
        val iconIdx = iconKeys.indexOf(icon)
        if (iconIdx >= 0) {
            vm.iconIndex = iconIdx
        }
        val color = data.getStringExtra(Extras.HABIT_COLOR)
        val colorIdx = colors.indexOfFirst { it.equals(color, ignoreCase = true) }
        if (colorIdx >= 0) {
            vm.colorIndex = colorIdx
        }

        showColors()
        showIcons()
        updatePreview()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_habit)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.addRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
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
        switchRemind = findViewById(R.id.switchRemind)

        // Có HABIT_ID thì là chế độ sửa
        val habitId = intent.getStringExtra(Extras.HABIT_ID)
        isEdit = habitId != null
        if (habitId != null) {
            findViewById<TextView>(R.id.tvTitle).text = "Sửa thói quen"
            val btnDelete = findViewById<Button>(R.id.btnDelete)
            btnDelete.visibility = View.VISIBLE
            btnDelete.setOnClickListener { confirmDelete() }
            if (savedInstanceState == null) vm.load(habitId)
        }

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<View>(R.id.btnLibrary).setOnClickListener {
            libraryLauncher.launch(Intent(this, LibraryActivity::class.java))
        }

        edtName.doAfterTextChanged {
            updatePreviewName()
            if (edtName.error != null) {
                edtName.error = null
                edtName.setBackgroundResource(R.drawable.bg_edit_name)
            }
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
                        findViewById<Button>(R.id.btnDelete).isEnabled = !isSaving
                        btnSave.text = if (isSaving) "Đang lưu..." else if (isEdit) "Lưu thay đổi" else "Lưu thói quen"
                    }
                }
                launch {
                    vm.saved.collect { isSaved -> if (isSaved) finish() }
                }
                launch {
                    vm.loaded.collect { habit ->
                        if (habit != null) {
                            fillForm(habit)
                            vm.onFilled()
                        }
                    }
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
            applicationContext,
            name,
            edtDesc.text.toString().trim(),
            iconKeys[vm.iconIndex],
            colors[vm.colorIndex],
            days
        )
    }

    // Điền dữ liệu cũ vào form (chế độ sửa)
    private fun fillForm(habit: Habit) {
        edtName.setText(habit.name)
        edtDesc.setText(habit.description)
        vm.iconIndex = if (iconKeys.contains(habit.icon)) iconKeys.indexOf(habit.icon) else 0
        vm.colorIndex = if (colors.contains(habit.color)) colors.indexOf(habit.color) else 0
        for (i in dayChecks.indices) {
            dayChecks[i].isChecked = habit.repeatDays.contains(i + 1)
        }
        vm.remind = habit.reminderTime.isNotEmpty()
        if (vm.remind) vm.time = habit.reminderTime
        switchRemind.isChecked = vm.remind
        tvTime.text = vm.time
        showIcons()
        showColors()
        updatePreview()
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle("Xóa thói quen?")
            .setMessage("Thói quen và toàn bộ lịch sử hoàn thành sẽ bị xóa. Không thể hoàn tác.")
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Xóa") { _, _ ->
                if (isOnline()) {
                    vm.delete(applicationContext)
                } else {
                    Snackbar.make(btnSave, "Không có kết nối mạng", Snackbar.LENGTH_LONG).show()
                }
            }
            .show()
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

    private fun updatePreviewName() {
        val name = edtName.text.toString().trim()
        val textToShow = if (name.isEmpty()) "Tên thói quen" else name
        if (tvPreviewName.text.toString() != textToShow) {
            tvPreviewName.text = textToShow
        }
    }

    // Khung "Xem trước" đổi theo tên, icon, màu đang chọn
    private fun updatePreview() {
        updatePreviewName()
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
