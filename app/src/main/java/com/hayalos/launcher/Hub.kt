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
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.animateScrollBy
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
        Column(Modifier.fillMaxSize().background(if (active) Color(0xFF2F5BFF) else Color.Transparent), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, label, tint = if (active) Color.White else Ink.text, modifier = Modifier.size(20.dp))
            Text(label, color = if (active) Color.White else Ink.text, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

/** Canlı TV'yi açar; "Son kanalla aç" açıksa ve son izlenen kanal varsa doğrudan onu oynatır. */
fun openLiveTv(ui: UiCtx) {
    if (ui.cfg.tvResume.value) Iptv.recents.firstOrNull()?.let { Iptv.pendingPlay = it }
    ui.go("iptv")
}

/** Rafta ve "devam et" alanında gösterilen tek içerik: Android TV önerisi (afişli) ya da IPTV kanalı (logolu). */
data class HubEntry(val title: String, val sub: String, val group: String, val poster: String?, val logo: String, val progress: Float, val key: String, val appPkg: String = "")

/** İzleme ilerlemesi 0..1; süre bilinmiyorsa 0. */
fun watchProgress(pos: Long, dur: Long): Float = if (dur <= 0L || pos <= 0L) 0f else (pos.toFloat() / dur).coerceIn(0f, 1f)

fun entryChips(l: List<HubEntry>): List<String> = listOf("Tümü") + l.map { it.group }.filter { it.isNotBlank() }.distinct().take(10)
fun entryFilter(l: List<HubEntry>, chip: String): List<HubEntry> = if (chip == "Tümü") l else l.filter { it.group == chip }

fun tvEntry(t: TvItem, provider: String = ""): HubEntry = HubEntry(t.title, t.desc.ifBlank { if (t.watchNext) "Devam et" else t.channel }, provider, t.poster, "", watchProgress(t.posMs, t.durMs), "tv:" + t.pkg + ":" + t.title)
fun chEntry(c: Channel, badge: String): HubEntry = HubEntry(c.name, badge, c.group, null, c.logo, 0f, "ch:" + c.url)
fun cmEntry(c: CmItem): HubEntry = HubEntry(c.name, listOf(c.year, if (c.rating.isNotBlank()) "★" + c.rating else "").filter { it.isNotBlank() }.joinToString(" • "), c.genre, c.poster, "", 0f, "cm:" + c.type + ":" + c.id)
fun tmEntry(t: TmItem): HubEntry = HubEntry(t.title, listOf(t.year, if (t.rating.isNotBlank()) "★" + t.rating else "", t.genre).filter { it.isNotBlank() }.joinToString(" • "), t.provider, t.poster, "", 0f, "tm:" + t.type + ":" + t.id + ":" + t.pkg)
fun appEntry(a: TvApp, caption: String, shelf: String): HubEntry = HubEntry(a.label, caption, "Uygulamalar", null, "", 0f, "app:" + shelf + ":" + a.pkg, a.pkg)

@Composable
private fun EntryCard(e: HubEntry, wide: Boolean, modifier: Modifier = Modifier, icons: Map<String, ImageBitmap> = emptyMap(), onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    val ctx = LocalContext.current
    var bmp by remember(e.poster, e.logo) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(e.poster, e.logo) { bmp = withContext(Dispatchers.IO) { if (e.poster != null) TvContent.poster(ctx, e.poster) else Iptv.logo(e.logo) } }
    val isPoster = e.poster != null
    FocusBox(modifier.then(if (wide) Modifier.width(190.dp).fillMaxHeight() else Modifier), RoundedCornerShape(12.dp), onLongClick = onLong, onClick = onClick) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0xCC000000))))) {
            icons[e.appPkg]?.let { Image(it, e.title, Modifier.align(Alignment.Center).size(if (wide) 58.dp else 40.dp)) }
            bmp?.let { Image(it, e.title, if (isPoster) Modifier.fillMaxSize() else Modifier.align(Alignment.Center).size(52.dp), contentScale = if (isPoster) ContentScale.Crop else ContentScale.Fit) }
            if (isPoster) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000)))))
            Column(Modifier.align(Alignment.BottomStart).padding(8.dp)) {
                Text(e.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (e.sub.isNotBlank() || e.progress > 0f) Row(Modifier.fillMaxWidth()) {
                    Text(e.sub, color = Color(0xCCFFFFFF), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (e.progress > 0f) Text("%" + (e.progress * 100).toInt(), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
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
        else if (key.startsWith("app:")) ui.apps.firstOrNull { it.pkg == key.substringAfterLast(":") }?.let { ui.open(it) }
        else if (key.startsWith("tm:")) {
            val p = key.removePrefix("tm:").split(":", limit = 3)
            val app = ui.apps.firstOrNull { it.pkg == p.getOrNull(2) }
            if (app != null) ui.open(app) else try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.themoviedb.org/" + p[0] + "/" + p[1])).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { Toast.makeText(ctx, "Açılamadı", Toast.LENGTH_SHORT).show() }
        }
        else if (key.startsWith("cm:")) {
            val (type, id) = key.removePrefix("cm:").split(":", limit = 2)
            val stremio = ui.apps.firstOrNull { it.pkg.contains("stremio", true) }
            val uri = if (stremio != null) "stremio:///detail/$type/$id/$id" else "https://www.imdb.com/title/$id/"
            try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(uri)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (_: Exception) { Toast.makeText(ctx, "Açılamadı", Toast.LENGTH_SHORT).show() }
        }
        else tv.firstOrNull { "tv:" + it.pkg + ":" + it.title == key }?.let { if (!TvContent.open(ctx, it)) Toast.makeText(ctx, "İçerik açılamadı", Toast.LENGTH_SHORT).show() }
    }
    val tv = items ?: emptyList()
    val favSet = Iptv.favs.toSet()
    val recCh = Iptv.recents.mapNotNull { u -> Iptv.channels.firstOrNull { it.url == u } }
    // İzlemeye devam et: önce ilerlemesi olan öneriler, sonra son izlenen kanallar
    val cont = (tv.filter { it.posMs > 0 && it.durMs > 0 }.map { tvEntry(it) } + recCh.map { chEntry(it, "Son izlenen kanal") }).take(6)
    fun prov(pkg: String) = ui.apps.firstOrNull { it.pkg == pkg }?.label ?: ""
    val onlineOn = ui.cfg.onlineRec.value
    LaunchedEffect(onlineOn) { if (onlineOn) Cinemeta.refresh(System.currentTimeMillis()) }
    val tmKey = ui.cfg.tmdbKey.value
    val (vodApps, liveApps) = remember(ui.apps) { providerApps(ui.apps, ctx.packageName) }
    LaunchedEffect(tmKey, vodApps) { Tmdb.refresh(tmKey, vodApps, System.currentTimeMillis()) }
    val icons = remember(ui.apps) { ui.apps.associate { it.pkg to it.icon } }
    val movies = tv.filter { it.type == TvType.MOVIE }.map { tvEntry(it, prov(it.pkg)) } +
        Tmdb.movies.map { tmEntry(it) } + (if (onlineOn) Cinemeta.movies.map { cmEntry(it) } else emptyList()) +
        Iptv.channels.filter { hubCategory(it) == 0 }.map { chEntry(it, "FİLMLER") } + vodApps.map { appEntry(it, "Filmleri aç", "m") }
    val series = tv.filter { it.type == TvType.SERIES || it.type == TvType.SEASON || it.type == TvType.EPISODE }.map { tvEntry(it, prov(it.pkg)) } +
        Tmdb.series.map { tmEntry(it) } + (if (onlineOn) Cinemeta.series.map { cmEntry(it) } else emptyList()) +
        Iptv.channels.filter { hubCategory(it) == 1 }.map { chEntry(it, "DİZİLER") } + vodApps.map { appEntry(it, "Dizileri aç", "s") }
    val chans = (Iptv.channels.filter { it.url in favSet } + Iptv.channels.filter { it.url !in favSet }).take(80).map { chEntry(it, if (it.url in favSet) "FAVORİ" else "KANAL") } +
        liveApps.map { appEntry(it, "Canlı TV", "l") }
    val shelves = listOf("FİLMLER" to movies, "DİZİLER" to series, "KANALLAR" to chans)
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
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(0x2A101A40)).padding(horizontal = 10.dp, vertical = 4.dp)
            .horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Image(androidx.compose.ui.res.painterResource(R.drawable.hayalos_mark), null, Modifier.size(44.dp))
                Image(androidx.compose.ui.res.painterResource(R.drawable.hayalos_wordmark), "HayalOS Launcher", Modifier.height(30.dp).widthIn(max = 160.dp), contentScale = ContentScale.Fit)
            }
            HubTab("ANA", Icons.Rounded.Home, true) {}
            HubTab("CANLI TV", Icons.Rounded.Tv, false) { openLiveTv(ui) }
            HubTab("UYGULAMALAR", Icons.Rounded.Apps, false) { ui.goApps("Tümü") }
            HubTab("İÇERİK", Icons.Rounded.Movie, false) { ui.go("content") }
            HubTab("OYUN", Icons.Rounded.SportsEsports, false) { ui.go("games") }
            HubTab("AYARLAR", Icons.Rounded.Settings, false) { ui.go("settings") }
            FocusBox(Modifier.width(130.dp).height(38.dp), RoundedCornerShape(19.dp), onClick = { ui.go("search") }) {
                Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Search, "Ara", tint = Ink.muted, modifier = Modifier.size(16.dp)); Text("Ara…", color = Ink.muted, fontSize = 11.sp)
                }
            }
            FocusBox(Modifier.size(40.dp), androidx.compose.foundation.shape.CircleShape, onClick = { assistant(ctx) }) {
                Box(Modifier.fillMaxSize().background(Color(0xFF3B3FD9)), Alignment.Center) { Icon(Icons.Rounded.Mic, "Sesli asistan", tint = Color.White, modifier = Modifier.size(20.dp)) }
            }
            if (wide && wx != null) Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x1AFFFFFF)).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(wxIcon(wx.code), wxText(wx.code), tint = Ink.text, modifier = Modifier.size(24.dp))
                Column { Text(wx.temp.toString() + "°C", color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.Bold); Text(ui.city.name, color = Ink.muted, fontSize = 8.sp, maxLines = 1) }
            }
            if (wide && fxOn && fx != null) Column(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x1AFFFFFF)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text("$ " + fxText(fx.usd), color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("€ " + fxText(fx.eur), color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (wide && next != null) Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0x1AFFFFFF)).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Schedule, "Namaz", tint = Color(0xFFFFC21A), modifier = Modifier.size(20.dp))
                Column { Text(next.name, color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1); Text(Prayer.fmt(next.millis), color = Ink.text, fontSize = 11.sp, maxLines = 1) }
            }
            ClockBlock(ui, 22.sp, Modifier, 8.sp)
            StatusIcons(ui)
        }
        // Kapak + izlemeye devam et
        Row(Modifier.fillMaxWidth().height(if (wide) 190.dp else 150.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FocusBox(Modifier.weight(0.42f).fillMaxHeight(), RoundedCornerShape(20.dp), onClick = hero.onClick) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF14264A), Color(0xFF0A1020))))) {
                    heroBmp?.let { Image(it, hero.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xE6000000), Color.Transparent))))
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.WorkspacePremium, null, tint = Color(0xFFFFC21A), modifier = Modifier.size(16.dp)); Text("ÖNE ÇIKAN", color = Color(0xFFFFC21A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(hero.title.uppercase(java.util.Locale("tr", "TR")), color = Color.White, fontSize = if (wide) 26.sp else 20.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(hero.sub, color = Color(0xCCFFFFFF), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF2F5BFF)).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.PlayArrow, "İzle", tint = Color.White, modifier = Modifier.size(16.dp)); Text("İzle", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                FocusBox(Modifier.height(30.dp), RoundedCornerShape(10.dp), onClick = { ui.go("content") }) {
                                    Row(Modifier.padding(horizontal = 12.dp).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.Info, null, tint = Ink.text, modifier = Modifier.size(14.dp)); Text("Detaylar", color = Ink.text, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            slides.indices.take(14).forEach { i -> Box(Modifier.size(if (i == hi) 14.dp else 6.dp, 6.dp).clip(RoundedCornerShape(3.dp)).background(if (i == hi) Color.White else Color(0x66FFFFFF))) }
                            Spacer(Modifier.weight(1f))
                            FocusBox(Modifier.size(28.dp), RoundedCornerShape(14.dp), onClick = { hi = (hi - 1 + slides.size) % slides.size }) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.ChevronLeft, "Önceki", tint = Ink.text) } }
                            Text((hi + 1).toString() + " / " + slides.size, color = Ink.text, fontSize = 10.sp)
                            FocusBox(Modifier.size(28.dp), RoundedCornerShape(14.dp), onClick = { hi = (hi + 1) % slides.size }) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.ChevronRight, "Sonraki", tint = Ink.text) } }
                        }
                    }
                }
            }
            Column(Modifier.weight(0.58f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.History, null, tint = Color(0xFFFFC21A), modifier = Modifier.size(18.dp))
                    Text("İzlemeye Devam Et", color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                if (cont.isEmpty()) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(Color(0x14FFFFFF)).padding(14.dp)) {
                    Text(if (TvContent.denied) "Android bu uygulamaya içerik önerilerini okuma izni vermedi; sistem bunu yalnızca varsayılan ana ekrana açar. İzlediğin IPTV kanalları burada görünür."
                         else "Henüz izlenen içerik yok. IPTV kanalı izledikçe ve uygulamalar öneri paylaştıkça burada görünür.", color = Ink.muted, fontSize = 11.sp)
                } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cont.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { e -> EntryCard(e, false, Modifier.weight(1f).fillMaxHeight(), icons) { openKey(e.key, tv) } }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        // Raflar
        LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (tmKey.isNotBlank() && Tmdb.error.isNotBlank()) item { Text("TMDB: " + Tmdb.error, color = Ink.muted, fontSize = 10.sp) }
            if (tv.isEmpty() && TvContent.denied) item {
                Text("Android, uygulamaların içerik kataloğunu yalnızca varsayılan ana ekrana verir; Netflix gibi uygulamaların içeriği bu yüzden listelenemez. Raflarda yüklü uygulamaların kartları ve (açıksa) çevrimiçi öneriler görünür.", color = Ink.muted, fontSize = 11.sp)
            }
            items(shelves, key = { it.first }) { (label, list) ->
                var chip by remember(label) { mutableStateOf("Tümü") }
                val chips = entryChips(list)
                val shown = entryFilter(list, chip)
                val chipState = androidx.compose.foundation.lazy.rememberLazyListState()
                val rowState = androidx.compose.foundation.lazy.rememberLazyListState()
                val scope = androidx.compose.runtime.rememberCoroutineScope()
                Row(Modifier.fillMaxWidth().height(if (wide) 150.dp else 138.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val accent = when (label) { "FİLMLER" -> Color(0xFFFFC21A); "DİZİLER" -> Color(0xFF3DD6C6); else -> Color(0xFFFF8A4D) }
                    Column(Modifier.width(74.dp).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(Color(0x22FFFFFF)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(when (label) { "FİLMLER" -> Icons.Rounded.Movie; "DİZİLER" -> Icons.Rounded.LiveTv; else -> Icons.Rounded.Tv }, label, tint = accent, modifier = Modifier.size(26.dp))
                        Text(label, color = Ink.text, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (chips.size > 1) Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                            LazyRow(Modifier.weight(1f), state = chipState, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(chips.size) { i ->
                                    FocusBox(Modifier.height(28.dp).widthIn(min = 70.dp), SkewShape, selected = chips[i] == chip, onClick = { chip = chips[i] }) {
                                        Box(Modifier.fillMaxSize().background(ChipColors[i % ChipColors.size]).padding(horizontal = 14.dp), Alignment.Center) {
                                            Text(chips[i], color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            FocusBox(Modifier.size(28.dp), RoundedCornerShape(14.dp), onClick = { scope.launch { chipState.animateScrollBy(420f) } }) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.ChevronRight, "Daha fazla tür", tint = Ink.text) } }
                        }
                        if (list.isEmpty()) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(Color(0x14FFFFFF)).padding(14.dp)) {
                            Text(when (label) { "KANALLAR" -> "Canlı TV uygulaması ya da IPTV listesi yok. TV sayfasından M3U adresi ekleyebilirsin; HayalOS kanal listesi sağlamaz."; else -> "Cihazda film/dizi uygulaması bulunamadı. Uygulamalar öneri paylaştığında ya da Ayarlar → Genel → Çevrimiçi film/dizi önerileri açıldığında burada görünür." }, color = Ink.muted, fontSize = 11.sp)
                        } else LazyRow(Modifier.fillMaxSize(), state = rowState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (label == "KANALLAR") item(key = "edit") {
                                FocusBox(Modifier.width(110.dp).fillMaxHeight(), RoundedCornerShape(12.dp), onClick = { ui.go("iptv") }) {
                                    Column(Modifier.fillMaxSize().background(Color(0x22FFFFFF)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        Icon(Icons.Rounded.Tune, "Düzenle", tint = Ink.text, modifier = Modifier.size(22.dp)); Text("DÜZENLE", color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            items(shown, key = { it.key }) { e ->
                                val isCh = e.key.startsWith("ch:")
                                EntryCard(e, true, icons = icons, onLong = if (isCh) ({ Iptv.toggleFav(ctx, e.key.removePrefix("ch:")); Toast.makeText(ctx, if (e.key.removePrefix("ch:") in Iptv.favs) "Favoriye eklendi" else "Favoriden çıkarıldı", Toast.LENGTH_SHORT).show() }) else null) { openKey(e.key, tv) }
                            }
                        }
                    }
                }
            }
        }
        // Alt dock: Hızlı Erişim | uygulama grubu | Uygulamalar | Tüm Uygulamalar
        Row(Modifier.fillMaxWidth().height(50.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            FocusBox(Modifier.height(42.dp), RoundedCornerShape(21.dp), onClick = { ui.quick() }) {
                Row(Modifier.padding(horizontal = 16.dp).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.RocketLaunch, null, tint = Color(0xFF6FB3FF), modifier = Modifier.size(20.dp)); Text("Hızlı Erişim", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
            LazyRow(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(23.dp)).background(Color(0x22101A40)).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                items(ui.dock, key = { it.pkg }) { a ->
                    FocusBox(Modifier.height(38.dp).widthIn(min = 84.dp), RoundedCornerShape(19.dp), onClick = { ui.open(a) }) {
                        Row(Modifier.padding(horizontal = 10.dp).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Image(IconOv.map[a.pkg] ?: a.icon, a.label, Modifier.size(24.dp))
                            Text(a.label, color = Ink.text, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 70.dp))
                        }
                    }
                }
            }
            if (wide) FocusBox(Modifier.height(42.dp), RoundedCornerShape(21.dp), onClick = { ui.goApps("Tümü") }) {
                Row(Modifier.padding(horizontal = 16.dp).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Apps, null, tint = Ink.text, modifier = Modifier.size(18.dp)); Text("Uygulamalar", color = Ink.text, fontSize = 12.sp, maxLines = 1)
                }
            }
            FocusBox(Modifier.height(42.dp), RoundedCornerShape(21.dp), onClick = { ui.goApps("Tümü") }) {
                Row(Modifier.background(Color(0x553B3FD9)).padding(horizontal = 16.dp).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Apps, null, tint = Color(0xFFB39DFF), modifier = Modifier.size(18.dp)); Text("Tüm Uygulamalar ›", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}
