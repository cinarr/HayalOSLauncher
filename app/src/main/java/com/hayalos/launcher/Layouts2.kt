package com.hayalos.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Text
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Raf başlığı + uygulamalar; boş raf hiç gösterilmez. */
data class Shelf(val title: String, val apps: List<TvApp>)

/** Raflar: Favoriler, Son kullanılanlar, En çok kullanılanlar, ardından türe göre. Boş olanlar atlanır. */
fun buildShelves(favorites: List<TvApp>, recents: List<TvApp>, top: List<TvApp>, all: List<TvApp>): List<Shelf> {
    val used = HashSet<String>()
    fun uniq(l: List<TvApp>) = l.filter { used.add(it.pkg) }
    return listOf(
        Shelf("Favoriler", uniq(favorites)),
        Shelf("Son kullanılanlar", uniq(recents)),
        Shelf("En çok kullanılanlar", uniq(top)),
        Shelf("Sinema ve dizi", uniq(all.filter { it.kind == Kind.VIDEO })),
        Shelf("Oyunlar", uniq(all.filter { it.kind == Kind.GAME })),
        Shelf("Müzik", uniq(all.filter { it.kind == Kind.MUSIC })),
        Shelf("Araçlar", uniq(all.filter { it.kind == Kind.TOOLS }))
    ).filter { it.apps.isNotEmpty() }
}

private fun hello(): String {
    val h = SimpleDateFormat("H", Locale.US).format(Date()).toInt()
    return when { h < 6 -> "İyi geceler"; h < 12 -> "Günaydın"; h < 18 -> "İyi günler"; else -> "İyi akşamlar" }
}

/** RAFLAR: üstte saat, altında kaydırmalı kategori rafları (Android TV klasik raf düzeni). */
@Composable
fun ShelvesHome(ui: UiCtx) {
    val c = ui.cfg
    val shelves = buildShelves(ui.favorites, ui.recents, ui.top, ui.apps)
    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (c.wClock.value) ClockBlock(ui, 34.sp, Modifier, 11.sp)
            Spacer(Modifier.width(14.dp))
            Text(greetWith(hello(), c.userName.value), color = Ink.muted, fontSize = 13.sp, maxLines = 1)
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wContent.value) item { ContentRail(ui, Modifier.fillMaxWidth().height(110.dp), rememberTvItems()) }
            if (shelves.isEmpty()) item { Text("Uygulamalar yükleniyor…", color = Ink.muted, fontSize = 12.sp) }
            items(shelves, key = { it.title }) { s ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.title, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    LazyRow(Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        items(s.apps, key = { it.pkg }) { AppTile(it, ui, 52.dp) }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton("Tüm uygulamalar", Icons.Rounded.Apps) { ui.goApps("Tümü") }
                    GlassButton("Ara", Icons.Rounded.Search) { ui.go("search") }
                    GlassButton("Ayarlar", Icons.Rounded.Settings) { ui.go("settings") }
                }
            }
        }
    }
}

/** ODAK: ortada büyük saat ve selam, altta tek sıra büyük uygulama simgesi; dikkat dağıtmayan sade düzen. */
@Composable
fun FocusHome(ui: UiCtx) {
    val c = ui.cfg
    val row = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(14)
    Box(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 16.dp)) {
        Row(Modifier.align(Alignment.TopEnd), verticalAlignment = Alignment.CenterVertically) { StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui) }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            ClockBlock(ui, 84.sp, Modifier, 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(greetWith(hello(), c.userName.value), color = Ink.muted, fontSize = 15.sp)
        }
        Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LazyRow(Modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                items(row, key = { it.pkg }) { AppTile(it, ui, 66.dp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Uygulamalar", Icons.Rounded.Apps) { ui.goApps("Tümü") }
                GlassButton("Ara", Icons.Rounded.Search) { ui.go("search") }
                GlassButton("Ayarlar", Icons.Rounded.Settings) { ui.go("settings") }
            }
        }
    }
}

