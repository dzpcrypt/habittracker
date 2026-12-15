package com.habittracker.app.ui.focus

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.habittracker.app.R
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

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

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

    private fun showTime(sec: Int) {
        tvClock.text = String.format("%02d:%02d", sec / 60, sec % 60)
        ringProgress.progress = sec * 100 / vm.totalSec.coerceAtLeast(1)
        tvStatus.text = when {
            sec == 0 -> "Hoàn thành"
            vm.running -> "Đang tập trung…"
            sec == vm.totalSec -> "Sẵn sàng"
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