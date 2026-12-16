package com.habittracker.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.BuildConfig
import com.habittracker.app.data.model.Habit

class HabitRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance(BuildConfig.DB_URL).reference
    private val uid get() = auth.currentUser?.uid ?: ""

    private fun habitsRef() = db.child("habits").child(uid)

    // Nghe liên tục: dữ liệu đổi thì onChange được gọi lại
    fun listenHabits(onChange: (List<Habit>) -> Unit, onError: (String) -> Unit): ValueEventListener {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Habit>()
                for (child in snapshot.children) {
                    val habit = child.getValue(Habit::class.java)
                    if (habit != null) list.add(habit)
                }
                onChange(list)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        }
        habitsRef().orderByChild("createdAt").addValueEventListener(listener)
        return listener
    }

    // Gỡ đúng query đã đăng ký ở listenHabits
    fun stopListen(listener: ValueEventListener) {
        habitsRef().orderByChild("createdAt").removeEventListener(listener)
    }

    fun getHabit(id: String, onResult: (Habit?) -> Unit) {
        habitsRef().child(id).get()
            .addOnSuccessListener { onResult(it.getValue(Habit::class.java)) }
            .addOnFailureListener { onResult(null) }
    }

    // onDone(null) = thành công, onDone("lỗi") = thất bại
    fun addHabit(h: Habit, onDone: (String?) -> Unit) {
        val ref = habitsRef().push()
        h.id = ref.key ?: ""
        h.createdAt = System.currentTimeMillis()
        ref.setValue(h).addOnCompleteListener { task ->
            if (task.isSuccessful) onDone(null) else onDone(task.exception?.message ?: "Có lỗi, thử lại nhé")
        }
    }

    fun updateHabit(h: Habit, onDone: (String?) -> Unit) {
        habitsRef().child(h.id).setValue(h).addOnCompleteListener { task ->
            if (task.isSuccessful) onDone(null) else onDone(task.exception?.message ?: "Có lỗi, thử lại nhé")
        }
    }

    // Xoá thói quen thì xoá luôn lịch sử tick của nó
    fun deleteHabit(id: String, onDone: (String?) -> Unit) {
        habitsRef().child(id).removeValue().addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                onDone(task.exception?.message ?: "Có lỗi, thử lại nhé")
                return@addOnCompleteListener
            }
            db.child("logs").child(uid).child(id).removeValue()
            onDone(null)
        }
    }
}
