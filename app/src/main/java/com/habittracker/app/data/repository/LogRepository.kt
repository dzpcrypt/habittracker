package com.habittracker.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.BuildConfig
import java.time.LocalDate

// Cấu trúc: logs/{uid}/{habitId}/{yyyy-MM-dd} = true
class LogRepository {
    // Đọc một lần toàn bộ nút logs/{uid} (null nếu lỗi mạng / mất quyền)
    fun getAllLogs(onResult: (Map<String, Set<String>>?) -> Unit) {
        if (uid.isEmpty()) {
            onResult(emptyMap())
            return
        }
        logsRef().get()
            .addOnSuccessListener { snapshot ->
                val result = mutableMapOf<String, Set<String>>()
                for (habitSnap in snapshot.children) {
                    val habitId = habitSnap.key ?: continue
                    if (habitId.isEmpty()) continue
                    val dates = mutableSetOf<String>()
                    for (dateSnap in habitSnap.children) {
                        val dateKey = dateSnap.key ?: continue
                        val done = dateSnap.getValue(Boolean::class.java) ?: true
                        if (done && dateKey.isNotEmpty()) dates.add(dateKey)
                    }
                    result[habitId] = dates
                }
                onResult(result)
            }
            .addOnFailureListener {
                onResult(null)
            }
    }
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance(BuildConfig.DB_URL).reference
    private val uid get() = auth.currentUser?.uid ?: ""

    private fun logsRef() = db.child("logs").child(uid)

    // done = true thì ghi true, false thì xoá khoá ngày đó
    fun setDone(habitId: String, date: String, done: Boolean, onDone: (String?) -> Unit) {
        val ref = logsRef().child(habitId).child(date)
        val task = if (done) ref.setValue(true) else ref.removeValue()
        task.addOnCompleteListener {
            if (it.isSuccessful) onDone(null) else onDone(it.exception?.message ?: "Không lưu được, thử lại")
        }
    }

    // Trả về các habitId đã làm trong ngày date
    fun listenDone(date: String, onChange: (Set<String>) -> Unit, onError: (String) -> Unit = {}): ValueEventListener {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val ids = mutableSetOf<String>()
                for (habit in snapshot.children) {
                    if (habit.hasChild(date)) ids.add(habit.key ?: "")
                }
                onChange(ids)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        logsRef().addValueEventListener(listener)
        return listener
    }

    fun listenDoneToday(onChange: (Set<String>) -> Unit, onError: (String) -> Unit = {}): ValueEventListener {
        return listenDone(LocalDate.now().toString(), onChange, onError)
    }

    // Nghe liên tục toàn bộ lịch sử tick: habitId -> các ngày đã làm (TV4 dùng cho Thống kê).
    // Tick hay bỏ tick ở màn khác thì onChange được gọi lại ngay. Gỡ bằng stopListen.
    fun listenAllLogs(onChange: (Map<String, Set<String>>) -> Unit, onError: (String) -> Unit = {}): ValueEventListener {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val result = mutableMapOf<String, Set<String>>()
                for (habit in snapshot.children) {
                    val dates = mutableSetOf<String>()
                    for (date in habit.children) dates.add(date.key ?: "")
                    result[habit.key ?: ""] = dates
                }
                onChange(result)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        logsRef().addValueEventListener(listener)
        return listener
    }

    fun stopListen(listener: ValueEventListener) {
        logsRef().removeEventListener(listener)
    }

    // Các ngày đã làm của một thói quen (TV3, TV4 dùng tính streak, thống kê)
    fun getLogs(habitId: String, onResult: (Set<String>) -> Unit) {
        logsRef().child(habitId).get()
            .addOnSuccessListener { snapshot ->
                val dates = mutableSetOf<String>()
                for (child in snapshot.children) dates.add(child.key ?: "")
                onResult(dates)
            }
            .addOnFailureListener { onResult(setOf()) }
    }
}
