package com.hayalos.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.ImageBitmap
import android.widget.Toast
import androidx.compose.ui.platform.LocalConfiguration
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
    FocusBox(Modifier.widthIn(min = 64.dp).height(52.dp), RoundedCornerShape(12.dp), selected = active, onClick = onClick) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, label, tint = if (active) Color(0xFFFFC21A) else Ink.text, modifier = Modifier.size(20.dp))
            Text(label, color = if (active) Color(0xFFFFC21A) else Ink.text, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

/** Canlı TV'yi açar; "Son kanalla aç" açıksa ve son izlenen kanal varsa doğrudan onu oynatır. */
fun openLiveTv(ui: UiCtx) {
    if (ui.cfg.tvResume.value) Iptv.recents.firstOrNull()?.let { Iptv.pendingPlay = it }
    ui.go("iptv")
}

/** Rafta ve "devam et" alanında gösterilen tek içerik: Android TV önerisi (afişli) ya da IPTV kanalı (logolu). */
data class HubEntry(val title: String, val sub: String, val group: String, val poster: String?, val logo: String, val progress: Float, val key: String)

/** İzleme ilerlemesi 0..1; süre bilinmiyorsa 0. */
fun watchProgress(pos: Long, dur: Long): Float = if (dur <= 0L || pos <= 0L) 0f else (pos.toFloat() / dur).coerceIn(0f, 1f)

fun entryChips(l: List<HubEntry>): List<String> = listOf("Tümü") + l.map { it.group }.filter { it.isNotBlank() }.distinct().take(10)
fun entryFilter(l: List<HubEntry>, chip: String): List<HubEntry> = if (chip == "Tümü") l else l.filter { it.group == chip }

fun tvEntry(t: TvItem): HubEntry = HubEntry(t.title, t.desc.ifBlank { if (t.watchNext) "Devam et" else t.channel }, "", t.poster, "", watchProgress(t.posMs, t.durMs), "tv:" + t.pkg + ":" + t.title)
fun chEntry(c: Channel, badge: String): HubEntry = HubEntry(c.name, badge, c.group, null, c.logo, 0f, "ch:" + c.url)

@Composable
private fun EntryCard(e: HubEntry, wide: Boolean, modifier: Modifier = Modifier, onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    val ctx = LocalContext.current
    var bmp by remember(e.poster, e.logo) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(e.poster, e.logo) { bmp = withContext(Dispatchers.IO) { if (e.poster != null) TvContent.poster(ctx, e.poster) else Iptv.logo(e.logo) } }
    val isPoster = e.poster != null
    FocusBox(modifier.then(if (wide) Modifier.width(190.dp).fillMaxHeight() else Modifier), RoundedCornerShape(12.dp), onLongClick = onLong, onClick = onClick) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0xCC000000))))) {
            bmp?.let { Image(it, e.title, if (isPoster) Modifier.fillMaxSize() else Modifier.align(Alignment.Center).size(52.dp), contentScale = if (isPoster) ContentScale.Crop else ContentScale.Fit) }
            if (isPoster) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000)))))
            Column(Modifier.align(Alignment.BottomStart).padding(8.dp)) {
                Text(e.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (e.sub.isNotBlank()) Text(e.sub, color = Color(0xCCFFFFFF), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (e.progress > 0f) Box(Modifier.padding(top = 3.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x55FFFFFF))) {
                    Box(Modifier.fillMaxWidth(e.progress).fillMaxHeight().background(Color(0xFFFFC21A)))
                }
            }
        }
    }
}

private data class HeroSlide(val title: String, val sub: String, val poster: String?, val onClick: () -> Unit)

