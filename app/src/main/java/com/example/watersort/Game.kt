package com.example.watersort

import androidx.compose.ui.graphics.Color

const val CAPACITY = 4

val LIQUID_COLORS = listOf(
    Color(0xFFE53935), // 0 أحمر
    Color(0xFFFB8C00), // 1 برتقالي
    Color(0xFFFDD835), // 2 أصفر
    Color(0xFF43A047), // 3 أخضر
    Color(0xFF00BCD4), // 4 سماوي
    Color(0xFF1E88E5), // 5 أزرق
    Color(0xFF8E24AA), // 6 بنفسجي
    Color(0xFFFF80AB), // 7 وردي
    Color(0xFF8D6E63), // 8 بني
    Color(0xFFECEFF1), // 9 رمادي فاتح
)

val LEVEL_NAMES = listOf("سهل", "متوسط", "صعب")

// كل أنبوب مرتب من الأسفل إلى الأعلى. تم التحقق من أن كل مستوى قابل للحل.
val LEVELS: List<List<List<Int>>> = listOf(
    // المستوى 1: 3 ألوان
    listOf(
        listOf(1, 2, 0, 2),
        listOf(1, 1, 0, 2),
        listOf(1, 0, 2, 0),
        listOf(),
        listOf()
    ),
    // المستوى 2: 5 ألوان
    listOf(
        listOf(1, 1, 4, 2),
        listOf(4, 3, 3, 0),
        listOf(0, 2, 3, 1),
        listOf(2, 3, 4, 1),
        listOf(2, 4, 0, 0),
        listOf(),
        listOf()
    ),
    // المستوى 3: 8 ألوان
    listOf(
        listOf(2, 6, 3, 2),
        listOf(7, 0, 1, 0),
        listOf(5, 5, 3, 3),
        listOf(5, 4, 6, 1),
        listOf(1, 7, 2, 6),
        listOf(0, 6, 0, 7),
        listOf(5, 7, 4, 2),
        listOf(1, 4, 4, 3),
        listOf(),
        listOf()
    ),
)

/** عدد الوحدات المتتالية من نفس اللون في أعلى الأنبوب. */
fun topRun(tube: List<Int>): Int {
    if (tube.isEmpty()) return 0
    val c = tube.last()
    var n = 0
    for (i in tube.indices.reversed()) {
        if (tube[i] == c) n++ else break
    }
    return n
}

/** الكمية التي يمكن صبها من [from] إلى [to] (0 = غير ممكن). */
fun pourAmount(from: List<Int>, to: List<Int>): Int {
    if (from.isEmpty() || to.size >= CAPACITY) return 0
    if (to.isNotEmpty() && to.last() != from.last()) return 0
    return minOf(topRun(from), CAPACITY - to.size)
}

fun applyPour(tubes: List<List<Int>>, from: Int, to: Int): List<List<Int>> {
    val n = pourAmount(tubes[from], tubes[to])
    if (n == 0) return tubes
    val c = tubes[from].last()
    return tubes.mapIndexed { i, t ->
        when (i) {
            from -> t.dropLast(n)
            to -> t + List(n) { c }
            else -> t
        }
    }
}

fun isFull(tube: List<Int>): Boolean =
    tube.size == CAPACITY && tube.all { x -> x == tube[0] }

fun isSolved(tubes: List<List<Int>>): Boolean =
    tubes.all { t -> t.isEmpty() || isFull(t) }
