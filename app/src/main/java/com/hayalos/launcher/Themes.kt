package com.hayalos.launcher

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Her tema yalnızca renk değil; şekil, yüzey, saat ve dock biçimi de değiştirir. */
data class AppTheme(
    val id: String,
    val title: String,
    val tagline: String,
    val hues: Hues,
    val panelFill: Color,
    val border1: Color,
    val border2: Color,
    val corner: Dp,
    val cut: Boolean,
    val clockWeight: FontWeight,
    val dockPill: Boolean,
    val light: Boolean = false
) {
    fun shape(extra: Dp = 0.dp): Shape = if (cut) CutCornerShape(corner + extra) else RoundedCornerShape(corner + extra)
}

val Themes = listOf(
    AppTheme("cosmic", "COSMIC INFINITY", "Derin uzay, holografik kartlar",
        Hues("Cosmic", Color(0xFF31DDF3), Color(0xFF8654FF), Color(0xFF377BFF)),
        Color(0xAA0B1530), Color(0x8831DDF3), Color(0x888654FF), 22.dp, false, FontWeight.Bold, true),
    AppTheme("obsidian", "OBSIDIAN LUXURY", "OLED siyah, platin ve şampanya",
        Hues("Obsidian", Color(0xFFE6C98F), Color(0xFFDCE5F2), Color(0xFF8C7A55)),
        Color(0xEE0A0A0C), Color(0x66E6C98F), Color(0x22DCE5F2), 10.dp, false, FontWeight.ExtraLight, false),
    AppTheme("cyber", "CYBER DIMENSION", "Neon, ızgara, keskin geometri",
        Hues("Cyber", Color(0xFF2CF6FF), Color(0xFFB45CFF), Color(0xFF39FF88)),
        Color(0xCC061226), Color(0xAA2CF6FF), Color(0x66B45CFF), 12.dp, true, FontWeight.Medium, false),
    AppTheme("quantum", "QUANTUM GLASS", "Çok katmanlı buzlu cam",
        Hues("Quantum", Color(0xFF8CC8FF), Color(0xFFFFB27A), Color(0xFFB8A6FF)),
        Color(0x66101C38), Color(0x99FFFFFF), Color(0x33FFFFFF), 26.dp, false, FontWeight.SemiBold, true, true),
    AppTheme("nebula", "NEBULA", "Mor bulutsular ve gezegenler",
        Hues("Nebula", Color(0xFFFF6FD8), Color(0xFF8E6BFF), Color(0xFF4DA3FF)),
        Color(0xAA1A1040), Color(0x88FF6FD8), Color(0x668E6BFF), 24.dp, false, FontWeight.Bold, true)
)

val LocalTheme = compositionLocalOf { Themes[0] }
val LocalGlass = compositionLocalOf { 1f }
val LocalFocusGrow = compositionLocalOf { 1.05f }

