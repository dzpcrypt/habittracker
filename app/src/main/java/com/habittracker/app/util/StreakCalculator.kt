package com.habittracker.app.util

import java.time.LocalDate

object StreakCalculator {

    // Ngày d có nằm trong lịch lặp không? (1 = Thứ 2 ... 7 = Chủ nhật)
    private fun isDue(d: LocalDate, repeatDays: List<Int>): Boolean =
        repeatDays.contains(d.dayOfWeek.value)

    /** Chuỗi hiện tại: đếm lùi từ hôm nay. */
    fun current(done: Set<LocalDate>, repeatDays: List<Int>,
                today: LocalDate = LocalDate.now()): Int {
        var d = today
        // Hôm nay cần làm mà chưa tick: chưa tính là đứt, bắt đầu đếm từ hôm qua
        if (isDue(d, repeatDays) && !done.contains(d)) d = d.minusDays(1)

        var count = 0
        for (i in 0 until 366) {                 // giới hạn 366 ngày để không lặp vô hạn
            if (isDue(d, repeatDays)) {
                if (done.contains(d)) count++ else break   // cần làm mà không có: chuỗi dừng
            }                                              // ngày không cần làm: bỏ qua
            d = d.minusDays(1)
        }
        return count
    }

    /** Chuỗi dài nhất trong toàn bộ lịch sử. */
    fun longest(done: Set<LocalDate>, repeatDays: List<Int>,
                today: LocalDate = LocalDate.now()): Int {
        if (done.isEmpty()) return 0
        // Tìm ngày sớm nhất đã làm
        val start = done.reduce { a, b -> if (a.isBefore(b)) a else b }

        var d = start
        var run = 0
        var best = 0
        while (!d.isAfter(today)) {
            if (isDue(d, repeatDays)) {
                if (done.contains(d)) {
                    run++
                    if (run > best) best = run
                } else {
                    run = 0
                }
            }
            d = d.plusDays(1)
        }
        return best
    }

    /** Tỷ lệ trong N ngày gần nhất, chỉ tính ngày cần làm. Trả về (số đã làm, số cần làm). */
    fun rate(done: Set<LocalDate>, repeatDays: List<Int>, days: Int,
             today: LocalDate = LocalDate.now()): Pair<Int, Int> {
        var did = 0
        var need = 0
        for (i in 0 until days) {
            val d = today.minusDays(i.toLong())
            if (isDue(d, repeatDays)) {
                need++
                if (done.contains(d)) did++
            }
        }
        return Pair(did, need)
    }

    /** Các mốc huy hiệu đã đạt: 7, 14, 30 dựa trên longest. */
    fun badges(longest: Int): List<Int> = listOf(7, 14, 30).filter { longest >= it }

    /** Ngày chuỗi chạm mốc `goal` lần đầu. Trả null nếu chưa bao giờ đạt. */
    fun reachedDate(done: Set<LocalDate>, repeatDays: List<Int>, goal: Int,
                    today: LocalDate = LocalDate.now()): LocalDate? {
        if (done.isEmpty()) return null
        var d = done.reduce { a, b -> if (a.isBefore(b)) a else b }
        var run = 0
        while (!d.isAfter(today)) {
            if (isDue(d, repeatDays)) {
                if (done.contains(d)) {
                    run++
                    if (run == goal) return d          // lần đầu chạm mốc
                } else {
                    run = 0
                }
            }
            d = d.plusDays(1)
        }
        return null
    }
}