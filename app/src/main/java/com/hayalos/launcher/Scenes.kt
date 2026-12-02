package com.hayalos.launcher

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.sin

/** Odaktaki uygulamanın baskın rengi: arka plan ışığı bu renge yumuşakça geçer (LeTa "Motion world" esinli). */
object FocusGlow {
    var color by mutableStateOf(Color.Transparent)
    private val cache = HashMap<String, Color>()

    suspend fun of(app: TvApp): Color = withContext(Dispatchers.Default) {
        cache.getOrPut(app.pkg) {
            try {
                val b = android.graphics.Bitmap.createScaledBitmap(app.icon.asAndroidBitmap().copy(android.graphics.Bitmap.Config.ARGB_8888, false), 8, 8, true)
                var r = 0f; var g = 0f; var bl = 0f; var wsum = 0f
                for (x in 0 until 8) for (y in 0 until 8) {
                    val p = b.getPixel(x, y)
                    val a = android.graphics.Color.alpha(p) / 255f
                    if (a < 0.5f) continue
                    val hsv = FloatArray(3); android.graphics.Color.colorToHSV(p, hsv)
                    val w = a * (0.15f + hsv[1]) * (0.3f + hsv[2])   // doygun ve parlak pikseller ağır basar
                    r += android.graphics.Color.red(p) * w; g += android.graphics.Color.green(p) * w; bl += android.graphics.Color.blue(p) * w; wsum += w
                }
                if (wsum <= 0f) Color.Transparent else Color(r / wsum / 255f, g / wsum / 255f, bl / wsum / 255f)
            } catch (_: Throwable) { Color.Transparent }
        }
    }
}

@Composable
fun FocusGlowLayer() {
    val c by animateColorAsState(FocusGlow.color, tween(800), label = "glow")
    Box(Modifier.fillMaxSize().drawBehind {
        drawRect(Brush.radialGradient(listOf(c.copy(alpha = 0.32f), Color.Transparent), center = Offset(size.width * 0.5f, size.height * 0.95f), radius = size.maxDimension * 0.75f))
    })
}

/** Seçili şehrin gerçek hava durumuna göre canlı sahne: yağmur, kar, sis, güneş, bulut, yıldızlı gece. */
@Composable
fun WeatherScene(code: Int) {
    val hour = remember2h()
    val night = hour < 6 || hour >= 20
    val tr = rememberInfiniteTransition(label = "wx")
    val t by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(if (code in 71..77 || code in 85..86) 9000 else 2400, easing = LinearEasing), RepeatMode.Restart), label = "t")
    val slow by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "slow")
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        when (code) {
            in 51..67, in 80..82, in 95..99 -> {
                for (i in 0 until 70) {
                    val x = ((i * 37) % 100) / 100f * w
                    val y = ((t * 1.0f + i * 0.137f) % 1f) * (h + 40f) - 20f
                    drawLine(Color(0x66BFD9FF), Offset(x, y), Offset(x - 6f, y + 22f), 2f, StrokeCap.Round)
                }
                if (code >= 95 && (t * 10f).toInt() % 7 == 0) drawRect(Color(0x14FFFFFF))
            }
            in 71..77, in 85..86 -> {
                for (i in 0 until 60) {
                    val x = ((i * 53) % 100) / 100f * w + sin((t * 6.28f) + i) * 14f
                    val y = ((t + i * 0.091f) % 1f) * (h + 20f) - 10f
                    drawCircle(Color(0x99FFFFFF), 2.5f + (i % 3), Offset(x, y))
                }
            }
            45, 48 -> {
                for (i in 0 until 4) {
                    val y = h * (0.2f + 0.2f * i) + sin(slow * 3.14f + i) * 20f
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x22FFFFFF), Color.Transparent), y - 60f, y + 60f))
                }
            }
            0, 1 -> {
                if (night) for (i in 0 until 40) {
                    val x = ((i * 61) % 100) / 100f * w; val y = ((i * 29) % 70) / 100f * h
                    drawCircle(Color.White.copy(alpha = 0.25f + 0.5f * (0.5f + 0.5f * sin(slow * 6.28f + i))), 1.8f, Offset(x, y))
                } else drawRect(Brush.radialGradient(listOf(Color(0x44FFD27A), Color.Transparent), Offset(w * 0.88f, h * 0.05f), h * (0.7f + 0.1f * slow)))
            }
            else -> {
                for (i in 0 until 3) {
                    val x = w * ((slow + i * 0.35f) % 1.2f) - w * 0.1f
                    drawCircle(Brush.radialGradient(listOf(Color(0x22FFFFFF), Color.Transparent), Offset(x, h * (0.15f + 0.12f * i)), h * 0.4f), h * 0.4f, Offset(x, h * (0.15f + 0.12f * i)))
                }
            }
        }
    }
}

private fun remember2h(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
