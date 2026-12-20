package com.rephus.app.core

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** The colors a task can wear. Stored by lower-case name; unknown or empty means red. */
enum class TaskColor(val color: Color) {
    RED(Color(0xFFE0443E)), ORANGE(Color(0xFFF08A3C)), GREEN(Color(0xFF2FB36F)),
    BLUE(Color(0xFF4A90E2)), PURPLE(Color(0xFF9B6BE0));

    val key get() = name.lowercase()
}

fun taskColor(key: String): TaskColor = TaskColor.entries.firstOrNull { it.key == key } ?: TaskColor.RED

/** Small drawn icons for tasks, so no icon library is needed. Stored by lower-case name. */
enum class TaskIcon {
    STAR, CLOCK, CHECK, FLAG, SUN, MOON, HEART, BOOK, HOME, WORK, BOLT, DROP;

    val key get() = name.lowercase()
}

fun taskIcon(key: String): TaskIcon? = TaskIcon.entries.firstOrNull { it.key == key }

/** The icon of a task inside a soft circle of its color. */
@Composable
fun TaskBadge(icon: TaskIcon, color: TaskColor, size: Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(color.color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * 0.55f)) { drawTaskIcon(icon, color.color) }
    }
}

private fun DrawScope.drawTaskIcon(icon: TaskIcon, c: Color) {
    val w = size.width
    val line = Stroke(width = w * 0.1f, cap = StrokeCap.Round)
    fun p(x: Float, y: Float) = Offset(x * w, y * w)
    when (icon) {
        TaskIcon.STAR -> drawPath(Path().apply {
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) 0.46f else 0.2f
                val a = Math.PI / 5 * i - Math.PI / 2
                val x = (0.5f + r * cos(a)).toFloat() * w
                val y = (0.52f + r * sin(a)).toFloat() * w
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }, c)
        TaskIcon.CLOCK -> {
            drawCircle(c, w * 0.42f, style = line)
            drawLine(c, p(0.5f, 0.28f), p(0.5f, 0.5f), line.width, StrokeCap.Round)
            drawLine(c, p(0.5f, 0.5f), p(0.66f, 0.6f), line.width, StrokeCap.Round)
        }
        TaskIcon.CHECK -> {
            drawLine(c, p(0.15f, 0.55f), p(0.4f, 0.78f), line.width * 1.3f, StrokeCap.Round)
            drawLine(c, p(0.4f, 0.78f), p(0.85f, 0.24f), line.width * 1.3f, StrokeCap.Round)
        }
        TaskIcon.FLAG -> {
            drawLine(c, p(0.22f, 0.12f), p(0.22f, 0.9f), line.width, StrokeCap.Round)
            drawPath(Path().apply { moveTo(w * 0.22f, w * 0.14f); lineTo(w * 0.85f, w * 0.3f); lineTo(w * 0.22f, w * 0.5f); close() }, c)
        }
        TaskIcon.SUN -> {
            drawCircle(c, w * 0.18f)
            for (i in 0 until 8) {
                val a = Math.PI / 4 * i
                drawLine(
                    c, p(0.5f + 0.3f * cos(a).toFloat(), 0.5f + 0.3f * sin(a).toFloat()),
                    p(0.5f + 0.44f * cos(a).toFloat(), 0.5f + 0.44f * sin(a).toFloat()), line.width, StrokeCap.Round,
                )
            }
        }
        TaskIcon.MOON -> {
            val a = Path().apply { addOval(androidx.compose.ui.geometry.Rect(p(0.12f, 0.12f), Size(w * 0.76f, w * 0.76f))) }
            val b = Path().apply { addOval(androidx.compose.ui.geometry.Rect(p(0.36f, 0.04f), Size(w * 0.7f, w * 0.7f))) }
            drawPath(Path.combine(PathOperation.Difference, a, b), c)
        }
        TaskIcon.HEART -> drawPath(Path().apply {
            moveTo(w * 0.5f, w * 0.86f)
            cubicTo(w * 0.04f, w * 0.55f, w * 0.14f, w * 0.14f, w * 0.5f, w * 0.34f)
            cubicTo(w * 0.86f, w * 0.14f, w * 0.96f, w * 0.55f, w * 0.5f, w * 0.86f)
            close()
        }, c)
        TaskIcon.BOOK -> {
            drawRoundRect(c, p(0.14f, 0.2f), Size(w * 0.72f, w * 0.6f), CornerRadius(w * 0.06f), style = line)
            drawLine(c, p(0.5f, 0.2f), p(0.5f, 0.8f), line.width, StrokeCap.Round)
        }
        TaskIcon.HOME -> {
            drawPath(Path().apply { moveTo(w * 0.1f, w * 0.48f); lineTo(w * 0.5f, w * 0.12f); lineTo(w * 0.9f, w * 0.48f); close() }, c)
            drawRoundRect(c, p(0.22f, 0.5f), Size(w * 0.56f, w * 0.38f), CornerRadius(w * 0.04f))
        }
        TaskIcon.WORK -> {
            drawRoundRect(c, p(0.1f, 0.3f), Size(w * 0.8f, w * 0.56f), CornerRadius(w * 0.08f), style = line)
            drawRoundRect(c, p(0.36f, 0.12f), Size(w * 0.28f, w * 0.18f), CornerRadius(w * 0.04f), style = line)
        }
        TaskIcon.BOLT -> drawPath(Path().apply {
            moveTo(w * 0.56f, w * 0.06f); lineTo(w * 0.24f, w * 0.56f); lineTo(w * 0.47f, w * 0.56f)
            lineTo(w * 0.4f, w * 0.94f); lineTo(w * 0.76f, w * 0.4f); lineTo(w * 0.53f, w * 0.4f); close()
        }, c)
        TaskIcon.DROP -> drawPath(Path().apply {
            moveTo(w * 0.5f, w * 0.08f)
            cubicTo(w * 0.92f, w * 0.55f, w * 0.82f, w * 0.92f, w * 0.5f, w * 0.92f)
            cubicTo(w * 0.18f, w * 0.92f, w * 0.08f, w * 0.55f, w * 0.5f, w * 0.08f)
            close()
        }, c)
    }
}
