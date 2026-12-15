package com.habittracker.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.habittracker.app.BuildConfig
import com.habittracker.app.data.JournalEntry

class JournalRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance(BuildConfig.DB_URL).reference

    private fun ref() = db.child("journals").child(auth.currentUser?.uid ?: "guest")

    fun listenEntries(
        onChange: (List<JournalEntry>) -> Unit,
        onError: (String) -> Unit
    ): ValueEventListener {
        val l = object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val list = s.children.mapNotNull { it.getValue(JournalEntry::class.java) }.reversed()
                onChange(list)
            }

            override fun onCancelled(e: DatabaseError) {
                onError(e.message)
            }
        }
        ref().orderByChild("createdAt").limitToLast(30).addValueEventListener(l)
        return l
    }

    fun removeListener(listener: ValueEventListener?) {
        if (listener != null) {
            ref().removeEventListener(listener)
        }
    }

    fun save(e: JournalEntry, onDone: (String?) -> Unit) {
        val node = ref().push()
        e.id = node.key ?: ""
        e.createdAt = System.currentTimeMillis()
        node.setValue(e).addOnCompleteListener {
            onDone(if (it.isSuccessful) null else (it.exception?.message ?: "Lỗi lưu nhật ký"))
        }
    }

    fun delete(id: String, onDone: (String?) -> Unit) {
        if (id.isBlank()) {
            onDone("Không tìm thấy mã nhật ký")
            return
        }
        ref().child(id).removeValue().addOnCompleteListener {
            onDone(if (it.isSuccessful) null else (it.exception?.message ?: "Lỗi xóa nhật ký"))
        }
    }
}