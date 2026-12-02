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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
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
    val light: Boolean = false,
    val tile: Int = 0,
    val dockStyle: Int = 0
) {
    fun shape(extra: Dp = 0.dp): Shape = if (cut) CutCornerShape(corner + extra) else RoundedCornerShape(corner + extra)
}

val Themes = listOf(
    AppTheme("gtv", "GOOGLE TV", "Sana özel: geniş kapak, sekmeler ve uygulama rafı",
        Hues("Gtv", Color(0xFF8AB4F8), Color(0xFFC58AF9), Color(0xFF81C995)),
        Color(0xCC2A2D33), Color(0x33FFFFFF), Color(0x14FFFFFF), 22.dp, false, FontWeight.Normal, true, false, 0, 0),
    AppTheme("tizen", "SMART HUB", "Büyük önizleme alanı ve alt ana çubuk",
        Hues("Tizen", Color(0xFF3E91FF), Color(0xFF1428A0), Color(0xFF7FD1FF)),
        Color(0xB30B1020), Color(0x33FFFFFF), Color(0x11FFFFFF), 14.dp, false, FontWeight.Light, true, false, 0, 4),
    AppTheme("webos", "WEBOS", "Hızlı kartlar, kapak ve geniş başlatıcı çubuğu",
        Hues("Webos", Color(0xFFFF5C9A), Color(0xFF7C4DFF), Color(0xFFFFB84D)),
        Color(0x88301248), Color(0x44FF5C9A), Color(0x187C4DFF), 20.dp, false, FontWeight.SemiBold, true, false, 0, 0),
    AppTheme("tvos", "TVOS", "Üstte uygulama sırası, altta geniş raf",
        Hues("Tvos", Color(0xFFFFFFFF), Color(0xFFAEAEB2), Color(0xFF0A84FF)),
        Color(0x33FFFFFF), Color(0x44FFFFFF), Color(0x11FFFFFF), 26.dp, false, FontWeight.Medium, true, false, 0, 0),
    AppTheme("firetv", "FIRE TV", "Üst sekmeler, kapak ve içerik rafları",
        Hues("Fire", Color(0xFF00A8E1), Color(0xFF1A98FF), Color(0xFFFF9900)),
        Color(0xCC1B2530), Color(0x3300A8E1), Color(0x11FFFFFF), 12.dp, false, FontWeight.Bold, true, false, 0, 4),
    AppTheme("cosmic", "COSMIC INFINITY", "Derin uzay, holografik kartlar",
        Hues("Cosmic", Color(0xFF31DDF3), Color(0xFF8654FF), Color(0xFF377BFF)),
        Color(0xAA0B1530), Color(0x8831DDF3), Color(0x888654FF), 22.dp, false, FontWeight.Bold, true, false, 0, 0),
    AppTheme("obsidian", "OBSIDIAN LUXURY", "OLED siyah, platin ve şampanya",
        Hues("Obsidian", Color(0xFFE6C98F), Color(0xFFDCE5F2), Color(0xFF8C7A55)),
        Color(0xEE0A0A0C), Color(0x66E6C98F), Color(0x22DCE5F2), 10.dp, false, FontWeight.ExtraLight, false, false, 3, 1),
    AppTheme("cyber", "CYBER DIMENSION", "Neon, ızgara, keskin geometri",
        Hues("Cyber", Color(0xFF2CF6FF), Color(0xFFB45CFF), Color(0xFF39FF88)),
        Color(0xCC061226), Color(0xAA2CF6FF), Color(0x66B45CFF), 12.dp, true, FontWeight.Medium, false, false, 2, 3),
    AppTheme("aurora", "AURORA", "Kuzey ışıkları, zümrüt ve turkuaz",
        Hues("Aurora", Color(0xFF4DFFB0), Color(0xFF3AD1FF), Color(0xFFA97BFF)),
        Color(0x99082028), Color(0x884DFFB0), Color(0x443AD1FF), 30.dp, false, FontWeight.Light, true, false, 0, 2),
    AppTheme("ocean", "MIDNIGHT OCEAN", "Derin okyanus, dalgalar ve dikey dock",
        Hues("Ocean", Color(0xFF3DDCFF), Color(0xFF2F7BFF), Color(0xFF35F2C2)),
        Color(0x99082246), Color(0x883DDCFF), Color(0x442F7BFF), 20.dp, false, FontWeight.Medium, true, false, 1, 4),
    AppTheme("crimson", "CRIMSON FORGE", "Siyah ve kızıl, konsol tarzı üst dock",
        Hues("Crimson", Color(0xFFFF3B4E), Color(0xFFFF9A3D), Color(0xFFB3122B)),
        Color(0xCC12060A), Color(0xAAFF3B4E), Color(0x55FF9A3D), 8.dp, true, FontWeight.ExtraBold, false, false, 2, 5)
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
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val t = LocalTheme.current
    val g = LocalGlass.current
    val shape = t.shape()
    val fill = t.panelFill.copy(alpha = (t.panelFill.alpha * g).coerceIn(0.05f, 0.97f))
    var focused by remember { mutableStateOf(false) }
    val grow = LocalFocusGrow.current
    val sc by androidx.compose.animation.core.animateFloatAsState(if (focused && onClick != null) 1f + (grow - 1f) * 0.5f else 1f, androidx.compose.animation.core.tween(120), label = "panelFocus")
    val interactive = if (onClick != null)
        Modifier.graphicsLayer { scaleX = sc; scaleY = sc }
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    else Modifier
    Column(
        modifier
            .then(interactive)
            .clip(shape)
            .background(fill)
            .border(if (focused) 2.dp else 1.dp, if (focused) Brush.linearGradient(listOf(t.hues.a, t.hues.b)) else Brush.linearGradient(listOf(t.border1, t.border2)), shape)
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
            "gtv" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF121317), Color(0xFF1B1D22))))
                blob(h.a, w * 0.9f, -hh * 0.1f, w * 0.5f, 0.18f)
                blob(h.b, w * 0.05f, hh * 1.0f, w * 0.5f, 0.10f)
            }
            "tizen" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF050816), Color(0xFF0B1B45), Color(0xFF04060F))))
                blob(h.a, w * (0.85f + 0.02f * sin(t)), hh * 0.1f, w * 0.5f, 0.22f)
                blob(h.b, w * 0.1f, hh * 0.9f, w * 0.45f, 0.18f)
            }
            "webos" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1A0F2E), Color(0xFF2B1650), Color(0xFF12091F))))
                blob(h.a, w * (0.2f + 0.03f * sin(t)), hh * 0.1f, w * 0.5f, 0.22f)
                blob(h.b, w * 0.85f, hh * 0.8f, w * 0.5f, 0.24f)
            }
            "tvos" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF1C1C1E))))
                blob(Color(0xFFFFFFFF), w * 0.5f, -hh * 0.2f, w * 0.7f, 0.06f)
            }
            "firetv" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0F171E), Color(0xFF0B1118))))
                blob(h.a, w * 0.85f, -hh * 0.1f, w * 0.55f, 0.14f)
            }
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
            "aurora" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF020A10), Color(0xFF06222A), Color(0xFF04141C))))
                stars(t, 0.6f)
                val cols = listOf(h.a, h.b, h.c)
                for (i in 0..2) {
                    val base = hh * (0.22f + 0.13f * i)
                    val p = Path()
                    p.moveTo(0f, 0f)
                    var x = 0f
                    while (x <= w + 20f) {
                        p.lineTo(x, base + hh * 0.07f * sin(x / w * 5f + t * (1f + i) + i * 2f) + hh * 0.03f * sin(x / w * 11f - t * 2f))
                        x += 16f
                    }
                    p.lineTo(w, 0f); p.close()
                    drawPath(p, Brush.verticalGradient(listOf(Color.Transparent, cols[i].copy(alpha = 0.30f), Color.Transparent), base - hh * 0.25f, base + hh * 0.12f))
                }
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC02080C)), hh * 0.5f, hh), Offset(0f, hh * 0.5f), Size(w, hh * 0.5f))
            }
            "ocean" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF031530), Color(0xFF05295A), Color(0xFF02101F))))
                for (i in 0..3) {
                    val x0 = w * (0.15f + 0.22f * i) + w * 0.03f * sin(t + i)
                    val ray = Path(); ray.moveTo(x0, 0f); ray.lineTo(x0 + w * 0.10f, 0f); ray.lineTo(x0 + w * 0.28f, hh); ray.lineTo(x0 - w * 0.04f, hh); ray.close()
                    drawPath(ray, Brush.verticalGradient(listOf(h.a.copy(alpha = 0.10f), Color.Transparent), 0f, hh * 0.8f))
                }
                for (i in 0..2) {
                    val y = hh * (0.80f + 0.07f * i)
                    val p = Path(); p.moveTo(0f, hh); var x = 0f
                    while (x <= w + 20f) { p.lineTo(x, y + hh * 0.015f * sin(x / w * (6f + i * 2) + t * (1.5f + i) + i)); x += 14f }
                    p.lineTo(w, hh); p.close()
                    drawPath(p, h.b.copy(alpha = 0.14f + 0.06f * i))
                }
                stars(t, 0.25f, h.a)
            }
            "crimson" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF080204), Color(0xFF14050A), Color(0xFF060102))))
                blob(h.a, w * 0.1f, hh * 0.9f, w * 0.5f, 0.22f)
                blob(h.b, w * 0.95f, hh * 0.1f, w * 0.4f, 0.14f)
                val sc = h.a.copy(alpha = 0.06f)
                for (i in -3..14) {
                    val x = w * i / 12f + w * 0.02f * sin(t)
                    drawLine(sc, Offset(x, hh), Offset(x + hh * 0.5f, 0f), 2f)
                }
                for (i in 0..39) {
                    val k = starField[i]
                    val y = hh - ((k[1] + t * 0.08f * (0.5f + k[2] * 0.3f)) % 1f) * hh
                    drawCircle(h.b.copy(alpha = 0.5f * (1f - y / hh)), k[2] * 0.9f, Offset(k[0] * w + 12f * sin(t * 2f + k[3]), y))
                }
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