/** Temaya ait cam yüzey. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    title: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    pad: Dp = 11.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val t = LocalTheme.current
    val g = LocalGlass.current
    val shape = t.shape()
    val fill = t.panelFill.copy(alpha = (t.panelFill.alpha * g).coerceIn(0.05f, 0.97f))
    Column(
        modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, Brush.linearGradient(listOf(t.border1, t.border2)), shape)
            .padding(pad)
    ) {
        if (title != null) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                if (actionText != null && onAction != null) {
                    FocusBox(Modifier, RoundedCornerShape(10.dp), onClick = onAction) { f ->
                        Text(actionText + " →", color = if (f) Ink.text else t.hues.a, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), maxLines = 1)
                    }
                }
            }
        }
        content()
    }
}

// ───────────────────────── Logo ─────────────────────────
@Composable
fun HLogo(size: Dp, modifier: Modifier = Modifier) {
    val h = LocalTheme.current.hues
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val br = Brush.linearGradient(listOf(h.a, h.b, h.c), Offset(0f, 0f), Offset(s, s))
        rotate(-16f, Offset(s / 2, s / 2)) {
            drawOval(h.b.copy(alpha = 0.75f), Offset(s * 0.02f, s * 0.22f), Size(s * 0.96f, s * 0.56f), style = Stroke(s * 0.035f))
            drawOval(h.a.copy(alpha = 0.45f), Offset(s * 0.08f, s * 0.28f), Size(s * 0.84f, s * 0.44f), style = Stroke(s * 0.018f))
        }
        val bar = s * 0.15f
        drawRoundRect(br, Offset(s * 0.24f, s * 0.17f), Size(bar, s * 0.66f), androidx.compose.ui.geometry.CornerRadius(s * 0.03f))
        drawRoundRect(br, Offset(s * 0.61f, s * 0.17f), Size(bar, s * 0.66f), androidx.compose.ui.geometry.CornerRadius(s * 0.03f))
        drawRoundRect(Brush.linearGradient(listOf(h.b, h.a), Offset(0f, 0f), Offset(s, 0f)), Offset(s * 0.36f, s * 0.44f), Size(s * 0.28f, s * 0.13f))
        drawCircle(Color.White.copy(alpha = 0.9f), s * 0.02f, Offset(s * 0.5f, s * 0.12f))
    }
}

// ───────────────────────── Gezegen çizimi ─────────────────────────
private fun DrawScope.planet(cx: Float, cy: Float, r: Float, c1: Color, c2: Color, ring: Boolean) {
    drawCircle(Brush.radialGradient(listOf(c1.copy(alpha = 0.35f), Color.Transparent), Offset(cx, cy), r * 1.6f), r * 1.6f, Offset(cx, cy))
    drawCircle(Brush.radialGradient(listOf(c1, c2, Color(0xFF05060F)), Offset(cx - r * 0.35f, cy - r * 0.35f), r * 1.5f), r, Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = 0.35f), r, Offset(cx, cy), style = Stroke(r * 0.015f))
    if (ring) {
        rotate(-18f, Offset(cx, cy)) {
            drawOval(c1.copy(alpha = 0.85f), Offset(cx - r * 1.7f, cy - r * 0.34f), Size(r * 3.4f, r * 0.68f), style = Stroke(r * 0.05f))
            drawOval(c2.copy(alpha = 0.5f), Offset(cx - r * 1.45f, cy - r * 0.27f), Size(r * 2.9f, r * 0.54f), style = Stroke(r * 0.03f))
        }
    }
}

private val starField: List<FloatArray> by lazy {
    val r = kotlin.random.Random(11)
    List(140) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat() * 1.7f, r.nextFloat() * 6.28f) }
}

private fun DrawScope.stars(t: Float, alpha: Float, tint: Color = Color.White) {
    starField.forEach { s ->
        val tw = 0.5f + 0.5f * sin(t * 3f + s[3])
        drawCircle(tint.copy(alpha = alpha * (0.25f + 0.75f * tw)), s[2] * 0.9f, Offset(s[0] * size.width, s[1] * size.height))
    }
}

private fun DrawScope.blob(c: Color, cx: Float, cy: Float, r: Float, a: Float) {
    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
}

/** Temaya özel canlı arka plan. */
@Composable
fun ThemeBackground(theme: AppTheme, animate: Boolean) {
    val inf = rememberInfiniteTransition(label = "themeBg")
    val tAnim = inf.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(70000, easing = LinearEasing)), label = "bgT")
    val h = theme.hues
    Canvas(Modifier.fillMaxSize()) {
        val t = if (animate) tAnim.value else 0.8f
        val w = size.width; val hh = size.height
        when (theme.id) {
            "obsidian" -> {
                drawRect(Color(0xFF030304))
                blob(h.a, w * 0.5f, -hh * 0.1f, w * 0.7f, 0.10f)
                blob(h.c, w * (0.8f + 0.03f * sin(t)), hh * 1.05f, w * 0.5f, 0.07f)
                drawLine(h.a.copy(alpha = 0.25f), Offset(w * 0.1f, hh * 0.16f), Offset(w * 0.9f, hh * 0.16f), 1f)
            }
            "cyber" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF040918), Color(0xFF0A0F2B), Color(0xFF050818))))
                blob(h.a, w * (0.2f + 0.1f * cos(t)), hh * 0.25f, w * 0.5f, 0.22f)
                blob(h.b, w * (0.85f + 0.05f * sin(t)), hh * 0.3f, w * 0.45f, 0.22f)
                blob(h.c, w * 0.5f, hh * 1.0f, w * 0.55f, 0.16f)
                val gc = h.a.copy(alpha = 0.07f)
                for (i in 0..24) drawLine(gc, Offset(w * i / 24f, 0f), Offset(w * i / 24f, hh), 1f)
                for (i in 0..14) drawLine(gc, Offset(0f, hh * i / 14f), Offset(w, hh * i / 14f), 1f)
                val sy = hh * (0.5f + 0.5f * sin(t * 2f))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, h.a.copy(alpha = 0.06f), Color.Transparent), sy - 40f, sy + 40f), Offset(0f, sy - 40f), Size(w, 80f))
            }
            "quantum" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1E3F8A), Color(0xFF5E86C9), Color(0xFFF2B27F), Color(0xFFE88A64)), 0f, hh * 0.72f))
                val sx = w * 0.55f; val sy = hh * 0.40f
                blob(Color(0xFFFFE2B0), sx, sy, w * 0.35f, 0.65f)
                drawCircle(Color(0xFFFFF4DA), w * 0.012f, Offset(sx, sy))
                blob(Color.White, w * (0.3f + 0.05f * sin(t)), hh * 0.2f, w * 0.3f, 0.10f)
                val back = Path().apply {
                    moveTo(0f, hh * 0.66f); lineTo(w * 0.16f, hh * 0.52f); lineTo(w * 0.28f, hh * 0.60f)
                    lineTo(w * 0.50f, hh * 0.34f); lineTo(w * 0.62f, hh * 0.50f); lineTo(w * 0.80f, hh * 0.40f)
                    lineTo(w, hh * 0.60f); lineTo(w, hh * 0.72f); lineTo(0f, hh * 0.72f); close()
                }
                drawPath(back, Brush.verticalGradient(listOf(Color(0xFF8C9CC8), Color(0xFF3D4A7A)), hh * 0.34f, hh * 0.72f))
                drawRect(Brush.verticalGradient(listOf(Color(0xFFE8A27A), Color(0xFF3A4A7C)), hh * 0.72f, hh), Offset(0f, hh * 0.72f), Size(w, hh * 0.28f))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA050A1A)), hh * 0.4f, hh), Offset(0f, hh * 0.4f), Size(w, hh * 0.6f))
            }
            "nebula" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0720), Color(0xFF1B0F44), Color(0xFF0A0A22))))
                blob(h.a, w * (0.18f + 0.08f * cos(t)), hh * 0.30f, w * 0.5f, 0.30f)
                blob(h.b, w * (0.60f + 0.10f * sin(t)), hh * 0.15f, w * 0.55f, 0.32f)
                blob(h.c, w * (0.90f + 0.04f * cos(t)), hh * 0.65f, w * 0.45f, 0.26f)
                stars(t, 0.8f)
                planet(w * 0.93f, hh * 0.98f, hh * 0.32f, Color(0xFFB07BFF), Color(0xFF3A2A8A), false)
            }
            else -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF040716), Color(0xFF0A1230), Color(0xFF080C20))))
                blob(h.a, w * (0.22f + 0.10f * cos(t)), hh * 0.28f, w * 0.5f, 0.22f)
                blob(h.b, w * (0.70f + 0.08f * sin(t)), hh * 0.30f, w * 0.5f, 0.28f)
                blob(h.c, w * 0.45f, hh * 1.0f, w * 0.6f, 0.20f)
                stars(t, 0.9f)
                planet(w * 0.97f, hh * 0.32f, hh * 0.36f, Color(0xFF5DB8FF), Color(0xFF3B2C8F), true)
            }
        }
    }
}

/** Hero banner: gezegen sahnesi + marka yazısı. */
@Composable
fun HeroBanner(title: String, subtitle: String, cta: String, onCta: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTheme.current
    val h = t.hues
    val shape = t.shape()
    Box(modifier.clip(shape).border(1.dp, Brush.linearGradient(listOf(t.border1, t.border2)), shape)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val hh = size.height
            drawRect(Brush.linearGradient(listOf(Color(0xFF06081A), Color(0xFF14123A), Color(0xFF0A1F4A))))
            blob(h.b, w * 0.2f, hh * 0.7f, w * 0.5f, 0.35f)
            stars(1.2f, 0.9f)
            planet(w * 0.86f, hh * 0.88f, hh * 0.62f, h.a, h.b, true)
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 22.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Ink.text.copy(alpha = 0.9f), fontSize = 12.sp)
            Text("HAYALOS", color = Ink.text, fontSize = 30.sp, letterSpacing = 6.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = h.a, fontSize = 9.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(8.dp))
            GlassButton(cta, Icons.Rounded.PlayArrow, onClick = onCta)
        }
    }
}
