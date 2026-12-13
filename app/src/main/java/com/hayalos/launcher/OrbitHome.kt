package com.hayalos.launcher

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// ───────────────────────── ORBIT: saf mantık (birim testli) ─────────────────────────

/** Tasarım yüksekliği (dp). Genişlik ekrana göre uzar; her şey bu yüksekliğe göre ölçeklenir. */
const val ORBIT_H = 630f

/** ORBIT ölçeği: tasarım 630 dp yüksekliğinde ve en az 1120 dp genişliğinde çizilir. */
fun orbitScale(wDp: Float, hDp: Float): Float = minOf(hDp / ORBIT_H, wDp / 1120f).coerceIn(0.4f, 4f)

/** Alt çiplerdeki ruh halleri; her biri merkezdeki ve yörüngedeki içeriği süzer. */
enum class OrbitMood(val title: String, val en: String) {
    TONIGHT("Bu Akşam", "Tonight"), FAMILY("Aile", "Family"), FOCUS("Odak", "Focus"), SPORT("Spor", "Sport");
    fun label(english: Boolean) = if (english) en else title
}

private val FAMILY_RE = Regex("aile|family|çocuk|cocuk|kids|animasyon|animation|çizgi|cizgi|cartoon|disney|pixar|junior|masal|bebek")
private val FOCUS_RE = Regex("belgesel|documentary|docu|bilim|science|tarih|history|biyografi|biography|eğitim|egitim|education|haber|news|geographic|discovery|wildlife|doğa|nature")
private val SPORT_RE = Regex("spor|sport|bein|futbol|football|soccer|basket|nba|maç|match|tenis|tennis|eurosport|formula|ufc|league|olimp")

/** Başlık, alt satır ve tür metninde ruh haline uyan anahtar kelime var mı? Türkçe İ/I harfleri için iki küçük harf biçimine de bakılır. */
fun moodMatches(m: OrbitMood, e: HubEntry): Boolean {
    if (m == OrbitMood.TONIGHT) return true
    val raw = e.title + " " + e.sub + " " + e.group
    val a = raw.lowercase(Locale("tr")); val b = raw.lowercase(Locale.ROOT)
    val re = when (m) { OrbitMood.FAMILY -> FAMILY_RE; OrbitMood.FOCUS -> FOCUS_RE; else -> SPORT_RE }
    return re.containsMatchIn(a) || re.containsMatchIn(b)
}

/** Alt yazıdaki "Mood: …" / "Ruh hali: …" metni; "Tonight" günün saatine göre değişir. */
fun orbitMoodLabel(m: OrbitMood, hour: Int, english: Boolean = false): String = if (english) when (m) {
    OrbitMood.TONIGHT -> when (hour) { in 5..10 -> "Calm Morning"; in 11..16 -> "Easy Afternoon"; in 17..21 -> "Cozy Evening"; else -> "Cozy Night" }
    OrbitMood.FAMILY -> "Family Time"
    OrbitMood.FOCUS -> "Deep Focus"
    OrbitMood.SPORT -> "Game Day"
} else when (m) {
    OrbitMood.TONIGHT -> when (hour) { in 5..10 -> "Sakin Sabah"; in 11..16 -> "Gün Ortası"; in 17..21 -> "Rahat Akşam"; else -> "Rahat Gece" }
    OrbitMood.FAMILY -> "Aile Zamanı"
    OrbitMood.FOCUS -> "Derin Odak"
    OrbitMood.SPORT -> "Maç Heyecanı"
}

private fun entryId(e: HubEntry) = e.appPkg.ifBlank { e.key }

/** Listeleri sırayla birer birer karıştırır; aynı uygulama/içerik iki kez girmez. */
fun orbitInterleave(vararg lists: List<HubEntry>): List<HubEntry> {
    val out = ArrayList<HubEntry>(); val seen = HashSet<String>()
    val max = lists.maxOfOrNull { it.size } ?: 0
    for (i in 0 until max) for (l in lists) { val e = l.getOrNull(i) ?: continue; if (seen.add(entryId(e))) out.add(e) }
    return out
}

