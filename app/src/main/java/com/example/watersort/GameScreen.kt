package com.example.watersort

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun GameScreen(
    levelIndex: Int,
    onBack: () -> Unit,
    onWin: (Int) -> Unit,
    onNext: () -> Unit
) {
    var tubes by remember { mutableStateOf(LEVELS[levelIndex]) }
    var moves by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }
    var pour by remember { mutableStateOf<PourAnim?>(null) }
    var won by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val history = remember { mutableStateListOf<List<List<Int>>>() }
    val progress = remember { Animatable(0f) }
    val lift = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // رفع الأنبوب المحدد
    LaunchedEffect(selected) {
        lift.snapTo(0f)
        if (selected >= 0) lift.animateTo(1f, tween(140))
    }

    fun restart() {
        tubes = LEVELS[levelIndex]
        moves = 0
        selected = -1
        history.clear()
        won = false
    }

    fun undo() {
        if (pour != null || won || history.isEmpty()) return
        tubes = history.removeAt(history.lastIndex)
        moves = maxOf(0, moves - 1)
        selected = -1
    }

    fun handleTap(offset: Offset) {
        if (pour != null || won) return
        val lay = BoardLayout.compute(
            canvasSize.width.toFloat(), canvasSize.height.toFloat(), tubes.size
        )
        val idx = tubes.indices.firstOrNull { i ->
            val c = lay.center(i)
            abs(offset.x - c.x) <= lay.w * 0.8f && abs(offset.y - c.y) <= lay.h * 0.6f
        } ?: return

        val sel = selected
        when {
            sel == -1 -> if (tubes[idx].isNotEmpty()) selected = idx
            sel == idx -> selected = -1
            pourAmount(tubes[sel], tubes[idx]) > 0 -> {
                val count = pourAmount(tubes[sel], tubes[idx])
                val anim = PourAnim(sel, idx, count, tubes[sel].last())
                selected = -1
                pour = anim
                scope.launch {
                    progress.snapTo(0f)
                    progress.animateTo(1f, tween(800 + 250 * count, easing = LinearEasing))
                    history.add(tubes)
                    tubes = applyPour(tubes, anim.from, anim.to)
                    moves++
                    pour = null
                    if (isSolved(tubes)) {
                        won = true
                        onWin(moves)
                    }
                }
            }
            else -> selected = if (tubes[idx].isNotEmpty()) idx else -1
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("القائمة", color = Color.White) }
            Spacer(Modifier.weight(1f))
            Text(
                "المستوى ${levelIndex + 1}",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.weight(1f))
            Text("الحركات: $moves", color = Color.White, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
        }

        Canvas(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged { canvasSize = it }
                .pointerInput(tubes, selected, pour, won, canvasSize) {
                    detectTapGestures { offset -> handleTap(offset) }
                }
        ) {
            val lay = BoardLayout.compute(size.width, size.height, tubes.size)
            val p = pour
            val t = progress.value

            tubes.forEachIndexed { i, tube ->
                if (p != null && (i == p.from || i == p.to)) return@forEachIndexed
                var c = lay.center(i)
                val isSel = i == selected
                if (isSel) c = Offset(c.x, c.y - lay.segH * 0.6f * lift.value)
                drawTube(c, 0f, lay, tube.map { x -> x to 1f }, isSel, isFull(tube))
            }
            if (p != null) drawPour(lay, tubes, p, t)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { undo() },
                enabled = history.isNotEmpty() && pour == null && !won,
                modifier = Modifier.weight(1f)
            ) { Text("تراجع") }
            Button(
                onClick = { if (pour == null) restart() },
                modifier = Modifier.weight(1f)
            ) { Text("إعادة") }
        }
    }

    if (won) {
        val hasNext = levelIndex + 1 < LEVELS.size
        AlertDialog(
            onDismissRequest = {},
            title = { Text("أحسنت! 🎉") },
            text = { Text("أنهيت المستوى ${levelIndex + 1} في $moves حركة") },
            confirmButton = {
                TextButton(onClick = onNext) {
                    Text(if (hasNext) "المستوى التالي" else "القائمة")
                }
            },
            dismissButton = {
                TextButton(onClick = { restart() }) { Text("إعادة المستوى") }
            }
        )
    }
}
