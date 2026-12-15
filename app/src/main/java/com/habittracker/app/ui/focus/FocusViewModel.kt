package com.habittracker.app.ui.focus

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FocusViewModel : ViewModel() {
    var totalSec = 20 * 60          // tổng thời lượng (giây)
    var endAt = 0L                  // thời điểm hết giờ (ms); 0 = đang không chạy
    var pausedLeft = totalSec       // số giây còn lại lúc tạm dừng

    private val _left = MutableStateFlow(totalSec)
    val left: StateFlow<Int> = _left.asStateFlow()

    val running: Boolean get() = endAt > 0

    fun start() {
        if (!running) endAt = System.currentTimeMillis() + pausedLeft * 1000L
    }

    fun pause() {
        if (running) {
            pausedLeft = secondsLeft()
            endAt = 0
        }
    }

    fun reset(minutes: Int) {
        endAt = 0
        totalSec = minutes * 60
        pausedLeft = totalSec
        _left.value = totalSec
    }

    fun secondsLeft(): Int =
        if (running) ((endAt - System.currentTimeMillis()) / 1000).toInt().coerceAtLeast(0)
        else pausedLeft

    fun tick() {
        _left.value = secondsLeft()
        fun finishNow() {
            endAt = 0
            pausedLeft = 0
            _left.value = 0
        }
    }
    fun finishNow() {
        endAt = 0
        pausedLeft = 0
        _left.value = 0
    }
}