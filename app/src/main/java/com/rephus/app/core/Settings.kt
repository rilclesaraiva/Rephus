package com.rephus.app.core

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** Fixed color families for the icon circles: they do not follow the theme, so categories stay apart. */
enum class Accent(val light: Color, val onLight: Color, val dark: Color, val onDark: Color) {
    PURPLE(Color(0xFFE8DEF8), Color(0xFF21005D), Color(0xFF3F2A73), Color(0xFFD0BCFF)),
    ORANGE(Color(0xFFFFE0B2), Color(0xFF3E2700), Color(0xFF5A3A00), Color(0xFFFFCC80)),
    GREEN(Color(0xFFC4EED0), Color(0xFF072711), Color(0xFF1E4D2B), Color(0xFF9FD8AE)),
    BLUE(Color(0xFFD3E3FD), Color(0xFF041E49), Color(0xFF1F3A5F), Color(0xFFA8C7FA)),
    TEAL(Color(0xFFBFF0EA), Color(0xFF00201E), Color(0xFF124A46), Color(0xFF8FDDD5)),
    PINK(Color(0xFFFFD8E4), Color(0xFF3E001D), Color(0xFF5E1A38), Color(0xFFFFB1C8)),
    RED(Color(0xFFFFDAD6), Color(0xFF410002), Color(0xFF5C1A17), Color(0xFFFFB4AB)),
}

/** Small drawn icons, so the app needs no icon library. */
enum class Glyph { THEME, BELL, DROP, DOTS, GEAR, INFO, SPARK, PERSON, CODE, NEWS, BUG, SHIELD, DOC, HEART }