/** Ruh haline göre içerik havuzu. Uyan içerik yoksa "Bu Akşam" havuzuna düşer ve ikinci değer true olur (arayüz bunu söyler). */
fun orbitPool(m: OrbitMood, cont: List<HubEntry>, movies: List<HubEntry>, series: List<HubEntry>, chans: List<HubEntry>): Pair<List<HubEntry>, Boolean> {
    val tonight = orbitInterleave(cont + orbitInterleave(movies, series, chans))
    if (m == OrbitMood.TONIGHT) return tonight to false
    val hit = orbitInterleave(movies.filter { moodMatches(m, it) }, series.filter { moodMatches(m, it) }, chans.filter { moodMatches(m, it) })
    return if (hit.isEmpty()) tonight to true else hit to false
}

/** [start]'tan başlayarak en çok [n] farklı öğe (sona gelince başa sarar). */
fun orbitPick(pool: List<HubEntry>, start: Int, n: Int): List<HubEntry> {
    if (pool.isEmpty() || n <= 0) return emptyList()
    val c = minOf(n, pool.size)
    return List(c) { pool[Math.floorMod(start + it, pool.size)] }
}

/** Yörüngedeki dört yuva: 0 sol üst, 1 sağ üst, 2 sağ alt, 3 sol alt. Az öğe varsa dengeli yuvalar seçilir. */
fun orbitSlotIdx(count: Int): List<Int> = when (count) { 0 -> emptyList(); 1 -> listOf(1); 2 -> listOf(0, 2); 3 -> listOf(0, 1, 2); else -> listOf(0, 1, 2, 3) }

/** Günün kaçta kaçı geçti (0..1); zaman çizelgesindeki konum. */
fun dayFrac(t: Long, ref: Long): Float {
    val c = Calendar.getInstance().apply { timeInMillis = ref; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
    return ((t - c.timeInMillis) / 86_400_000f).coerceIn(0f, 1f)
}

// ───────────────────────── Görsel ögeler ─────────────────────────

private class OrbitPal(val main: Color, val left: Color, val right: Color, val pink: Color, val haloL: Color, val haloR: Color)

/** Kart yuvası: halka merkezine göre konum, boyut ve dikey eğim (k = dy/dx; görseldeki kartlar yana yatık paralelkenar gibidir). */
private data class OrbitSlot(val dx: Float, val dy: Float, val w: Float, val h: Float, val k: Float)

/** Görselden ölçülen konum (halka merkezine göre dp), boyut ve eğim. */
private val OrbitSlots = listOf(
    OrbitSlot(-317f, -100f, 147f, 82f, -0.221f),
    OrbitSlot(350f, -83f, 154f, 96f, 0.200f),
    OrbitSlot(291f, 97f, 171f, 96f, -0.265f),
    OrbitSlot(-290f, 103f, 180f, 123f, 0.199f)
)

/** ORBIT: tasarım 630 dp yüksekliğinde çizilir ve ekrana ölçeklenir (TV, kutu, telefon). */
@Composable
fun OrbitHome(ui: UiCtx) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val d = LocalDensity.current
        val k = orbitScale(maxWidth.value, maxHeight.value)
        CompositionLocalProvider(LocalDensity provides Density(d.density * k, d.fontScale)) { OrbitContent(ui, maxWidth.value / k) }
    }
}

@Composable
private fun rememberEntryImage(e: HubEntry): ImageBitmap? {
    val ctx = LocalContext.current
    var bmp by remember(e.poster, e.logo) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(e.poster, e.logo) { bmp = withContext(Dispatchers.IO) { if (e.poster != null) TvContent.poster(ctx, e.poster) else Iptv.logo(e.logo) } }
    return bmp
}

