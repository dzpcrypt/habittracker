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
