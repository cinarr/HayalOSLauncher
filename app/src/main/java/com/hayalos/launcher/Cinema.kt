package com.hayalos.launcher

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date

private val QURAN_RE = Regex("kur.?an|quran|mushaf|mus.?haf|diyanet", RegexOption.IGNORE_CASE)

/** Kur'an için yüklü bir uygulama bulur; yoksa null (sahte ayet göstermeyiz). */
internal fun quranApp(apps: List<TvApp>): TvApp? = apps.firstOrNull { QURAN_RE.containsMatchIn(it.label) }

private fun cinemaGreeting(): String {
    val h = SimpleDateFormat("H", java.util.Locale.US).format(Date()).toInt()
    return when { h < 6 -> "İyi geceler"; h < 12 -> "Günaydınlar"; h < 18 -> "İyi günler"; else -> "Hayırlı akşamlar" }
}

@Composable
private fun SideItem(title: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    FocusBox(Modifier.fillMaxWidth(), RoundedCornerShape(14.dp), selected = selected, onClick = onClick) { f ->
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (selected || f) h.a else Ink.muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, color = if (selected || f) Ink.text else Ink.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
internal fun Hero(items: List<TvItem>?, ui: UiCtx, modifier: Modifier) {
    val ctx = LocalContext.current
    val t = LocalTheme.current
    val h = t.hues
    val list = remember(items) { (items ?: emptyList()).let { l -> l.filter { !it.poster.isNullOrBlank() }.ifEmpty { l }.take(5) } }
    var idx by remember(list) { mutableIntStateOf(0) }
    val hs = intArrayOf(0, 5, 8, 15)[ui.cfg.heroSec.intValue.coerceIn(0, 3)]
    LaunchedEffect(list, hs) { while (list.size > 1 && hs > 0) { delay(hs * 1000L); idx = (idx + 1) % list.size } }
    val shape = RoundedCornerShape(t.corner)
    Box(modifier.clip(shape).background(Brush.linearGradient(listOf(Color(0xFF14203A), Color(0xFF2A1B4D), Color(0xFF0E1626))))) {
        if (list.isEmpty()) {
            Column(Modifier.align(Alignment.CenterStart).padding(26.dp)) {
                Text(greetWith(cinemaGreeting(), ui.cfg.userName.value), color = Ink.text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(
                    when {
                        items == null -> "Öneriler yükleniyor…"
                        TvContent.denied -> "Android, film ve dizi önerilerini bu uygulamaya açmadı. HayalOS'u varsayılan ana ekran yapınca burada görünür."
                        else -> "Uygulamalar şu an öneri paylaşmıyor. Bir akış uygulamasında içerik izledikçe burada görünür."
                    }, color = Ink.muted, fontSize = 12.sp, maxLines = 3, modifier = Modifier.width(330.dp)
                )
                Spacer(Modifier.height(10.dp))
                GlassButton("Uygulamalar", Icons.Rounded.Apps) { ui.goApps("Tümü") }
            }
        } else {
            val tr = rememberInfiniteTransition(label = "hero")
            val spd = LocalAnimSpeed.current
            val z by tr.animateFloat(1f, if (spd == 3) 1f else 1.09f, infiniteRepeatable(tween(animMs(14000, spd), easing = LinearEasing), RepeatMode.Reverse), label = "z")
            Crossfade(idx, Modifier.fillMaxSize(), animationSpec = tween(animMs(900, spd)), label = "heroFade") { i ->
                val it = list[i.coerceIn(0, list.lastIndex)]
                var bmp by remember(it.poster) { mutableStateOf<ImageBitmap?>(null) }
                LaunchedEffect(it.poster) { bmp = withContext(Dispatchers.IO) { TvContent.poster(ctx, it.poster) } }
                Box(Modifier.fillMaxSize()) {
                    bmp?.let { b ->
                        Image(b, it.title, Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.68f)
                            .graphicsLayer { if (ui.cfg.anim.value) { scaleX = z; scaleY = z } }, contentScale = ContentScale.Crop)
                    }
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color(0xF2080C18), 0.42f to Color(0xCC080C18), 1f to Color.Transparent)))
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color(0x99000000))))
                    Column(Modifier.align(Alignment.CenterStart).padding(start = 24.dp).fillMaxWidth(0.5f)) {
                        if (it.watchNext) Text("SIRADAKİ", color = h.a, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text(it.title, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 32.sp)
                        if (it.desc.isNotBlank()) Text(it.desc, color = Color(0xDDFFFFFF), fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FocusBox(Modifier, RoundedCornerShape(22.dp), onClick = { if (!TvContent.open(ctx, it)) Toast.makeText(ctx, "İçerik açılamadı", Toast.LENGTH_SHORT).show() }) { _ ->
                                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = h.a, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Şimdi aç", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (list.size > 1) GlassButton("Sonraki", Icons.Rounded.SkipNext) { idx = (idx + 1) % list.size }
                        }
                    }
                }
            }
            if (list.size > 1) Row(Modifier.align(Alignment.BottomEnd).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                list.indices.forEach { d -> Box(Modifier.size(if (d == idx) 7.dp else 5.dp).clip(CircleShape).background(if (d == idx) Color.White else Color(0x66FFFFFF))) }
            }
        }
    }
}

@Composable
private fun AppCard(app: TvApp, ui: UiCtx) {
    val t = LocalTheme.current
    val k = ui.cfg.appCardSz.intValue.coerceIn(0, 2)
    FocusBox(Modifier.width(intArrayOf(108, 128, 152)[k].dp).fillMaxHeight(), RoundedCornerShape(16.dp), onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { f ->
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(t.hues.b.copy(alpha = 0.28f), Color(0x66000000)))), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(IconOv.map[app.pkg] ?: app.icon, app.label, Modifier.size(intArrayOf(34, 40, 50)[k].dp).clip(RoundedCornerShape(10.dp)))
                Text(app.label, color = if (f) Ink.text else Ink.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
            }
        }
    }
}