/** İçeriğin görseli: afiş, kanal logosu ya da uygulama simgesi; hiçbiri yoksa başlıktan türetilen renkli zemin. */
@Composable
private fun EntryArt(e: HubEntry, icons: Map<String, ImageBitmap>, modifier: Modifier) {
    val bmp = rememberEntryImage(e)
    val hue = ((e.key.hashCode() and 0x7fffffff) % 360).toFloat()
    Box(modifier.background(Brush.linearGradient(listOf(Color.hsv(hue, 0.5f, 0.42f), Color(0xFF0B0914))))) {
        icons[e.appPkg]?.let { Image(it, e.title, Modifier.align(Alignment.Center).size(48.dp)) }
        bmp?.let {
            if (e.poster != null) Image(it, e.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Image(it, e.title, Modifier.align(Alignment.Center).fillMaxSize(0.55f), contentScale = ContentScale.Fit)
        }
    }
}

@Composable
private fun OrbitBackdrop(cx: Float, cy: Float, pal: OrbitPal, modifier: Modifier) {
    Canvas(modifier) {
        fun dp(v: Float) = v.dp.toPx()
        val c = Offset(dp(cx), dp(cy))
        fun glow(x: Float, y: Float, r: Float, col: Color, a: Float) {
            val o = Offset(dp(x), dp(y))
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = a), col.copy(alpha = a * 0.35f), Color.Transparent), center = o, radius = dp(r)), dp(r), o)
        }
        glow(cx, cy, 330f, pal.main, 0.46f)
        glow(cx - 300f, cy + 10f, 260f, pal.left, 0.45f)
        glow(cx - 215f, cy + 10f, 150f, pal.haloL, 0.35f)
        glow(cx + 330f, cy + 30f, 260f, pal.right, 0.40f)
        glow(cx + 215f, cy + 10f, 160f, pal.haloR, 0.40f)
        glow(cx + 300f, cy + 255f, 170f, pal.pink, 0.30f)
        // Yörünge elipsi
        val ea = dp(448f); val eb = dp(140f); val ec = Offset(dp(cx + 8f), dp(cy + 8f))
        drawOval(
            Brush.horizontalGradient(listOf(pal.left.copy(alpha = 0.6f), Color.White.copy(alpha = 0.22f), pal.right.copy(alpha = 0.6f)), startX = ec.x - ea, endX = ec.x + ea),
            Offset(ec.x - ea, ec.y - eb), Size(ea * 2, eb * 2), style = Stroke(dp(1.2f))
        )
        // Halkalar: görselden ölçüldü; yatayda %3,5 geniş (elips). Merkez disk, dış buzlu bant, ince halkalar, parlak halka
        scale(1f, 0.965f, c) {
            drawCircle(lerp(Color.Black, pal.main, 0.78f).copy(alpha = 0.26f), dp(183.7f), c)
            drawCircle(lerp(Color.Black, pal.main, 0.45f).copy(alpha = 0.30f), dp(154.6f), c)
            drawCircle(Brush.radialGradient(0f to Color(0xFA1E1634), 0.8f to Color(0xF2282046), 1f to Color(0x993C2D6E), center = c, radius = dp(128f)), dp(128f), c)
            val band = Brush.sweepGradient(listOf(
                lerp(Color.White, pal.pink, 0.35f).copy(alpha = 0.52f), lerp(Color.White, pal.main, 0.6f).copy(alpha = 0.34f),
                lerp(Color.White, pal.haloL, 0.2f).copy(alpha = 0.40f), lerp(Color.White, pal.main, 0.6f).copy(alpha = 0.26f),
                lerp(Color.White, pal.pink, 0.35f).copy(alpha = 0.52f)), center = c)
            drawCircle(band, dp(202.2f), c, style = Stroke(dp(36.9f)))
            drawCircle(Color.White.copy(alpha = 0.34f), dp(220.6f), c, style = Stroke(dp(1.2f)))
            drawCircle(Color.White.copy(alpha = 0.22f), dp(183.7f), c, style = Stroke(dp(1.2f)))
            drawCircle(Color.White.copy(alpha = 0.30f), dp(164.4f), c, style = Stroke(dp(2.4f)))
            drawCircle(Color.White.copy(alpha = 0.24f), dp(154.6f), c, style = Stroke(dp(2f)))
            drawCircle(Color.White.copy(alpha = 0.14f), dp(140f), c, style = Stroke(dp(1.5f)))
            drawCircle(Color.White.copy(alpha = 0.16f), dp(130.5f), c, style = Stroke(dp(9f)))
            drawCircle(Color.White.copy(alpha = 0.95f), dp(130.5f), c, style = Stroke(dp(2.2f)))
            for (i in 0 until 160) {
                val a = 2 * PI * i / 160
                drawCircle(Color.White.copy(alpha = 0.55f), dp(0.8f), Offset(c.x + dp(122.5f) * cos(a).toFloat(), c.y + dp(122.5f) * sin(a).toFloat()))
            }
        }
        // Dış bantta sağ üstteki noktalı yay (-50° … -23°)
        for (r in listOf(196f, 201f, 206f)) for (i in 0..26) {
            val a = Math.toRadians(-50.0 + i)
            drawCircle(Color.White.copy(alpha = 0.55f), dp(0.9f), Offset(c.x + dp(r) * cos(a).toFloat(), c.y + dp(r * 0.965f) * sin(a).toFloat()))
        }
    }
}

