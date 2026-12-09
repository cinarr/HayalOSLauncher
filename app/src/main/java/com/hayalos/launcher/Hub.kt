package com.hayalos.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Raf: FİL (filmler), DİZİ (diziler), KAN (favori kanallar). */
data class HubShelf(val key: String, val label: String, val badge: String, val channels: List<Channel>)

/** Kanalın türü: 0 film, 1 dizi, -1 diğer. Grup adı ve kanal adına bakılır. */
fun hubCategory(c: Channel): Int {
    val s = (c.group + " " + c.name).lowercase()
    return when {
        Regex("dizi|series|serie|show").containsMatchIn(s) -> 1
        Regex("film|movie|cinema|sinema|vod").containsMatchIn(s) -> 0
        else -> -1
    }
}

/** Raflar; FİL ve DİZİ yalnızca kanal varsa görünür, KAN (favoriler) her zaman. */
fun hubShelves(all: List<Channel>, favUrls: Set<String>): List<HubShelf> {
    val films = all.filter { hubCategory(it) == 0 }
    val series = all.filter { hubCategory(it) == 1 }
    val favs = all.filter { it.url in favUrls }
    return buildList {
        if (films.isNotEmpty()) add(HubShelf("film", "FİL", "FİLMLER", films))
        if (series.isNotEmpty()) add(HubShelf("series", "DİZİ", "DİZİLER", series))
        add(HubShelf("fav", "KAN", "FAVORİ", favs))
    }
}

/** Rafın tür çipleri: "Tümü" + kanalların gerçek grup adları (en çok 10). */
fun hubChips(ch: List<Channel>): List<String> = listOf("Tümü") + ch.map { it.group }.filter { it.isNotBlank() }.distinct().take(10)

fun hubFilter(ch: List<Channel>, chip: String): List<Channel> = if (chip == "Tümü") ch else ch.filter { it.group == chip }

private val SkewShape = GenericShape { s, _ ->
    val k = s.height * 0.22f
    moveTo(k, 0f); lineTo(s.width, 0f); lineTo(s.width - k, s.height); lineTo(0f, s.height); close()
}
private val ChipColors = listOf(Color(0xFFD9A400), Color(0xFF1E7FD1), Color(0xFF1FA67A), Color(0xFF8A3FD1), Color(0xFFD13F86), Color(0xFFD1403F), Color(0xFF2A5BAA), Color(0xFF3A8F9A))

@Composable
private fun HubTab(label: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    FocusBox(Modifier.width(64.dp).height(52.dp), RoundedCornerShape(12.dp), selected = active, onClick = onClick) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, label, tint = if (active) Color(0xFFFFC21A) else Ink.text, modifier = Modifier.size(20.dp))
            Text(label, color = if (active) Color(0xFFFFC21A) else Ink.text, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun ChannelCard(c: Channel, badge: String, onPlay: () -> Unit) {
    var logo by remember(c.logo) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(c.logo) { logo = withContext(Dispatchers.IO) { Iptv.logo(c.logo) } }
    FocusBox(Modifier.width(150.dp).fillMaxHeight(), RoundedCornerShape(12.dp), onClick = onPlay) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0xCC000000))))) {
            logo?.let { Image(it, c.name, Modifier.align(Alignment.Center).size(46.dp), contentScale = ContentScale.Fit) }
            Column(Modifier.align(Alignment.BottomStart).padding(8.dp)) {
                Text(c.name, color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(c.group, color = Ink.muted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(badge, color = Ink.text, fontSize = 7.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x99000000)).padding(horizontal = 5.dp, vertical = 2.dp))
        }
    }
}

private data class HeroSlide(val title: String, val sub: String, val onClick: () -> Unit)

