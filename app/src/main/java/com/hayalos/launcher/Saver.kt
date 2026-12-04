package com.hayalos.launcher

import android.content.Context
import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Boşta kalma süresi, ekran koruyucu ve açılışta uygulama başlatma ayarları (tüm profiller için ortak). */
object Idle {
    @Volatile var last = SystemClock.elapsedRealtime()
    var saverOn by mutableStateOf(false)
    var saverMin by mutableIntStateOf(0)
    var bootApp by mutableStateOf("")
    val saverOptions = listOf(0, 3, 5, 10, 20)

    private fun g(ctx: Context) = ctx.getSharedPreferences("hayalos_global", Context.MODE_PRIVATE)
    fun load(ctx: Context) { saverMin = g(ctx).getInt("saverMin", 0); bootApp = g(ctx).getString("bootApp", "") ?: "" }
    fun setSaverMin(ctx: Context, v: Int) { saverMin = v; g(ctx).edit().putInt("saverMin", v).apply() }
    fun setBootApp(ctx: Context, v: String) { bootApp = v; g(ctx).edit().putString("bootApp", v).apply() }
    fun touch() { last = SystemClock.elapsedRealtime() }

    /** Boşta geçen süre ekran koruyucu eşiğini aştı mı? (kapalıysa hiçbir zaman) */
    fun due(nowMs: Long, lastMs: Long, minutes: Int): Boolean = minutes > 0 && nowMs - lastMs >= minutes * 60_000L

    /** Yalnızca cihaz açıldıktan sonraki ilk 3 dakikada ve aynı süreçte bir kez: sonradan bellekten atılan launcher rastgele uygulama açmasın. */
    @Volatile private var bootDone = false
    fun shouldBootLaunch(uptimeMs: Long, pkg: String): Boolean {
        if (bootDone || pkg.isBlank() || uptimeMs > 180_000L) return false
        bootDone = true; return true
    }
}

@Composable
fun ScreenSaver() {
    val ctx = LocalContext.current
    var photos by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    var idx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        photos = withContext(Dispatchers.IO) {
            Frame.dir(ctx).listFiles()?.filter { it.name.endsWith(".jpg") }?.sortedBy { it.name }?.takeLast(30)?.mapNotNull {
                try { android.graphics.BitmapFactory.decodeFile(it.absolutePath, android.graphics.BitmapFactory.Options().apply { inSampleSize = 1 })?.asImageBitmap() } catch (_: Throwable) { null }
            } ?: emptyList()
        }
    }
    LaunchedEffect(photos.size) { while (photos.size > 1) { delay(9000); idx = (idx + 1) % photos.size } }
    val now = rememberNow(30_000)
    val tr = rememberInfiniteTransition(label = "saver")
    val z by tr.animateFloat(1f, 1.1f, infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse), label = "z")
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (photos.isNotEmpty()) Crossfade(photos[idx % photos.size], Modifier.fillMaxSize(), animationSpec = tween(1500), label = "saverFade") { b ->
            Image(b, null, Modifier.fillMaxSize().graphicsLayer { scaleX = z; scaleY = z }, contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color(0xAA000000))))
        Column(Modifier.align(Alignment.BottomStart).padding(40.dp)) {
            Text(SimpleDateFormat("HH:mm", Locale("tr")).format(Date(now)), color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Light)
            Text(SimpleDateFormat("d MMMM EEEE", Locale("tr")).format(Date(now)), color = Color(0xCCFFFFFF), fontSize = 16.sp)
        }
    }
}