@Composable
private fun RailItem(icon: ImageVector, desc: String, active: Boolean, pal: OrbitPal, onClick: () -> Unit) {
    FocusBox(Modifier.size(46.dp), RoundedCornerShape(15.dp), onClick = onClick) {
        Box(Modifier.fillMaxSize().then(if (active) Modifier.background(Brush.linearGradient(listOf(pal.main.copy(alpha = 0.42f), pal.main.copy(alpha = 0.14f)))) else Modifier), Alignment.Center) {
            Icon(icon, desc, tint = if (active) Color(0xFFDCCFFF) else Color(0xFFB4B2C4), modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun OrbitRail(ui: UiCtx, pal: OrbitPal, hasNew: Boolean, onHome: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(35.dp)
    val s = ui.live.stats
    Box(modifier.clip(shape).background(Brush.verticalGradient(listOf(Color(0xE61D1B2A), Color(0xE60B0A13))))
        .border(1.dp, Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x12FFFFFF))), shape)) {
        Column(Modifier.align(Alignment.TopCenter).padding(top = 95.dp), verticalArrangement = Arrangement.spacedBy(1.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            RailItem(Icons.Rounded.Home, "Ana ekran", true, pal, onHome)
            RailItem(Icons.Outlined.OndemandVideo, "Canlı TV", false, pal) { openLiveTv(ui) }
            RailItem(Icons.Outlined.Search, "Ara", false, pal) { ui.go("search") }
            RailItem(Icons.Outlined.SportsEsports, "Oyunlar", false, pal) { ui.go("games") }
            RailItem(Icons.Outlined.Layers, "Uygulamalar", false, pal) { ui.goApps("Tümü") }
            RailItem(Icons.Outlined.Storefront, "HayStore", false, pal) { ui.go("market") }
        }
        if (hasNew) Box(Modifier.offset(48.dp, 100.dp).size(6.dp).clip(CircleShape).background(Color.White))
        FocusBox(Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).width(56.dp).height(42.dp), RoundedCornerShape(12.dp), onClick = { ui.quick() }) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("ORBIT", color = Color(0xFFB4B2C4), fontSize = 8.sp, letterSpacing = 0.8.sp, maxLines = 1, softWrap = false)
                Row(Modifier.padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(4.dp).clip(CircleShape).background(if (s.netOn) Color(0xFFDCCFFF) else Color(0x44FFFFFF)))
                    Box(Modifier.size(4.dp).clip(CircleShape).background(if (ui.live.bluetooth == true) Color(0xFFDCCFFF) else Color(0x44FFFFFF)))
                }
            }
        }
    }
}