/** Mağaza/IPTV/içerik vitrini: üst menü, kapak, izlemeye devam et, FİL/DİZİ/KAN rafları ve alt dock. */
@Composable
fun HubHome(ui: UiCtx) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Iptv.init(ctx); if (Iptv.channels.isEmpty() && Iptv.url.isNotBlank()) Iptv.load(ctx) }
    val shelves = hubShelves(Iptv.channels, Iptv.favs.toSet())
    val items = rememberTvItems()
    val cont = items?.filter { it.posMs > 0 && it.durMs > 0 }
    fun play(c: Channel) { Iptv.pendingPlay = c.url; ui.go("iptv") }
    val slides = remember(Iptv.channels, Iptv.recents.size) {
        buildList {
            Iptv.recents.mapNotNull { u -> Iptv.channels.firstOrNull { it.url == u } }.take(3).forEach { c -> add(HeroSlide(c.name, "Son izlenen kanal • " + c.group) { play(c) }) }
            hubShelves(Iptv.channels, emptySet()).filter { it.channels.isNotEmpty() }.forEach { s -> add(HeroSlide(s.channels.first().name, "Tüm " + s.badge.lowercase() + " • " + s.channels.size + " kanal") { play(s.channels.first()) }) }
            add(HeroSlide("Canlı TV", if (Iptv.channels.isEmpty()) "IPTV listesi ekle" else Iptv.channels.size.toString() + " kanal") { ui.go("iptv") })
            add(HeroSlide("İçerik merkezi", "Uygulamalardan öneriler") { ui.go("content") })
        }.distinctBy { it.title + it.sub }
    }
    var hi by remember { mutableStateOf(0) }
    val hero = slides[hi.coerceIn(0, slides.size - 1)]
    val hs = intArrayOf(0, 5, 8, 15)[ui.cfg.heroSec.intValue.coerceIn(0, 3)]
    LaunchedEffect(hs, slides.size, hi) { if (hs > 0 && slides.size > 1) { kotlinx.coroutines.delay(hs * 1000L); hi = (hi + 1) % slides.size } }

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Üst menü
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0x22FFFFFF)).padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            HubTab("ANA", Icons.Rounded.Home, true) {}
            HubTab("TV", Icons.Rounded.Tv, false) { ui.go("iptv") }
            HubTab("UYG.", Icons.Rounded.Apps, false) { ui.goApps("Tümü") }
            HubTab("İÇERİK", Icons.Rounded.Movie, false) { ui.go("content") }
            HubTab("OYUN", Icons.Rounded.SportsEsports, false) { ui.go("games") }
            HubTab("AYAR", Icons.Rounded.Settings, false) { ui.go("settings") }
            HubTab("ARA", Icons.Rounded.Search, false) { ui.go("search") }
            Spacer(Modifier.weight(1f))
            ClockBlock(ui, 20.sp, Modifier, 8.sp)
            Spacer(Modifier.width(6.dp)); StatusIcons(ui)
        }
        // Kapak + izlemeye devam et
        Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FocusBox(Modifier.weight(0.32f).fillMaxHeight(), RoundedCornerShape(18.dp), onClick = hero.onClick) {
                Column(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF14264A), Color(0xFF0A1020)))).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(hero.title, color = Ink.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(hero.sub, color = Ink.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FocusBox(Modifier.size(30.dp), RoundedCornerShape(15.dp), onClick = { hi = (hi - 1 + slides.size) % slides.size }) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.ChevronLeft, "Önceki", tint = Ink.text) } }
                        FocusBox(Modifier.size(30.dp), RoundedCornerShape(15.dp), onClick = { hi = (hi + 1) % slides.size }) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.ChevronRight, "Sonraki", tint = Ink.text) } }
                        Spacer(Modifier.width(4.dp))
                        slides.indices.forEach { i -> Box(Modifier.size(if (i == hi) 8.dp else 5.dp).clip(RoundedCornerShape(4.dp)).background(if (i == hi) Color(0xFFFFC21A) else Color(0x55FFFFFF))) }
                    }
                }
            }
            val rec = Iptv.recents.mapNotNull { u -> Iptv.channels.firstOrNull { it.url == u } }.take(8)
            if (rec.isNotEmpty()) {
                Column(Modifier.weight(0.68f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("İZLEMEYE DEVAM ET", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(rec, key = { it.url }) { c -> ChannelCard(c, "KANAL") { play(c) } } }
                }
            } else {
                ContentRail(ui, Modifier.weight(0.68f).fillMaxHeight(), cont, title = "İzlemeye devam et")
            }
        }
        // Raflar
        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (Iptv.channels.isEmpty()) item {
                Text("Raflar IPTV listenden dolar. Ayarlar → Telefonla düzenle ile ya da TV sayfasından M3U adresi ekle; HayalOS kanal listesi sağlamaz.", color = Ink.muted, fontSize = 11.sp)
            }
            items(shelves, key = { it.key }) { s ->
                var chip by remember(s.key) { mutableStateOf("Tümü") }
                val chips = hubChips(s.channels)
                val shown = hubFilter(s.channels, chip)
                Row(Modifier.fillMaxWidth().height(138.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width(34.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(Color(0x22FFFFFF)), Alignment.Center) {
                        Text(s.label, color = Color(0xFFFFC21A), fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false,
                            modifier = Modifier.wrapContentSize(unbounded = true).rotate(-90f))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (chips.size > 1) LazyRow(Modifier.fillMaxWidth().height(30.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(chips.size) { i ->
                                FocusBox(Modifier.height(28.dp).widthIn(min = 70.dp), SkewShape, selected = chips[i] == chip, onClick = { chip = chips[i] }) {
                                    Box(Modifier.fillMaxSize().background(ChipColors[i % ChipColors.size]).padding(horizontal = 14.dp), Alignment.Center) {
                                        Text(chips[i], color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                        if (shown.isEmpty()) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(Color(0x14FFFFFF)).padding(14.dp)) {
                            Text(if (s.key == "fav") "Favoriye eklediğin kanallar burada görünecek. Canlı TV'de bir kanala uzun basarak favori ekleyebilirsin." else "Bu rafta kanal yok.", color = Ink.muted, fontSize = 11.sp)
                        } else LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(shown, key = { it.url }) { c -> ChannelCard(c, s.badge) { play(c) } }
                        }
                    }
                }
            }
        }
        // Dock
        Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                items(ui.dock, key = { it.pkg }) { AppTile(it, ui, 40.dp, false) }
            }
            GlassButton("TÜMÜ", Icons.Rounded.Apps) { ui.goApps("Tümü") }
        }
    }
}