@Composable
private fun PrayerCard(ui: UiCtx, modifier: Modifier) {
    val h = LocalTheme.current.hues
    val now = rememberNow(30_000)
    val next = Prayer.next(ui.city, now)
    Panel(modifier, "Sonraki namaz", onClick = { ui.go("cards") }) {
        if (next == null) Text("Vakit hesaplanamadı", color = Ink.muted, fontSize = 10.sp)
        else {
            Text(next.name, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(Prayer.fmt(next.millis), color = h.a, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Kalan süre: " + Prayer.remaining(next.millis, now) + " • " + ui.city.name, color = Ink.muted, fontSize = 9.sp, maxLines = 1)
        }
    }
}

@Composable
private fun QuranCard(ui: UiCtx, modifier: Modifier) {
    val h = LocalTheme.current.hues
    val app = remember(ui.apps) { quranApp(ui.apps) }
    Panel(modifier, "Kur'an", onClick = { if (app != null) ui.open(app) else ui.go("search") }) {
        if (app == null) Text("Kur'an uygulaması bulunamadı. Aramak için OK.", color = Ink.muted, fontSize = 10.sp, maxLines = 3)
        else Row(verticalAlignment = Alignment.CenterVertically) {
            Image(IconOv.map[app.pkg] ?: app.icon, app.label, Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(app.label, color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Devam et ›", color = h.a, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DockBtn(icon: ImageVector, desc: String, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    FocusBox(Modifier, CircleShape, onClick = onClick) { f ->
        Icon(icon, desc, tint = if (f) h.a else Ink.text, modifier = Modifier.padding(9.dp).size(22.dp))
    }
}

/** Sinematik ana ekran: büyük öneri alanı, sol menü, uygulama kartları, öneri şeridi, namaz/Kur'an ve cam dock. */
@Composable
fun CinemaHome(ui: UiCtx) {
    val c = ui.cfg
    val tv = rememberTvItems()
    Column(Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(30.dp); Spacer(Modifier.width(8.dp))
            Text("HayalOS", color = Ink.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(22.dp))
            if (c.wClock.value) ClockBlock(ui, 26.sp, Modifier, 10.sp)
            Spacer(Modifier.width(10.dp))
            Text(greetWith(cinemaGreeting(), ui.cfg.userName.value), color = Ink.muted, fontSize = 11.sp, maxLines = 1)
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (c.cinemaSide.value) Column(Modifier.width(128.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SideItem("Ana ekran", Icons.Rounded.Home, true) {}
                SideItem("Uygulamalar", Icons.Rounded.Apps, false) { ui.goApps("Tümü") }
                SideItem("Favoriler", Icons.Rounded.Star, false) { ui.goApps("Favoriler") }
                SideItem("Canlı TV", Icons.Rounded.Tv, false) { openLiveTv(ui) }
                SideItem("İçerik", Icons.Rounded.Movie, false) { ui.go("content") }
                SideItem("HayStore", Icons.Rounded.ShoppingBag, false) { ui.go("market") }
                SideItem("Oyun odası", Icons.Rounded.SportsEsports, false) { ui.go("games") }
                SideItem("Ara", Icons.Rounded.Search, false) { ui.go("search") }
                SideItem("Ayarlar", Icons.Rounded.Settings, false) { ui.go("settings") }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Hero(tv, ui, Modifier.fillMaxWidth().weight(1f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Öne çıkan uygulamalar", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    FocusBox(Modifier, RoundedCornerShape(12.dp), onClick = { ui.goApps("Tümü") }) { f ->
                        Text("Tümünü gör ›", color = if (f) Ink.text else Ink.muted, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                LazyRow(Modifier.fillMaxWidth().height(intArrayOf(60, 70, 88)[c.appCardSz.intValue.coerceIn(0, 2)].dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ui.dock, key = { it.pkg }) { AppCard(it, ui) }
                }
                Row(Modifier.fillMaxWidth().height(98.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (c.wPrayer.value) PrayerCard(ui, Modifier.weight(0.8f).fillMaxHeight())
                    if (c.wContent.value) ContentRail(ui, Modifier.weight(2f).fillMaxHeight(), tv) { ui.go("content") }
                    QuranCard(ui, Modifier.weight(0.8f).fillMaxHeight())
                }
            }
        }
        if (c.wDock.value) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Row(Modifier.clip(RoundedCornerShape(26.dp)).background(Color(0x33FFFFFF)).padding(horizontal = 14.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DockBtn(Icons.Rounded.Apps, "Uygulamalar") { ui.goApps("Tümü") }
                DockBtn(Icons.Rounded.Movie, "Sinema") { ui.goApps("Sinema") }
                DockBtn(Icons.Rounded.MusicNote, "Müzik") { ui.goApps("Müzik") }
                DockBtn(Icons.Rounded.SportsEsports, "Oyunlar") { ui.goApps("Oyun") }
                DockBtn(Icons.Rounded.PhotoLibrary, "Fotoğraf çerçevesi") { ui.go("frame") }
                DockBtn(Icons.Rounded.Tv, "Canlı TV") { openLiveTv(ui) }
                DockBtn(Icons.Rounded.Dashboard, "Kartlar") { ui.go("cards") }
                DockBtn(Icons.Rounded.Tune, "Hızlı ayarlar") { ui.quick() }
            }
        }
    }
}
