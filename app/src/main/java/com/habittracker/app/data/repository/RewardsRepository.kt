package com.habittracker.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.habittracker.app.BuildConfig

/** Những gì màn Phần thưởng cần đọc từ users/{uid}. xp có thể null nếu chưa ai lưu. */
class UserLook(val name: String, val level: Int, val xp: Int?, val frame: Int, val nameColor: Int)

object RewardsRepository {

    private fun root() = FirebaseDatabase.getInstance(BuildConfig.DB_URL).reference

    fun load(uid: String, onResult: (UserLook) -> Unit, onError: (String) -> Unit) {
        root().child("users").child(uid).get()
            .addOnSuccessListener { s ->
                // Thiếu hoặc lạ thì dùng mặc định, màn hình không văng
                val name = s.child("name").getValue(String::class.java) ?: ""
                val level = s.child("level").getValue(Int::class.javaObjectType) ?: 1
                val xp = s.child("xp").getValue(Int::class.javaObjectType)
                val frame = s.child("frame").getValue(Int::class.javaObjectType) ?: 0
                val color = s.child("nameColor").getValue(Int::class.javaObjectType) ?: 0
                onResult(UserLook(name, level, xp, frame, color))
            }
            .addOnFailureListener { onError("Không tải được hồ sơ, kiểm tra kết nối mạng") }
    }

    /**
     * Ghi MỘT lần (updateChildren) vào hồ sơ và vào nút thành viên của mình ở mọi thử thách đang tham gia.
     * onDone(null) = thành công, onDone("...") = lời báo lỗi để hiện Snackbar.
     */
    fun save(frame: Int, nameColor: Int, level: Int, onDone: (String?) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            onDone("Bạn cần đăng nhập để lưu lựa chọn")
            return
        }
        val db = root()
        // Bước 1: lấy các thử thách mình đang tham gia (TV5 ghi ở userChallenges/{uid}/{challengeId})
        db.child("userChallenges").child(uid).get()
            .addOnSuccessListener { snap ->
                val up = HashMap<String, Any>()
                up["users/$uid/frame"] = frame
                up["users/$uid/nameColor"] = nameColor
                up["users/$uid/level"] = level
                for (c in snap.children) {
                    val cid = c.key ?: continue
                    up["challenges/$cid/members/$uid/frame"] = frame
                    up["challenges/$cid/members/$uid/nameColor"] = nameColor
                    up["challenges/$cid/members/$uid/level"] = level
                }
                // Bước 2: ghi tất cả trong một lệnh
                db.updateChildren(up).addOnCompleteListener { t ->
                    onDone(if (t.isSuccessful) null else "Không lưu được, kiểm tra kết nối mạng rồi bấm lại")
                }
            }
            .addOnFailureListener { onDone("Không lưu được, kiểm tra kết nối mạng rồi bấm lại") }
    }
}