/** Izgara sekmeleri: ad → o sekmede görünecek uygulamalar. Boş sekmeler atlanır, "Tümü" her zaman vardır. */
fun gridTabs(favorites: List<TvApp>, recents: List<TvApp>, all: List<TvApp>): List<Pair<String, List<TvApp>>> = listOf(
    "Tümü" to all,
    "Favoriler" to favorites,
    "Son" to recents,
    "Sinema" to all.filter { it.kind == Kind.VIDEO },
    "Oyun" to all.filter { it.kind == Kind.GAME },
    "Müzik" to all.filter { it.kind == Kind.MUSIC },
    "Araç" to all.filter { it.kind == Kind.TOOLS }
).filter { it.first == "Tümü" || it.second.isNotEmpty() }

/** IZGARA: üst çubukta saat ve sekmeler, altta kaydırmalı uygulama ızgarası (ızgara tabanlı klasik düzen). */
@Composable
fun GridHome(ui: UiCtx) {
    val c = ui.cfg
    val tabs = gridTabs(ui.favorites, ui.recents, ui.apps)
    var sel by remember { mutableStateOf(0) }
    val cur = tabs[sel.coerceIn(0, tabs.size - 1)]
    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (c.wClock.value) ClockBlock(ui, 26.sp, Modifier, 10.sp)
            Spacer(Modifier.width(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, t -> GlassButton(t.first, Icons.Rounded.Apps, Modifier, selected = i == sel) { sel = i } }
            }
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        LazyVerticalGrid(GridCells.Adaptive(92.dp), Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            gridItems(cur.second, key = { it.pkg }) { AppTile(it, ui, 56.dp) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Ara", Icons.Rounded.Search) { ui.go("search") }
            GlassButton("Ayarlar", Icons.Rounded.Settings) { ui.go("settings") }
        }
    }
}

/** İMMERSİF: odaktaki uygulama üstte büyük sahnede açılır, arkaplan uygulamanın rengini alır; altta tek sıra kart şeridi.
 *  Desen: Android TV "immersive list" yaklaşımı (android/tv-samples, Apache-2.0'dan esinlenildi; kod kopyalanmadı). */
@Composable
fun ImmersiveHome(ui: UiCtx) {
    val c = ui.cfg
    val list = (ui.favorites + ui.recents + ui.top + ui.apps).distinctBy { it.pkg }.take(24)
    var sel by remember { mutableStateOf(0) }
    val cur = list.getOrNull(sel.coerceIn(0, (list.size - 1).coerceAtLeast(0)))
    var glow by remember { mutableStateOf(Color.Transparent) }
    LaunchedEffect(cur?.pkg) { glow = if (cur == null) Color.Transparent else try { FocusGlow.of(cur) } catch (_: Exception) { Color.Transparent } }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(glow.copy(alpha = 0.35f), Color.Transparent), 0f, 900f))) {
        Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (c.wClock.value) ClockBlock(ui, 24.sp, Modifier, 10.sp)
                Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                if (cur != null) Crossfade(cur, Modifier.align(Alignment.CenterStart), label = "immersive") { a ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Image(IconOv.map[a.pkg] ?: a.icon, a.label, Modifier.size(110.dp).clip(RoundedCornerShape(24.dp)))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(a.label, color = Ink.text, fontSize = 32.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(a.kind.label + if (a.pkg in ui.store.favorites) " • Favori" else "", color = Ink.muted, fontSize = 13.sp)
                            GlassButton("Aç", Icons.Rounded.PlayArrow) { ui.open(a) }
                        }
                    }
                }
            }
            LazyRow(Modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                items(list.size, key = { list[it].pkg }) { i ->
                    Box(Modifier.onFocusChanged { if (it.hasFocus) sel = i }) { AppTile(list[i], ui, 64.dp) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Uygulamalar", Icons.Rounded.Apps) { ui.goApps("Tümü") }
                GlassButton("Ara", Icons.Rounded.Search) { ui.go("search") }
                GlassButton("Ayarlar", Icons.Rounded.Settings) { ui.go("settings") }
            }
        }
    }
}