@Composable
private fun OrbitTopRight(ui: UiCtx, pal: OrbitPal, english: Boolean, modifier: Modifier) {
    val now = rememberNow(10_000)
    val wx = ui.live.weather
    val name = ui.cfg.userName.value.ifBlank { ProfileIds.title(ui.prof.current.value) }
    // Görseldeki gibi modda saat 12 saatlik ("10:42 PM") ve tarih "Tue, May 20"; Türkçe modda saat ayarı (24 sa) ve Türkçe tarih geçerli
    val h24 = !english && ui.cfg.clock24.value
    val time = java.text.SimpleDateFormat(if (h24) "HH:mm" else "h:mm a", if (english) Locale.US else Locale("tr")).format(java.util.Date(now))
    val date = java.text.SimpleDateFormat(if (english) "EEE, MMM d" else "EEE, d MMM", if (english) Locale.US else Locale("tr")).format(java.util.Date(now))
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(34.dp)) {
            FocusBox(Modifier.fillMaxSize(), CircleShape, onClick = { ui.go("settings") }) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF7A57B8), Color(0xFF2A1B4D)))), Alignment.Center) {
                    Text(name.take(1).uppercase(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (ui.live.notifCount > 0) Box(Modifier.align(Alignment.BottomEnd).offset(1.dp, 1.dp).size(9.dp).clip(CircleShape).background(pal.pink).border(1.5.dp, Color(0xFF0B0714), CircleShape))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(if (wx != null) wxIcon(wx.code) else wxIcon(3), "Hava", tint = Color(0xFFE4E8F5), modifier = Modifier.size(24.dp))
            Column {
                Text(if (wx != null) wx.temp.toString() + "°" else "--°", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Normal, maxLines = 1, softWrap = false)
                Text(ui.city.name, color = Color(0xB3FFFFFF), fontSize = 8.sp, maxLines = 1, softWrap = false)
            }
        }
        Box(Modifier.width(1.dp).height(30.dp).background(Color(0x33FFFFFF)))
        Column {
            Text(time, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Normal, maxLines = 1, softWrap = false)
            Text(date, color = Color(0xB3FFFFFF), fontSize = 8.5.sp, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun OrbitCenterCard(e: HubEntry?, caption: String, english: Boolean, icons: Map<String, ImageBitmap>, pal: OrbitPal, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    FocusBox(modifier.shadow(22.dp, shape, ambientColor = pal.main, spotColor = pal.main), shape, onClick = onClick) {
        Crossfade(e, animationSpec = tween(500), label = "orbitCenter") { en ->
            Box(Modifier.fillMaxSize()) {
                if (en != null) EntryArt(en, icons, Modifier.fillMaxSize()) else Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF3A2468), Color(0xFF0B0914)))))
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x77000000), Color(0x00000000), Color(0xCC000000)))))
                Box(Modifier.fillMaxSize().border(1.dp, Brush.linearGradient(listOf(Color(0x77FFFFFF), Color(0x11FFFFFF), Color(0x55B79CFF))), shape))
                val title = en?.title ?: (if (english) "Nothing here yet" else "İçerik bekleniyor")
                val chip = en?.group?.take(16) ?: ""
                val sub = en?.sub ?: (if (english) "Add an IPTV list or install a movie/series app" else "IPTV listesi ekle ya da film/dizi uygulaması kur")
                val pill = when {
                    en == null -> ""
                    en.progress > 0f -> (en.progress * 100).toInt().toString() + "%"
                    en.rate.isNotBlank() -> "★ " + en.rate
                    else -> ""
                }
                Column(Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 15.dp, end = 18.dp)) {
                    Text(caption, color = Color(0xD9FFFFFF), fontSize = 9.5.sp, maxLines = 1)
                    Text(title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (chip.isNotBlank()) Box(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xF2FFFFFF)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                        Text(chip, color = Color(0xFF1A1330), fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
                Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 18.dp, end = 16.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White), Alignment.Center) { Icon(Icons.Rounded.PlayArrow, "Oynat", tint = Color(0xFF14102A), modifier = Modifier.size(17.dp)) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(sub, color = Color(0xBFFFFFFF), fontSize = 8.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (pill.isNotBlank()) Row(Modifier.padding(start = 6.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xAA140E26)).border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(13.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(pal.pink))
                        Text(pill, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbitSideCard(e: HubEntry, slot: OrbitSlot, cx: Float, cy: Float, icons: Map<String, ImageBitmap>, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(Modifier.offset((cx + slot.dx - slot.w / 2f).dp, (cy + slot.dy - slot.h / 2f).dp).size(slot.w.dp, slot.h.dp)
        .drawWithContent {
            // Dikey eğim: sol/sağ kenarlar dik kalır, üst/alt kenarlar eğilir (görseldeki yörünge kartları)
            val m = Matrix().apply { this[1, 0] = slot.k }
            withTransform({ translate(size.width / 2f, size.height / 2f); transform(m); translate(-size.width / 2f, -size.height / 2f) }) { this@drawWithContent.drawContent() }
        }) {
        FocusBox(Modifier.fillMaxSize(), shape, onClick = onClick) {
            Crossfade(e, animationSpec = tween(500), label = "orbitSide") { en ->
                Box(Modifier.fillMaxSize()) {
                    EntryArt(en, icons, Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x1A000000), Color(0xB8000000)))))
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0x22FFFFFF), Color.Transparent))))
                    Box(Modifier.fillMaxSize().border(1.dp, Color(0x33FFFFFF), shape))
                    Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(en.title, color = Color.White, fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (en.sub.isNotBlank()) Text(en.sub, color = Color(0xCCFFFFFF), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodChip(m: OrbitMood, icon: ImageVector, selected: Boolean, pal: OrbitPal, width: Float, english: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(19.dp)
    val sel = Brush.horizontalGradient(listOf(lerp(Color.White, pal.main, 0.30f), lerp(Color.White, pal.main, 0.48f)))
    FocusBox(Modifier.width(width.dp).height(38.dp).then(if (selected) Modifier.shadow(12.dp, shape, ambientColor = pal.main, spotColor = pal.main) else Modifier), shape, selected = selected, onClick = onClick) {
        Row(Modifier.fillMaxSize().then(if (selected) Modifier.background(sel) else Modifier.background(Color(0x66140E26)).border(1.dp, pal.main.copy(alpha = 0.45f), shape)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, m.label(english), tint = if (selected) lerp(Color.Black, pal.main, 0.8f) else Color(0xFFEDE7FF), modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(m.label(english), color = if (selected) Color(0xFF241447) else Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun OrbitTimeline(ui: UiCtx, now: Long, pal: OrbitPal, modifier: Modifier) {
    val marks = remember(ui.city, now / 3_600_000L) {
        try {
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            Prayer.times(ui.city, cal).filter { it.name == "Güneş" || it.name == "Akşam" }.map { dayFrac(it.millis, now) }
        } catch (_: Throwable) { emptyList() }
    }
    Canvas(modifier) {
        fun dp(v: Float) = v.dp.toPx()
        val w = size.width; val y0 = dp(13f)
        fun dipY(x: Float): Float { val dx = x - w / 2f; val hw = dp(32f); return if (abs(dx) < hw) dp(4.5f) * (0.5f + 0.5f * cos(PI.toFloat() * dx / hw)) else 0f }
        val path = Path(); path.moveTo(0f, y0)
        var x = 0f
        while (x <= w) { path.lineTo(x, y0 + dipY(x)); x += dp(2f) }
        drawPath(path, Brush.horizontalGradient(listOf(Color.Transparent, pal.main.copy(alpha = 0.7f), pal.main.copy(alpha = 0.85f), pal.pink.copy(alpha = 0.95f)), 0f, w), style = Stroke(dp(1.2f)))
        marks.forEach { f -> drawCircle(Color.White.copy(alpha = 0.8f), dp(2.2f), Offset(f * w, y0 + dipY(f * w))) }
        drawCircle(Color.White.copy(alpha = 0.55f), dp(1.6f), Offset(w / 2f, y0 - dp(3f)))
        val nx = dayFrac(now, now) * w
        drawCircle(pal.pink.copy(alpha = 0.30f), dp(9f), Offset(nx, y0 + dipY(nx)))
        drawCircle(pal.pink, dp(3.6f), Offset(nx, y0 + dipY(nx)))
    }
}

@Composable
private fun SparkStar(color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f; val c = center; val ri = r * 0.32f
        val p = Path()
        for (i in 0 until 8) {
            val a = PI / 4 * i - PI / 2; val rr = if (i % 2 == 0) r else ri
            val px = c.x + (rr * cos(a)).toFloat(); val py = c.y + (rr * sin(a)).toFloat()
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close(); drawPath(p, color)
    }
}

@Composable
private fun OrbitVoiceOrb(ui: UiCtx, pal: OrbitPal, modifier: Modifier) {
    val ctx = LocalContext.current
    val anim = ui.cfg.anim.value
    val inf = rememberInfiniteTransition(label = "orbitVoice")
    val ph = inf.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "ph")
    Box(modifier, Alignment.Center) {
        Canvas(Modifier.requiredSize(190.dp)) {
            val c = center
            drawCircle(Brush.radialGradient(listOf(pal.pink.copy(alpha = 0.38f), pal.main.copy(alpha = 0.16f), Color.Transparent), center = c, radius = size.minDimension / 2f), size.minDimension / 2f, c)
        }
        FocusBox(Modifier.fillMaxSize(), CircleShape, onClick = { assistant(ctx) }) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f; val c = center
                fun dp(v: Float) = v.dp.toPx()
                drawCircle(Brush.radialGradient(0f to Color(0xFF2A1750), 0.55f to Color(0xFF4A2A86), 0.85f to Color(0xE6AA78BE), 1f to Color(0xF2C8A0DC), center = c, radius = r), r, c)
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.34f), Color.Transparent), center = Offset(c.x - r * 0.3f, c.y - r * 0.5f), radius = r * 0.75f), r, c)
                drawCircle(Brush.sweepGradient(listOf(Color.White.copy(alpha = 0.9f), pal.pink, pal.main, Color.White.copy(alpha = 0.9f)), center = c), r - dp(1f), c, style = Stroke(dp(2f)))
                val phase = if (anim) ph.value else 0.6f
                val n = 33; val gap = dp(2.5f); val total = (n - 1) * gap
                for (i in 0 until n) {
                    val t = (i - (n - 1) / 2f) / ((n - 1) / 2f)
                    val env = ((1f - abs(t)) * (1f - abs(t))).coerceAtLeast(0.07f)
                    val wob = 0.65f + 0.35f * sin(phase * 2f + i * 0.7f)
                    val hh = r * 0.62f * env * wob + dp(1.5f)
                    val x = c.x - total / 2f + i * gap
                    drawLine(lerp(Color.White, pal.pink, abs(t)), Offset(x, c.y - hh), Offset(x, c.y + hh), strokeWidth = dp(1.4f), cap = StrokeCap.Round)
                }
            }
        }
    }
}

