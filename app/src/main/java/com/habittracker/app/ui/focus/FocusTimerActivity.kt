package com.habittracker.app.ui.focus

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.habittracker.app.R
import com.habittracker.app.util.Extras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FocusTimerActivity : AppCompatActivity() {

    private val vm: FocusViewModel by viewModels()   // A05.a
    private lateinit var tvClock: TextView
    private lateinit var tvStatus: TextView
    private lateinit var ringProgress: ProgressBar
    private lateinit var btnToggle: ImageButton
    private lateinit var cardDone: View
    private lateinit var tvDoneMsg: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_focus_timer)

        tvClock = findViewById(R.id.tvClock)
        tvStatus = findViewById(R.id.tvStatus)
        ringProgress = findViewById(R.id.ringProgress)
        btnToggle = findViewById(R.id.btnToggle)
        cardDone = findViewById(R.id.cardDone)
        tvDoneMsg = findViewById(R.id.tvDoneMsg)

        val habitName = intent.getStringExtra(Extras.HABIT_NAME)
        if (!habitName.isNullOrBlank()) {
            findViewById<TextView>(R.id.tvHabitName).text = habitName
        }

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        tvClock.setOnClickListener { showCustomDurationDialog() }
        tvStatus.setOnClickListener { showCustomDurationDialog() }

        btnToggle.setOnClickListener {
            if (vm.running) vm.pause() else vm.start()
            vm.tick()
            showTime(vm.secondsLeft())
            updateToggleIcon()
        }

        findViewById<ImageButton>(R.id.btnReset).setOnClickListener {
            vm.reset(vm.totalSec / 60)
            cardDone.visibility = View.GONE
            showTime(vm.secondsLeft())
            updateToggleIcon()
        }

        findViewById<ImageButton>(R.id.btnFinish).setOnClickListener {
            vm.finishNow()
            vm.tick()
            onFinished()
        }

        updateToggleIcon()
        if (vm.totalSec > 0 && vm.secondsLeft() == 0) onFinished()

        lifecycleScope.launch {                       // A14.2
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.left.collect { showTime(it) } }
                while (true) {
                    vm.tick()
                    if (vm.running && vm.secondsLeft() == 0) {
                        vm.pause()
                        onFinished()
                    }
                    delay(1000)                        // không chặn luồng chính
                }
            }
        }
    }

    private fun showCustomDurationDialog() {
        if (vm.running) {
            Toast.makeText(this, "Hãy tạm dừng trước khi đổi thời gian", Toast.LENGTH_SHORT).show()
            return
        }

        val currentMinutes = ((vm.secondsLeft() + 59) / 60).coerceIn(1, 180)
        val density = resources.displayMetrics.density
        val padHorizontal = (20 * density).toInt()
        val padTop = (8 * density).toInt()

        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = currentMinutes.toString()
            setText(currentMinutes.toString())
            setSelection(text?.length ?: 0)
        }

        val container = FrameLayout(this).apply {
            setPadding(padHorizontal, padTop, padHorizontal, 0)
            addView(input)
        }

        AlertDialog.Builder(this)
            .setTitle("Đặt thời gian (phút)")
            .setMessage("Nhập 1–180 phút (chạm đồng hồ khi đang dừng để đổi)")
            .setView(container)
            .setPositiveButton("Đồng ý") { _, _ ->
                val minutes = input.text?.toString()?.trim()?.toIntOrNull()
                if (minutes == null || minutes !in 1..180) {
                    Toast.makeText(this, "Nhập số phút từ 1 đến 180", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                vm.reset(minutes)
                cardDone.visibility = View.GONE
                showTime(vm.secondsLeft())
                updateToggleIcon()
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun showTime(sec: Int) {
        tvClock.text = String.format("%02d:%02d", sec / 60, sec % 60)
        ringProgress.progress = sec * 100 / vm.totalSec.coerceAtLeast(1)
        tvStatus.text = when {
            sec == 0 -> "Hoàn thành"
            vm.running -> "Đang tập trung…"
            sec == vm.totalSec -> "Chạm đồng hồ để chỉnh giờ"
            else -> "Tạm dừng"
        }
    }

    private fun updateToggleIcon() {
        btnToggle.setImageResource(if (vm.running) R.drawable.ic_pause else R.drawable.ic_play)
    }

    private fun onFinished() {
        showTime(vm.secondsLeft())
        updateToggleIcon()
        tvDoneMsg.text = "Xong ${vm.totalSec / 60} phút! Đã tự đánh dấu hoàn thành."
        cardDone.visibility = View.VISIBLE
    }
}