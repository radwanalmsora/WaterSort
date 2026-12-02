package com.example.watersort

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp as lerpOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform

data class PourAnim(val from: Int, val to: Int, val count: Int, val color: Int)

/** توزيع الأنابيب على الشاشة. الأبعاد كلها نسبة إلى عرض الأنبوب w. */
class BoardLayout(
    val w: Float,
    val h: Float,
    val segH: Float,
    private val centers: List<Offset>
) {
    fun center(i: Int): Offset = centers[i]
    val nw: Float get() = w * 0.28f // نصف عرض العنق

    companion object {
        private val HF = 0.7f * CAPACITY + 0.8f // ارتفاع القارورة بالنسبة للعرض
        private const val GAP = 0.8f
        private const val TOP = 1.0f            // مساحة فوق الصف الأول لحركة الميلان

        fun compute(width: Float, height: Float, n: Int): BoardLayout {
            val count = maxOf(n, 1)
            val cols = if (count <= 4) count else (count + 1) / 2
            val rows = (count + cols - 1) / cols
            val cellW = width / cols
            val unitsH = rows * HF + (rows - 1) * GAP + TOP
            val w = maxOf(1f, minOf(cellW * 0.62f, height / unitsH))
            val h = w * HF
            val blockH = w * unitsH
            val top0 = (height - blockH) / 2f + w * TOP
            val centers = List(n) { i ->
                val r = i / cols
                val c = i % cols
                val inRow = minOf(cols, n - r * cols)
                val x = (width - inRow * cellW) / 2f + (c + 0.5f) * cellW
                val y = top0 + r * (h + w * GAP) + h / 2f
                Offset(x, y)
            }
            return BoardLayout(w, h, w * 0.7f, centers)
        }
    }
}

private fun tubePath(w: Float, h: Float, closed: Boolean): Path = Path().apply {
    val nw = w * 0.28f
    val top = -h / 2f
    val ny = top + 0.3f * w
    val sy = top + 0.8f * w
    val r = w * 0.3f
    moveTo(-nw, top)
    lineTo(-nw, ny)
    cubicTo(-nw, ny + 0.25f * w, -w / 2f, sy - 0.25f * w, -w / 2f, sy)
    lineTo(-w / 2f, h / 2f - r)
    quadraticBezierTo(-w / 2f, h / 2f, -w / 2f + r, h / 2f)
    lineTo(w / 2f - r, h / 2f)
    quadraticBezierTo(w / 2f, h / 2f, w / 2f, h / 2f - r)
    lineTo(w / 2f, sy)
    cubicTo(w / 2f, sy - 0.25f * w, nw, ny + 0.25f * w, nw, ny)
    lineTo(nw, top)
    if (closed) close()
}

/**
 * يرسم أنبوباً زجاجياً شفافاً بحواف دائرية وطبقات السائل داخله.
 * [layers] من الأسفل للأعلى: (رقم اللون، الحجم بوحدات الطبقة 0..1).
 * عند الميلان يبقى سطح السائل أفقياً دائماً.
 */
fun DrawScope.drawTube(
    center: Offset,
    angle: Float,
    lay: BoardLayout,
    layers: List<Pair<Int, Float>>,
    highlight: Boolean,
    complete: Boolean
) {
    val w = lay.w
    val h = lay.h
    val segH = lay.segH

    if (angle == 0f) {
        drawOval(
            color = Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(center.x - w * 0.6f, center.y + h / 2f - w * 0.12f),
            size = Size(w * 1.2f, w * 0.28f)
        )
    }

    withTransform({
        translate(center.x, center.y)
        rotate(angle, Offset.Zero)
    }) {
        val nw = lay.nw
        val closedPath = tubePath(w, h, true)
        drawPath(closedPath, Color(0xFF8FB8FF).copy(alpha = 0.10f))

        clipPath(closedPath) {
            val big = h * 3f
            // نحسب حدود كل طبقة ثم نرسم من الأعلى إلى الأسفل
            // حتى تغطي كل طبقة سفلية ما تحتها فقط وتبقى الطبقات العلوية ظاهرة
            var cum = 0f
            val items = ArrayList<Pair<Int, Float>>()
            for ((c, v) in layers) {
                if (v <= 0f) continue
                cum += v
                items.add(c to (h / 2f - cum * segH))
            }
            for (k in items.indices.reversed()) {
                val c = items[k].first
                val yb = items[k].second
                rotate(-angle, Offset(0f, yb)) {
                    drawRect(
                        color = LIQUID_COLORS[c],
                        topLeft = Offset(-big, yb),
                        size = Size(big * 2f, big)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.18f),
                        topLeft = Offset(-big, yb),
                        size = Size(big * 2f, segH * 0.14f)
                    )
                }
            }
            // لمعة أسطوانية: فاتحة يساراً وغامقة يميناً
            drawRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(-w * 0.38f, -h / 2f),
                size = Size(w * 0.12f, h)
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.12f),
                topLeft = Offset(w * 0.25f, -h / 2f),
                size = Size(w * 0.25f, h)
            )
        }

        drawPath(
            path = tubePath(w, h, false),
            color = if (highlight) Color(0xFFFFEB3B) else Color(0xFF7FB0FF).copy(alpha = 0.85f),
            style = Stroke(width = w * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // حافة الفوهة
        drawRoundRect(
            color = Color(0xFF4A78C2),
            topLeft = Offset(-nw * 1.2f, -h / 2f - w * 0.03f),
            size = Size(nw * 2.4f, w * 0.1f),
            cornerRadius = CornerRadius(w * 0.05f)
        )
        if (complete) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(-nw * 1.1f, -h / 2f - w * 0.16f),
                size = Size(nw * 2.2f, w * 0.2f),
                cornerRadius = CornerRadius(w * 0.08f)
            )
        }
    }
}