private fun assistant(ctx: android.content.Context) {
    val ok = listOf(android.content.Intent.ACTION_VOICE_COMMAND, android.content.Intent.ACTION_ASSIST).any { a ->
        try { ctx.startActivity(android.content.Intent(a).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (_: Exception) { false }
    }
    if (!ok) Toast.makeText(ctx, "Bu cihazda sesli asistan bulunamadı", Toast.LENGTH_LONG).show()
}

/** VİTRİN PRO: üst menü + hava + namaz, kapak, izlemeye devam et (3×2), FİLMLER / DİZİLER / KANALLAR rafları, eğik dock. */
@Composable
fun HubHome(ui: UiCtx) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Iptv.init(ctx); if (Iptv.channels.isEmpty() && Iptv.url.isNotBlank()) Iptv.load(ctx) }
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    val items = rememberTvItems()
    fun play(c: Channel) { Iptv.pendingPlay = c.url; ui.go("iptv") }
    fun openKey(key: String, tv: List<TvItem>) {
        if (key.startsWith("ch:")) Iptv.channels.firstOrNull { "ch:" + it.url == key }?.let { play(it) }
        else tv.firstOrNull { "tv:" + it.pkg + ":" + it.title == key }?.let { if (!TvContent.open(ctx, it)) Toast.makeText(ctx, "İçerik açılamadı", Toast.LENGTH_SHORT).show() }
    }
    val tv = items ?: emptyList()
    val favSet = Iptv.favs.toSet()
    val recCh = Iptv.recents.mapNotNull { u -> Iptv.channels.firstOrNull { it.url == u } }
    // İzlemeye devam et: önce ilerlemesi olan öneriler, sonra son izlenen kanallar
    val cont = (tv.filter { it.posMs > 0 && it.durMs > 0 }.map { tvEntry(it) } + recCh.map { chEntry(it, "Son izlenen kanal") }).take(6)
    val movies = tv.filter { it.type == TvType.MOVIE }.map { tvEntry(it) } + Iptv.channels.filter { hubCategory(it) == 0 }.map { chEntry(it, "FİLMLER") }
    val series = tv.filter { it.type == TvType.SERIES || it.type == TvType.SEASON || it.type == TvType.EPISODE }.map { tvEntry(it) } + Iptv.channels.filter { hubCategory(it) == 1 }.map { chEntry(it, "DİZİLER") }
    val chans = (Iptv.channels.filter { it.url in favSet } + Iptv.channels.filter { it.url !in favSet }).take(80).map { chEntry(it, if (it.url in favSet) "FAVORİ" else "KANAL") }
    val shelves = buildList {
        if (movies.isNotEmpty()) add("FİLMLER" to movies)
        if (series.isNotEmpty()) add("DİZİLER" to series)
        add("KANALLAR" to chans)
    }
    val slides = remember(tv, Iptv.channels, Iptv.recents.size) {
        buildList {
            tv.take(10).forEach { t -> add(HeroSlide(t.title, t.desc.ifBlank { "Android TV önerisi" }, t.poster) { if (!TvContent.open(ctx, t)) Toast.makeText(ctx, "İçerik açılamadı", Toast.LENGTH_SHORT).show() }) }
            recCh.take(3).forEach { c -> add(HeroSlide(c.name, "Son izlenen kanal • " + c.group, null) { play(c) }) }
            add(HeroSlide("Canlı TV", if (Iptv.channels.isEmpty()) "IPTV listesi ekle" else Iptv.channels.size.toString() + " kanal", null) { ui.go("iptv") })
            add(HeroSlide("İçerik merkezi", "Uygulamalardan öneriler", null) { ui.go("content") })
        }
    }
    var hi by remember { mutableStateOf(0) }
    val hero = slides[hi.coerceIn(0, slides.size - 1)]
    val hs = intArrayOf(0, 5, 8, 15)[ui.cfg.heroSec.intValue.coerceIn(0, 3)]
    LaunchedEffect(hs, slides.size, hi) { if (hs > 0 && slides.size > 1) { kotlinx.coroutines.delay(hs * 1000L); hi = (hi + 1) % slides.size } }
    var heroBmp by remember(hero.poster) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(hero.poster) { heroBmp = if (hero.poster == null) null else withContext(Dispatchers.IO) { TvContent.poster(ctx, hero.poster) } }
    val now = rememberNow(30_000)
    val next = Prayer.next(ui.city, now)
    val wx = ui.live.weather
    val fxOn = ui.cfg.showFx.value
    LaunchedEffect(fxOn, now / 600_000L) { if (fxOn) Fx.refresh(System.currentTimeMillis()) }
    val fx = Fx.rates

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Üst menü
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0x22FFFFFF)).padding(horizontal = 8.dp, vertical = 4.dp)
            .horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFF1E7FD1), Color(0xFF8A3FD1)))), Alignment.Center) { Text("H", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black) }
            HubTab("ANA", Icons.Rounded.Home, true) {}
            HubTab("CANLI TV", Icons.Rounded.Tv, false) { openLiveTv(ui) }
            HubTab("UYGULAMALAR", Icons.Rounded.Apps, false) { ui.goApps("Tümü") }
            HubTab("İÇERİK", Icons.Rounded.Movie, false) { ui.go("content") }
            HubTab("OYUN", Icons.Rounded.SportsEsports, false) { ui.go("games") }
            HubTab("AYARLAR", Icons.Rounded.Settings, false) { ui.go("settings") }
            FocusBox(Modifier.width(120.dp).height(36.dp), RoundedCornerShape(18.dp), onClick = { ui.go("search") }) {
                Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Search, "Ara", tint = Ink.muted, modifier = Modifier.size(16.dp)); Text("Arama…", color = Ink.muted, fontSize = 11.sp)
                }
            }
            FocusBox(Modifier.height(36.dp), RoundedCornerShape(18.dp), onClick = { assistant(ctx) }) {
                Row(Modifier.padding(horizontal = 12.dp).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Mic, "Asistan", tint = Ink.text, modifier = Modifier.size(16.dp)); Text("Asistan", color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (wide && wx != null) Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x1AFFFFFF)).padding(horizontal = 8.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                wx.days.take(5).forEach { d ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(d.label, color = Ink.muted, fontSize = 8.sp, maxLines = 1)
                        Icon(wxIcon(d.code), wxText(d.code), tint = Ink.text, modifier = Modifier.size(16.dp))
                        Text(d.max.toString() + "°", color = Ink.text, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (wide && fxOn && fx != null) Column(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x1AFFFFFF)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                Text("DÖVİZ", color = Ink.muted, fontSize = 8.sp)
                Text("$ " + fxText(fx.usd) + "  € " + fxText(fx.eur), color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (wide && next != null) Column(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x1AFFFFFF)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                Text("NAMAZ", color = Ink.muted, fontSize = 8.sp)
                Text(next.name + " " + Prayer.fmt(next.millis), color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            ClockBlock(ui, 20.sp, Modifier, 8.sp)
            StatusIcons(ui)
        }
        // Kapak + izlemeye devam et
        Row(Modifier.fillMaxWidth().height(if (wide) 170.dp else 150.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FocusBox(Modifier.weight(0.34f).fillMaxHeight(), RoundedCornerShape(18.dp), onClick = hero.onClick) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF14264A), Color(0xFF0A1020))))) {
                    heroBmp?.let { Image(it, hero.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xDD000000), Color.Transparent))))
                    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(hero.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(hero.sub, color = Color(0xCCFFFFFF), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x66000000)).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PlayArrow, "İzle", tint = Color.White, modifier = Modifier.size(14.dp)); Text("İzle", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            slides.indices.take(14).forEach { i -> Box(Modifier.size(if (i == hi) 8.dp else 5.dp).clip(RoundedCornerShape(4.dp)).background(if (i == hi) Color(0xFFFFC21A) else Color(0x66FFFFFF))) }
                            Spacer(Modifier.weight(1f))
                            FocusBox(Modifier.size(28.dp), RoundedCornerShape(14.dp), onClick = { hi = (hi - 1 + slides.size) % slides.size }) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.ChevronLeft, "Önceki", tint = Ink.text) } }
                            Text((hi + 1).toString() + " / " + slides.size, color = Ink.text, fontSize = 10.sp)
                            FocusBox(Modifier.size(28.dp), RoundedCornerShape(14.dp), onClick = { hi = (hi + 1) % slides.size }) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.ChevronRight, "Sonraki", tint = Ink.text) } }
                        }
                    }
                }
            }
            Column(Modifier.weight(0.66f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("İzlemeye Devam Et", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (cont.isEmpty()) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(Color(0x14FFFFFF)).padding(14.dp)) {
                    Text(if (TvContent.denied) "Android bu uygulamaya içerik önerilerini okuma izni vermedi; sistem bunu yalnızca varsayılan ana ekrana açar. İzlediğin IPTV kanalları burada görünür."
                         else "Henüz izlenen içerik yok. IPTV kanalı izledikçe ve uygulamalar öneri paylaştıkça burada görünür.", color = Ink.muted, fontSize = 11.sp)
                } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cont.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { e -> EntryCard(e, false, Modifier.weight(1f).fillMaxHeight()) { openKey(e.key, tv) } }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        // Raflar
        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (Iptv.channels.isEmpty() && tv.isEmpty()) item {
                Text("Raflar IPTV listenden ve uygulama önerilerinden dolar. TV sayfasından M3U adresi ekleyebilirsin; HayalOS kanal listesi sağlamaz.", color = Ink.muted, fontSize = 11.sp)
            }
            items(shelves, key = { it.first }) { (label, list) ->
                var chip by remember(label) { mutableStateOf("Tümü") }
                val chips = entryChips(list)
                val shown = entryFilter(list, chip)
                Row(Modifier.fillMaxWidth().height(if (wide) 150.dp else 138.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width(34.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(Color(0x22FFFFFF)), Alignment.Center) {
                        Text(label, color = when (label) { "FİLMLER" -> Color(0xFFFFC21A); "DİZİLER" -> Color(0xFF3DD6C6); else -> Color(0xFFFF8A4D) }, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false,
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
                        if (list.isEmpty()) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(Color(0x14FFFFFF)).padding(14.dp)) {
                            Text("Kanal yok. TV sayfasından IPTV listesi ekle; kanal listesini HayalOS sağlamaz.", color = Ink.muted, fontSize = 11.sp)
                        } else LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (label == "KANALLAR") item(key = "edit") {
                                FocusBox(Modifier.width(110.dp).fillMaxHeight(), RoundedCornerShape(12.dp), onClick = { ui.go("iptv") }) {
                                    Box(Modifier.fillMaxSize().background(Color(0x22FFFFFF)), Alignment.Center) { Text("DÜZENLE", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                }
                            }
                            items(shown, key = { it.key }) { e ->
                                val isCh = e.key.startsWith("ch:")
                                EntryCard(e, true, onLong = if (isCh) ({ Iptv.toggleFav(ctx, e.key.removePrefix("ch:")); Toast.makeText(ctx, if (e.key.removePrefix("ch:") in Iptv.favs) "Favoriye eklendi" else "Favoriden çıkarıldı", Toast.LENGTH_SHORT).show() }) else null) { openKey(e.key, tv) }
                            }
                        }
                    }
                }
            }
        }
        // Eğik dock
        Row(Modifier.fillMaxWidth().height(46.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                items(ui.dock, key = { it.pkg }) { a ->
                    FocusBox(Modifier.width(74.dp).height(40.dp), SkewShape, onClick = { ui.open(a) }) {
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x44FFFFFF), Color(0x22000000)))), Alignment.Center) {
                            Image(IconOv.map[a.pkg] ?: a.icon, a.label, Modifier.size(28.dp))
                        }
                    }
                }
            }
            FocusBox(Modifier.width(74.dp).height(40.dp), SkewShape, onClick = { ui.goApps("Tümü") }) {
                Box(Modifier.fillMaxSize().background(Color(0xFFD9A400)), Alignment.Center) { Text("TÜMÜ", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Black) }
            }
        }
    }
}
