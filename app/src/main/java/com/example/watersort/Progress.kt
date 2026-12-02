package com.example.watersort

import android.content.Context

/** حفظ التقدم محلياً (المستويات المفتوحة وأفضل نتيجة لكل مستوى). */
class Progress(context: Context) {
    private val prefs = context.getSharedPreferences("watersort", Context.MODE_PRIVATE)

    var unlocked: Int
        get() = prefs.getInt("unlocked", 1)
        set(value) {
            prefs.edit().putInt("unlocked", value).apply()
        }

    fun best(level: Int): Int = prefs.getInt("best_$level", 0)

    fun saveBest(level: Int, moves: Int) {
        val b = best(level)
        if (b == 0 || moves < b) prefs.edit().putInt("best_$level", moves).apply()
    }
}