@Composable
private fun GlyphIcon(glyph: Glyph, color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val line = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
        when (glyph) {
            Glyph.THEME -> {
                drawCircle(color, w * 0.38f, style = line)
                drawArc(color, -90f, 180f, true, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f))
            }
            Glyph.BELL -> {
                val bell = Path().apply {
                    moveTo(w * 0.22f, h * 0.72f)
                    lineTo(w * 0.22f, h * 0.5f)
                    arcTo(androidx.compose.ui.geometry.Rect(w * 0.22f, h * 0.14f, w * 0.78f, h * 0.7f), 180f, 180f, false)
                    lineTo(w * 0.78f, h * 0.72f)
                    close()
                }
                drawPath(bell, color)
                drawCircle(color, w * 0.08f, Offset(w * 0.5f, h * 0.84f))
            }
            Glyph.DROP -> {
                val drop = Path().apply {
                    moveTo(w * 0.5f, h * 0.1f)
                    cubicTo(w * 0.95f, h * 0.55f, w * 0.8f, h * 0.9f, w * 0.5f, h * 0.9f)
                    cubicTo(w * 0.2f, h * 0.9f, w * 0.05f, h * 0.55f, w * 0.5f, h * 0.1f)
                    close()
                }
                drawPath(drop, color)
            }
            Glyph.DOTS -> {
                drawCircle(color, w * 0.12f, Offset(w * 0.5f, h * 0.25f))
                drawCircle(color, w * 0.12f, Offset(w * 0.25f, h * 0.7f))
                drawCircle(color, w * 0.12f, Offset(w * 0.75f, h * 0.7f))
            }
            Glyph.GEAR -> {
                drawCircle(color, w * 0.2f, style = line)
                for (i in 0 until 8) {
                    val a = Math.PI / 4 * i
                    drawLine(
                        color,
                        Offset(w / 2 + (w * 0.3f * cos(a)).toFloat(), h / 2 + (h * 0.3f * sin(a)).toFloat()),
                        Offset(w / 2 + (w * 0.42f * cos(a)).toFloat(), h / 2 + (h * 0.42f * sin(a)).toFloat()),
                        2.dp.toPx(), StrokeCap.Round,
                    )
                }
            }
            Glyph.SPARK -> {
                val star = Path().apply {
                    moveTo(w * 0.5f, h * 0.06f)
                    quadraticTo(w * 0.56f, h * 0.44f, w * 0.94f, h * 0.5f)
                    quadraticTo(w * 0.56f, h * 0.56f, w * 0.5f, h * 0.94f)
                    quadraticTo(w * 0.44f, h * 0.56f, w * 0.06f, h * 0.5f)
                    quadraticTo(w * 0.44f, h * 0.44f, w * 0.5f, h * 0.06f)
                    close()
                }
                drawPath(star, color)
            }
            Glyph.PERSON -> {
                drawCircle(color, w * 0.18f, Offset(w * 0.5f, h * 0.3f))
                drawArc(color, 180f, 180f, true, Offset(w * 0.16f, h * 0.55f), Size(w * 0.68f, h * 0.7f))
            }
            Glyph.CODE -> {
                drawLine(color, Offset(w * 0.35f, h * 0.25f), Offset(w * 0.12f, h * 0.5f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(color, Offset(w * 0.12f, h * 0.5f), Offset(w * 0.35f, h * 0.75f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(color, Offset(w * 0.65f, h * 0.25f), Offset(w * 0.88f, h * 0.5f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(color, Offset(w * 0.88f, h * 0.5f), Offset(w * 0.65f, h * 0.75f), 2.dp.toPx(), StrokeCap.Round)
            }
            Glyph.NEWS -> {
                drawRoundRect(color, Offset(w * 0.16f, h * 0.14f), Size(w * 0.68f, h * 0.72f), androidx.compose.ui.geometry.CornerRadius(w * 0.08f), style = line)
                drawLine(color, Offset(w * 0.3f, h * 0.38f), Offset(w * 0.7f, h * 0.38f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(color, Offset(w * 0.3f, h * 0.58f), Offset(w * 0.6f, h * 0.58f), 2.dp.toPx(), StrokeCap.Round)
            }
            Glyph.BUG -> {
                drawOval(color, Offset(w * 0.28f, h * 0.3f), Size(w * 0.44f, h * 0.56f))
                drawCircle(color, w * 0.13f, Offset(w * 0.5f, h * 0.22f))
                drawLine(color, Offset(w * 0.12f, h * 0.45f), Offset(w * 0.3f, h * 0.5f), 2.dp.toPx(), StrokeCap.Round)
                drawLine(color, Offset(w * 0.88f, h * 0.45f), Offset(w * 0.7f, h * 0.5f), 2.dp.toPx(), StrokeCap.Round)
            }
            Glyph.SHIELD -> {
                val shield = Path().apply {
                    moveTo(w * 0.5f, h * 0.08f)
                    lineTo(w * 0.86f, h * 0.22f)
                    lineTo(w * 0.86f, h * 0.5f)
                    quadraticTo(w * 0.86f, h * 0.8f, w * 0.5f, h * 0.94f)
                    quadraticTo(w * 0.14f, h * 0.8f, w * 0.14f, h * 0.5f)
                    lineTo(w * 0.14f, h * 0.22f)
                    close()
                }
                drawPath(shield, color)
            }
            Glyph.DOC -> {
                drawRoundRect(color, Offset(w * 0.2f, h * 0.1f), Size(w * 0.6f, h * 0.8f), androidx.compose.ui.geometry.CornerRadius(w * 0.08f))
            }
            Glyph.HEART -> {
                val heart = Path().apply {
                    moveTo(w * 0.5f, h * 0.88f)
                    cubicTo(w * 0.02f, h * 0.5f, w * 0.2f, h * 0.1f, w * 0.5f, h * 0.34f)
                    cubicTo(w * 0.8f, h * 0.1f, w * 0.98f, h * 0.5f, w * 0.5f, h * 0.88f)
                    close()
                }
                drawPath(heart, color)
            }
            Glyph.INFO -> {
                drawCircle(color, w * 0.07f, Offset(w * 0.5f, h * 0.24f))
                drawLine(color, Offset(w * 0.5f, h * 0.42f), Offset(w * 0.5f, h * 0.82f), 2.5.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

/** A titled group of rows in one rounded block, rows separated by a thin gap. */
@Composable
fun SettingsSection(title: String?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )
        }
        Column(Modifier.clip(RoundedCornerShape(20.dp)), Arrangement.spacedBy(2.dp), content = content)
    }
}

/** One setting: optional icon circle, title, description and something on the right (a switch, an arrow). */
@Composable
fun SettingsItem(
    title: String,
    subtitle: String? = null,
    glyph: Glyph? = null,
    accent: Accent = Accent.BLUE,
    enabled: Boolean = true,
    danger: Boolean = false,
    chevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    image: androidx.compose.ui.graphics.ImageBitmap? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val alpha = if (enabled) 1f else 0.38f
    val click = if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().then(click)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (image != null) {
                androidx.compose.foundation.Image(
                    image, null, Modifier.size(44.dp).clip(CircleShape),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
                Spacer(Modifier.width(16.dp))
            } else if (glyph != null) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(if (dark) accent.dark else accent.light),
                    contentAlignment = Alignment.Center,
                ) { GlyphIcon(glyph, if (dark) accent.onDark else accent.onLight) }
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = (if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface).copy(alpha = alpha),
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            } else if (chevron) {
                val arrow = MaterialTheme.colorScheme.onSurfaceVariant
                Canvas(Modifier.size(20.dp)) {
                    val stroke = 2.dp.toPx()
                    drawLine(arrow, Offset(size.width * 0.38f, size.height * 0.25f), Offset(size.width * 0.65f, size.height * 0.5f), stroke, StrokeCap.Round)
                    drawLine(arrow, Offset(size.width * 0.65f, size.height * 0.5f), Offset(size.width * 0.38f, size.height * 0.75f), stroke, StrokeCap.Round)
                }
            }
        }
    }
}

/** One choice inside a [SettingsPanel]: a label and a radio button. */
@Composable
fun PanelChoice(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(vertical = 4.dp),
        Arrangement.SpaceBetween,
        Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        RadioButton(selected, onClick = onSelect)
    }
}

/** A collapsible setting (see [CollapsePanel]) drawn as one of the section's blocks. */
@Composable
fun SettingsPanel(title: String, summary: String?, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(Modifier.padding(horizontal = 16.dp)) { CollapsePanel(title, summary, content) }
    }
}