// ───────────────────────── Ana ekran ─────────────────────────

@Composable
private fun OrbitContent(ui: UiCtx, designW: Float) {
    val ctx = LocalContext.current
    val feed = rememberHubFeed(ui)
    val theme = LocalTheme.current
    val hues = LocalHues.current
    val pal = remember(theme.bg, hues) {
        if (theme.bg == "cosmic") OrbitPal(Color(0xFF8B5CF6), Color(0xFF1FB5A0), Color(0xFFD9A441), Color(0xFFE85CD8), Color(0xFF3BA6C8), Color(0xFFE39AA6))
        else OrbitPal(hues.b, hues.a, hues.c, lerp(hues.b, hues.a, 0.5f), lerp(hues.a, Color.White, 0.25f), lerp(hues.c, Color.White, 0.25f))
    }
    val english = ui.cfg.orbitEn.value
    val mood = OrbitMood.values()[ui.cfg.orbitMood.intValue.coerceIn(0, OrbitMood.values().size - 1)]
    val (pool, fellBack) = remember(mood, feed.cont, feed.movies, feed.series, feed.chans) { orbitPool(mood, feed.cont, feed.movies, feed.series, feed.chans) }
    var idx by remember { mutableIntStateOf(0) }
    val n = pool.size
    val ci = if (n == 0) 0 else Math.floorMod(idx, n)
    val center = pool.getOrNull(ci)
    val sides = orbitPick(pool, ci + 1, minOf(4, maxOf(n - 1, 0)))
    val slots = orbitSlotIdx(sides.size)
    val now = rememberNow(10_000)
    val hour = remember(now / 60_000L) { Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY) }

    // Kullanıcı 20 sn dokunmazsa "devam et" kapak içeriği kendiliğinden döner (Ayarlar → Ana ekran kapak süresi).
    var lastKey by remember { mutableLongStateOf(0L) }
    val hs = intArrayOf(0, 5, 8, 15)[ui.cfg.heroSec.intValue.coerceIn(0, 3)]
    LaunchedEffect(hs, n) {
        while (hs > 0 && n > 1) {
            delay(hs * 1000L)
            if (System.currentTimeMillis() - lastKey > 20_000L) idx += 1
        }
    }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(350); runCatching { fr.requestFocus() } }

    val base = if (ui.cfg.wpOn.value) Color.Transparent else Color(0xFF0B081C)
    Box(Modifier.fillMaxSize().background(base).onPreviewKeyEvent { ev ->
        lastKey = System.currentTimeMillis()
        if (ev.type == KeyEventType.KeyDown) when (ev.key) {
            Key.MediaNext, Key.MediaFastForward -> { idx += 1; true }
            Key.MediaPrevious, Key.MediaRewind -> { idx -= 1; true }
            else -> false
        } else false
    }) {
        Box(Modifier.align(Alignment.Center).width(designW.dp).height(ORBIT_H.dp)) {
            val cx = designW / 2f + 18.5f
            val cy = 283.4f
            OrbitBackdrop(cx, cy, pal, Modifier.fillMaxSize())

            // Yörüngedeki dört kart
            sides.forEachIndexed { i, e -> OrbitSideCard(e, OrbitSlots[slots[i]], cx, cy, feed.icons) { feed.open(e.key) } }

            // Merkez: İzlemeye devam et
            val isCont = center != null && feed.cont.any { it.key == center.key }
            val caption = if (english) (if (isCont) "Continue Watching" else if (center == null) "No content yet" else "Recommended")
                else (if (isCont) "İzlemeye Devam Et" else if (center == null) "Henüz içerik yok" else "Senin İçin")
            OrbitCenterCard(center, caption, english, feed.icons, pal,
                Modifier.offset((cx + 6.7f - 145.5f).dp, (cy + 16f - 97.5f).dp).size(291.dp, 195.dp).focusRequester(fr)) {
                if (center != null) feed.open(center.key) else ui.go("iptv")
            }

            OrbitRail(ui, pal, feed.cont.isNotEmpty(), { ui.cfg.setInt("orbitMood", ui.cfg.orbitMood, 0); idx = 0 }, Modifier.offset(32.dp, 31.dp).size(70.dp, 568.dp))
            OrbitTopRight(ui, pal, english, Modifier.align(Alignment.TopEnd).padding(top = 36.dp, end = 42.dp))

            // Alt: ruh hali çipleri, gün çizelgesi ve ruh hali yazısı
            Row(Modifier.align(Alignment.TopCenter).padding(top = 512.dp), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                val icons = listOf(Icons.Rounded.Nightlight, Icons.Rounded.Groups, Icons.Rounded.TrackChanges, Icons.AutoMirrored.Rounded.DirectionsRun)
                val widths = listOf(106f, 101f, 99f, 98f)
                OrbitMood.values().forEachIndexed { i, m ->
                    MoodChip(m, icons[i], m == mood, pal, widths[i], english) { ui.cfg.setInt("orbitMood", ui.cfg.orbitMood, i); idx = 0 }
                }
            }
            OrbitTimeline(ui, now, pal, Modifier.align(Alignment.TopCenter).padding(top = 553.dp).size(526.dp, 24.dp))
            Column(Modifier.align(Alignment.TopCenter).padding(top = 579.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SparkStar(Color(0xFFA98BFF), Modifier.size(11.dp))
                    Text((if (english) "Mood: " else "Ruh hali: ") + orbitMoodLabel(mood, hour, english), color = Color(0xFFC9B8FF), fontSize = 12.sp, maxLines = 1, softWrap = false)
                }
                if (fellBack) Text(if (english) "No match for this mood; showing general picks" else "Bu ruh hali için içerik bulunamadı; genel öneriler gösteriliyor", color = Color(0x99FFFFFF), fontSize = 7.5.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(top = 2.dp))
            }

            OrbitVoiceOrb(ui, pal, Modifier.offset((designW - 153f - 53f).dp, (529f - 53f).dp).size(106.dp))
        }
    }
}