/**
 * مشهد الصب كاملاً. t من 0 إلى 1:
 *  0 - 0.28  : الأنبوب يرتفع ويميل فوق الأنبوب الهدف
 *  0.28 - 0.8: ينسكب السائل (ينقص من المصدر ويزيد في الهدف تدريجياً)
 *  0.8 - 1   : يعود الأنبوب لمكانه
 */
fun DrawScope.drawPour(lay: BoardLayout, tubes: List<List<Int>>, p: PourAnim, t: Float) {
    val src = tubes[p.from]
    val dst = tubes[p.to]
    val a0 = lay.center(p.from)
    val tc = lay.center(p.to)
    val start = Offset(a0.x, a0.y - lay.segH * 0.6f)
    val s = if (a0.x <= tc.x) 1f else -1f

    val phaseA = 0.28f
    val phaseB = 0.80f
    val pourP = ((t - phaseA) / (phaseB - phaseA)).coerceIn(0f, 1f)
    val baseAngle = 62f * s
    val endAngle = baseAngle + 14f * s

    // نقطة حافة الأنبوب المائل (التي ينسكب منها السائل) ثابتة فوق الهدف
    val lip = Offset(tc.x - s * lay.w * 0.2f, tc.y - lay.h / 2f - lay.w * 0.45f)

    fun centerFor(angle: Float): Offset {
        val rad = Math.toRadians(angle.toDouble())
        val cs = Math.cos(rad).toFloat()
        val sn = Math.sin(rad).toFloat()
        val lx = s * lay.nw
        val ly = -lay.h / 2f
        val rx = lx * cs - ly * sn
        val ry = lx * sn + ly * cs
        return Offset(lip.x - rx, lip.y - ry)
    }

    val angle: Float
    val center: Offset
    when {
        t < phaseA -> {
            val k = FastOutSlowInEasing.transform((t / phaseA).coerceIn(0f, 1f))
            angle = baseAngle * k
            center = lerpOffset(start, centerFor(baseAngle), k)
        }
        t < phaseB -> {
            angle = baseAngle + 14f * s * pourP
            center = centerFor(angle)
        }
        else -> {
            val k = FastOutSlowInEasing.transform(((t - phaseB) / (1f - phaseB)).coerceIn(0f, 1f))
            angle = endAngle * (1f - k)
            center = lerpOffset(centerFor(endAngle), a0, k)
        }
    }

    // تغيير ارتفاع السائل تدريجياً
    val remaining = p.count * (1f - pourP)
    val srcLayers = src.mapIndexed { idx, c ->
        val k = idx - (src.size - p.count)
        c to (if (k < 0) 1f else (remaining - k).coerceIn(0f, 1f))
    }
    val poured = p.count * pourP
    val dstLayers = dst.map { c -> c to 1f } +
        List(p.count) { k -> p.color to (poured - k).coerceIn(0f, 1f) }

    drawTube(tc, 0f, lay, dstLayers, false, false)

    // خيط السائل
    if (t >= phaseA && t < phaseB) {
        val surfaceY = tc.y + lay.h / 2f - (dst.size + poured) * lay.segH
        val end = Offset(tc.x, surfaceY)
        val grow = (pourP / 0.12f).coerceIn(0f, 1f)
        val tail = ((pourP - 0.88f) / 0.12f).coerceIn(0f, 1f)
        val s0 = lerpOffset(lip, end, tail)
        val e0 = lerpOffset(lip, end, grow)
        val path = Path().apply {
            moveTo(s0.x, s0.y)
            quadraticBezierTo(e0.x, s0.y + (e0.y - s0.y) * 0.35f, e0.x, e0.y)
        }
        drawPath(
            path = path,
            color = LIQUID_COLORS[p.color],
            style = Stroke(width = lay.w * 0.15f, cap = StrokeCap.Round)
        )
        if (grow >= 1f && tail == 0f) {
            for (k in 0..2) {
                val ph = t * 40f + k * 2.1f
                drawCircle(
                    color = LIQUID_COLORS[p.color],
                    radius = lay.w * 0.035f,
                    center = Offset(
                        end.x + (k - 1) * lay.w * 0.14f,
                        end.y - lay.w * (0.08f + 0.06f * (Math.sin(ph.toDouble()).toFloat() + 1f))
                    )
                )
            }
        }
    }

    drawTube(center, angle, lay, srcLayers, false, false)
}
