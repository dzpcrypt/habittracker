package com.habittracker.app.ui.rewards

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.habittracker.app.util.LevelRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.habittracker.app.data.repository.RewardsRepository

// Class thường (không phải data class) để StateFlow luôn phát lại khi chọn khung / màu
class RewardsState(val name: String, val level: Int, val xp: Int, val frame: Int, val nameColor: Int)

class RewardsViewModel : ViewModel() {

    private val uid: String? = FirebaseAuth.getInstance().currentUser?.uid

    private val _state = MutableStateFlow<RewardsState?>(null)     // null = đang tải
    val state: StateFlow<RewardsState?> = _state.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message.asStateFlow()

    init {
        if (uid == null) {
            // Chưa đăng nhập: dữ liệu mẫu để xem được giao diện (đúng số liệu thiết kế). Lưu sẽ báo cần đăng nhập.
            _state.value = RewardsState("Minh Anh", 7, 1240, 2, 2)
        } else {
            RewardsRepository.load(uid,
                onResult = { u ->
                    val level = 20 // TAM TEST FULL CAP (nho tra ve u.level.coerceAtLeast(1))
                    // Chưa ai lưu xp thì lấy mốc đầu của cấp hiện tại
                    val xp = (level - 1) * LevelRules.XP_PER_LEVEL
                    _state.value = RewardsState(u.name, level, xp, u.frame.coerceIn(0, 5), u.nameColor.coerceIn(0, 5))
                },
                onError = {
                    _message.value = it
                    _state.value = RewardsState("", 1, 0, 0, 0)
                })
        }
    }

    // Chọn chỉ đổi thẻ xem trước, chưa lưu
    fun selectFrame(i: Int) {
        val s = _state.value ?: return
        _state.value = RewardsState(s.name, s.level, s.xp, i, s.nameColor)
    }

    fun selectColor(i: Int) {
        val s = _state.value ?: return
        _state.value = RewardsState(s.name, s.level, s.xp, s.frame, i)
    }

    /** Lựa chọn đang lưu mà đã bị khóa lại (tụt cấp): chuyển về mốc cao nhất còn mở và lưu lại. */
    fun correctIfLocked(maxTier: Int) {
        val s = _state.value ?: return
        if (s.frame <= maxTier && s.nameColor <= maxTier) return
        _state.value = RewardsState(s.name, s.level, s.xp, minOf(s.frame, maxTier), minOf(s.nameColor, maxTier))
        save(silent = true)
    }

    fun save(silent: Boolean = false) {
        val s = _state.value ?: return
        _saving.value = true
        RewardsRepository.save(s.frame, s.nameColor, s.level) { err ->
            _saving.value = false
            if (err != null) {
                _message.value = err                    // giữ nguyên lựa chọn để bấm lại
            } else if (!silent) {
                _message.value = "Đã lưu. Bạn bè sẽ thấy khung và màu tên mới trong Thử thách nhóm."
            }
        }
    }

    fun clearMessage() {
        _message.value = ""
    }
}