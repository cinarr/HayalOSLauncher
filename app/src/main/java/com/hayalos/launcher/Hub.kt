package com.hayalos.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.ImageBitmap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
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

private val Gold = Color(0xFFFFC21A)
private val SkewShape = GenericShape { s, _ ->
    val k = s.height * 0.3f
    moveTo(k, 0f); lineTo(s.width, 0f); lineTo(s.width - k, s.height); lineTo(0f, s.height); close()
}
/** "Tümü" dışındaki çipler için sıralı renkler (referans görseldeki renk dizisi). */
private val ChipColors = listOf(Color(0xFF1E6FD6), Color(0xFF1B8FC9), Color(0xFF7B3FD1), Color(0xFFD1333A), Color(0xFFD13F86), Color(0xFF1B9A8A), Color(0xFFD8641F), Color(0xFF2F5BD6), Color(0xFFB02FB0), Color(0xFF2A4A9A))

/** Tasarım 1120×630 dp'dir; ekrana sığması için ölçek (genişlik ya da yükseklik taşmaz). */
fun hubScale(wDp: Float, hDp: Float): Float = minOf(hDp / 630f, wDp / 1120f).coerceIn(0.4f, 4f)

/** Simge piksellerinden (ARGB) en canlı rengi ağırlıklı ortalamayla bulur; renk yoksa altın. */
fun tintOf(px: IntArray): Int {
    var r = 0.0; var g = 0.0; var b = 0.0; var w = 0.0
    for (p in px) {
        val a = (p ushr 24) and 255; if (a < 40) continue
        val rr = (p shr 16) and 255; val gg = (p shr 8) and 255; val bb = p and 255
        val mx = maxOf(rr, gg, bb); val mn = minOf(rr, gg, bb)
        val sat = if (mx == 0) 0.0 else (mx - mn).toDouble() / mx
        val wt = sat * sat * (mx / 255.0) * (a / 255.0)
        r += rr * wt; g += gg * wt; b += bb * wt; w += wt
    }
    return if (w < 0.05) 0xFFFFC21A.toInt() else (0xFF shl 24) or ((r / w).toInt() shl 16) or ((g / w).toInt() shl 8) or (b / w).toInt()
}

@Composable
private fun HubTab(label: String, icon: ImageVector, active: Boolean, tint: Color? = null, onClick: () -> Unit) {
    val c = if (active) Gold else tint ?: Ink.text
    FocusBox(Modifier.widthIn(min = 46.dp).height(41.dp), RoundedCornerShape(10.dp), onClick = onClick) {
        Column(Modifier.fillMaxSize().padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, label, tint = c, modifier = Modifier.size(17.dp))
            Text(label, color = c, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            if (active) Box(Modifier.padding(top = 1.dp).width(26.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(Gold))
        }
    }
}

/** Canlı TV'yi açar; "Son kanalla aç" açıksa ve son izlenen kanal varsa doğrudan onu oynatır. */
fun openLiveTv(ui: UiCtx) {
    if (ui.cfg.tvResume.value) Iptv.recents.firstOrNull()?.let { Iptv.pendingPlay = it }
    ui.go("iptv")
}

/** Rafta ve "devam et" alanında gösterilen tek içerik: Android TV önerisi (afişli) ya da IPTV kanalı (logolu). */
data class HubEntry(val title: String, val sub: String, val group: String, val poster: String?, val logo: String, val progress: Float, val key: String, val appPkg: String = "", val rate: String = "")

/** İzleme ilerlemesi 0..1; süre bilinmiyorsa 0. */
fun watchProgress(pos: Long, dur: Long): Float = if (dur <= 0L || pos <= 0L) 0f else (pos.toFloat() / dur).coerceIn(0f, 1f)

fun entryChips(l: List<HubEntry>): List<String> = listOf("Tümü") + l.map { it.group }.filter { it.isNotBlank() }.distinct().take(10)
fun entryFilter(l: List<HubEntry>, chip: String): List<HubEntry> = if (chip == "Tümü") l else l.filter { it.group == chip }

fun tvEntry(t: TvItem, provider: String = ""): HubEntry = HubEntry(t.title, t.desc.ifBlank { if (t.watchNext) "Devam et" else t.channel }, provider, t.poster, "", watchProgress(t.posMs, t.durMs), "tv:" + t.pkg + ":" + t.title, "", if (t.rating > 0) "%.1f".format(java.util.Locale.US, t.rating) else "")
fun chEntry(c: Channel, badge: String): HubEntry = HubEntry(c.name, badge, c.group, null, c.logo, 0f, "ch:" + c.url)
fun cmEntry(c: CmItem): HubEntry = HubEntry(c.name, listOf(c.year, if (c.rating.isNotBlank()) "★" + c.rating else "").filter { it.isNotBlank() }.joinToString(" • "), c.genre, c.poster, "", 0f, "cm:" + c.type + ":" + c.id, "", c.rating)
fun tmEntry(t: TmItem): HubEntry = HubEntry(t.title, listOf(t.year, if (t.rating.isNotBlank()) "★" + t.rating else "", t.genre).filter { it.isNotBlank() }.joinToString(" • "), t.provider, t.poster, "", 0f, "tm:" + t.type + ":" + t.id + ":" + t.pkg, "", t.rating)
fun appEntry(a: TvApp, caption: String, shelf: String): HubEntry = HubEntry(a.label, caption, "Uygulamalar", null, "", 0f, "app:" + shelf + ":" + a.pkg, a.pkg)

@Composable
private fun EntryCard(e: HubEntry, modifier: Modifier = Modifier, icons: Map<String, ImageBitmap> = emptyMap(), onLong: (() -> Unit)? = null, onClick: () -> Unit) {
    val ctx = LocalContext.current
    var bmp by remember(e.poster, e.logo) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(e.poster, e.logo) { bmp = withContext(Dispatchers.IO) { if (e.poster != null) TvContent.poster(ctx, e.poster) else Iptv.logo(e.logo) } }
    val isPoster = e.poster != null
    FocusBox(modifier.fillMaxHeight().aspectRatio(2f), RoundedCornerShape(10.dp), onLongClick = onLong, onClick = onClick) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0xCC000000))))) {
            icons[e.appPkg]?.let { Image(it, e.title, Modifier.align(Alignment.Center).size(34.dp)) }
            bmp?.let { Image(it, e.title, if (isPoster) Modifier.fillMaxSize() else Modifier.align(Alignment.Center).fillMaxHeight(0.6f).fillMaxWidth(0.6f), contentScale = if (isPoster) ContentScale.Crop else ContentScale.Fit) }
            if (isPoster) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000)))))
            Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 8.dp, vertical = 6.dp)) {
                Text(e.title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (e.sub.isNotBlank()) Text(e.sub, color = Color(0xCCFFFFFF), fontSize = 7.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (e.progress > 0f) Box(Modifier.padding(top = 3.dp).fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(Color(0x55FFFFFF))) {
                    Box(Modifier.fillMaxWidth(e.progress).fillMaxHeight().background(Gold))
                }
            }
        }
    }
}

/** "İzlemeye Devam Et" ızgarasındaki yatay kart: solda küçük görsel, sağda başlık, alt satır ve ilerleme çubuğu. */
@Composable
private fun ContinueCard(e: HubEntry, icons: Map<String, ImageBitmap>, modifier: Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    var bmp by remember(e.poster, e.logo) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(e.poster, e.logo) { bmp = withContext(Dispatchers.IO) { if (e.poster != null) TvContent.poster(ctx, e.poster) else Iptv.logo(e.logo) } }
    FocusBox(modifier, RoundedCornerShape(10.dp), onClick = onClick) {
        Row(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxHeight().aspectRatio(1.45f).clip(RoundedCornerShape(5.dp)).background(Color(0x33FFFFFF)), Alignment.Center) {
                icons[e.appPkg]?.let { Image(it, e.title, Modifier.size(22.dp)) }
                bmp?.let { Image(it, e.title, Modifier.fillMaxSize(), contentScale = if (e.poster != null) ContentScale.Crop else ContentScale.Fit) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(e.title, color = Ink.text, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(e.sub, color = Ink.muted, fontSize = 7.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(Modifier.padding(top = 2.dp).fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(Color(0x33FFFFFF))) {
                    if (e.progress > 0f) Box(Modifier.fillMaxWidth(e.progress).fillMaxHeight().background(Gold))
                }
            }
        }
    }
}

private data class HeroSlide(val title: String, val sub: String, val poster: String?, val onClick: () -> Unit)

fun assistant(ctx: android.content.Context) {
    val ok = listOf(android.content.Intent.ACTION_VOICE_COMMAND, android.content.Intent.ACTION_ASSIST).any { a ->
        try { ctx.startActivity(android.content.Intent(a).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (_: Exception) { false }
    }
    if (!ok) Toast.makeText(ctx, "Bu cihazda sesli asistan bulunamadı", Toast.LENGTH_LONG).show()
}

/** VİTRİN PRO: tasarım 1120×630 dp olarak çizilir ve ekrana ölçeklenir (TV, kutu, farklı yoğunluklar). */
@Composable
fun HubHome(ui: UiCtx) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val d = LocalDensity.current
        val k = hubScale(maxWidth.value, maxHeight.value)
        CompositionLocalProvider(LocalDensity provides Density(d.density * k, d.fontScale)) { HubContent(ui, maxWidth.value / k) }
    }
}

/** Ortak içerik kaynağı: VİTRİN PRO ve ORBIT aynı gerçek verileri gösterir (Android TV önerileri, TMDB, Cinemeta, IPTV, uygulamalar). */
class HubFeed(
    val tv: List<TvItem>, val recCh: List<Channel>, val cont: List<HubEntry>,
    val movies: List<HubEntry>, val series: List<HubEntry>, val chans: List<HubEntry>,
    val icons: Map<String, ImageBitmap>, val tmErr: String,
    val play: (Channel) -> Unit, val open: (String) -> Unit,
    /** Bölümlere göre "en son kalınan yer" listeleri (önce son izlenen/açılan, sonra öneriler) */
    val contSeries: List<HubEntry> = emptyList(), val contMovies: List<HubEntry> = emptyList(), val contChans: List<HubEntry> = emptyList(),
    val appCards: List<HubEntry> = emptyList()
)

@Composable
fun rememberHubFeed(ui: UiCtx): HubFeed {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Iptv.init(ctx); if (Iptv.channels.isEmpty() && Iptv.url.isNotBlank()) Iptv.load(ctx) }
    val items = rememberTvItems()
    val tv = items ?: emptyList()
    val play: (Channel) -> Unit = { c -> Iptv.pendingPlay = c.url; ui.go("iptv") }
    fun openKey(key: String) {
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
        Iptv.visible.filter { hubCategory(it) == 0 }.map { chEntry(it, "FİLMLER") } + vodApps.map { appEntry(it, "Filmleri aç", "m") }
    val series = tv.filter { it.type == TvType.SERIES || it.type == TvType.SEASON || it.type == TvType.EPISODE }.map { tvEntry(it, prov(it.pkg)) } +
        Tmdb.series.map { tmEntry(it) } + (if (onlineOn) Cinemeta.series.map { cmEntry(it) } else emptyList()) +
        Iptv.visible.filter { hubCategory(it) == 1 }.map { chEntry(it, "DİZİLER") } + vodApps.map { appEntry(it, "Dizileri aç", "s") }
    val chans = (Iptv.visible.filter { it.url in favSet } + Iptv.visible.filter { it.url !in favSet }).take(80).map { chEntry(it, if (it.url in favSet) "FAVORİ" else "KANAL") } +
        liveApps.map { appEntry(it, "Canlı TV", "l") }
    val tmErr = if (tmKey.isNotBlank()) Tmdb.error else ""
    val isSeries = { t: TvItem -> t.type == TvType.SERIES || t.type == TvType.SEASON || t.type == TvType.EPISODE }
    val watched = tv.filter { it.posMs > 0 && it.durMs > 0 }
    val contSeries = watched.filter(isSeries).map { tvEntry(it, prov(it.pkg)) }
    val contMovies = watched.filterNot(isSeries).map { tvEntry(it, prov(it.pkg)) }
    val contChans = recCh.map { chEntry(it, "Son izlenen kanal") }
    val appCards = ui.recents.map { appEntry(it, "Son açılan", "a") } + ui.favorites.map { appEntry(it, "Favori", "a") } + ui.apps.map { appEntry(it, "Uygulama", "a") }
    return HubFeed(tv, recCh, cont, movies, series, chans, icons, tmErr, play, { k -> openKey(k) }, contSeries, contMovies, contChans, appCards)
}

/** VİTRİN PRO içeriği (1120×630 dp tasarım uzayında). */
@Composable
private fun HubContent(ui: UiCtx, designW: Float) {
    val ctx = LocalContext.current
    val feed = rememberHubFeed(ui)
    val tv = feed.tv; val recCh = feed.recCh; val cont = feed.cont; val icons = feed.icons; val tmErr = feed.tmErr; val play = feed.play
    val shelves = listOf("FİLMLER" to feed.movies, "DİZİLER" to feed.series, "KANALLAR" to feed.chans)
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
    val cosmic = LocalTheme.current.bg == "cosmic"
    val hues = LocalHues.current
    val glowA = if (cosmic) Color(0xFFB8862B) else hues.c
    val glowB = if (cosmic) Color(0xFFB0203A) else hues.b

    Box(Modifier.fillMaxSize().background(Color(0xFF05070D)).drawBehind {
        drawRect(Brush.radialGradient(listOf(glowA.copy(alpha = 0.26f), Color.Transparent), Offset(0f, 0f), size.width * 0.55f))
        drawRect(Brush.radialGradient(listOf(glowB.copy(alpha = 0.26f), Color.Transparent), Offset(size.width, size.height), size.width * 0.6f))
    }) {
        Column(Modifier.fillMaxSize().padding(start = 36.dp, end = 36.dp, top = 20.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            HubTopBar(ui, designW)
            Row(Modifier.fillMaxWidth().weight(1.08f), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                HeroCard(Modifier.width(320.dp).fillMaxHeight(), hero.title, hero.sub, heroBmp, slides.size, hi.coerceIn(0, slides.size - 1),
                    { hi = (hi - 1 + slides.size) % slides.size }, { hi = (hi + 1) % slides.size }, hero.onClick)
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("İzlemeye Devam Et", color = Ink.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    if (cont.isEmpty()) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Color(0x14FFFFFF)).padding(12.dp)) {
                        Text(if (TvContent.denied) "Android bu uygulamaya içerik önerilerini okuma izni vermedi; sistem bunu yalnızca varsayılan ana ekrana açar. İzlediğin IPTV kanalları burada görünür."
                             else "Henüz izlenen içerik yok. IPTV kanalı izledikçe ve uygulamalar öneri paylaştıkça burada görünür.", color = Ink.muted, fontSize = 9.sp)
                    } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        cont.chunked(3).forEach { row ->
                            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { e -> ContinueCard(e, icons, Modifier.weight(1f).fillMaxHeight()) { feed.open(e.key) } }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
            shelves.forEach { (label, list) ->
                ShelfBlock(label, list, icons, if (label == "FİLMLER") tmErr else "", Modifier.fillMaxWidth().weight(1f), ui, { feed.open(it) })
            }
            HubDock(ui)
        }
    }
}

@Composable
private fun HubTopBar(ui: UiCtx, designW: Float) {
    val ctx = LocalContext.current
    val now = rememberNow(10_000)
    val wx = ui.live.weather
    val next = Prayer.next(ui.city, now)
    val s = ui.live.stats
    val goldOn = ui.cfg.showGold.value
    val fxOn = ui.cfg.showFx.value
    LaunchedEffect(goldOn, now / 600_000L) { if (goldOn) GoldRate.refresh(System.currentTimeMillis()) }
    LaunchedEffect(fxOn, now / 600_000L) { if (fxOn) Fx.refresh(System.currentTimeMillis()) }
    val gold = GoldRate.gram
    val fx = Fx.rates
    val bar = RoundedCornerShape(27.dp)
    // Altın/döviz kutuları açıkken dar tasarım genişliğinde arama ve asistan yalnızca simgeye iner; sığmazsa çubuk kaydırılır.
    val compact = designW < 1250f && ((goldOn && gold != null) || (fxOn && fx != null))
    BoxWithConstraints(Modifier.fillMaxWidth().height(53.dp).clip(bar)
        .background(Brush.horizontalGradient(listOf(Color(0xCC0B1020), Color(0xAA0F1530), Color(0xCC0B1020))))
        .border(1.dp, Brush.horizontalGradient(listOf(Color(0x66FFC21A), Color(0x4D6FB3FF), Color(0x66FF4D5E))), bar)) {
    Row(Modifier.fillMaxHeight().horizontalScroll(rememberScrollState()).widthIn(min = maxWidth).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        // Logo + hızlı erişim (X)
        Row(Modifier.height(41.dp).clip(RoundedCornerShape(21.dp)).background(Brush.horizontalGradient(listOf(Color(0x40FFFFFF), Color(0x18FFFFFF)))).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(androidx.compose.ui.res.painterResource(R.drawable.hayalos_mark), "HayalOS",
                Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF0A1226)).border(1.dp, Color(0x886FD8FF), RoundedCornerShape(9.dp)).padding(3.dp))
            FocusBox(Modifier.size(24.dp), CircleShape, onClick = { ui.quick() }) {
                Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.Close, "Hızlı erişim", tint = Ink.text, modifier = Modifier.size(13.dp)) }
            }
        }
        // Sekmeler
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            HubTab("ANA", Icons.Rounded.Home, true) {}
            HubTab("CANLI TV", Icons.Rounded.Tv, false) { openLiveTv(ui) }
            HubTab("UYGULAMALAR", Icons.Rounded.Apps, false) { ui.goApps("Tümü") }
            HubTab("HayStore", Icons.Rounded.ShoppingBag, false, Color(0xFF8FD3FF)) { ui.go("market") }
            HubTab("OYUN", Icons.Rounded.SportsEsports, false) { ui.go("games") }
            HubTab("AYARLAR", Icons.Rounded.Settings, false) { ui.go("settings") }
        }
        // Arama + sesli asistan
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            FocusBox(Modifier.then(if (compact) Modifier.width(30.dp) else Modifier.width(88.dp)).height(28.dp), RoundedCornerShape(10.dp), onClick = { ui.go("search") }) {
                Row(Modifier.fillMaxSize().padding(horizontal = if (compact) 0.dp else 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = if (compact) Arrangement.Center else Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Search, "Ara", tint = Ink.muted, modifier = Modifier.size(13.dp)); if (!compact) Text("Arama...", color = Ink.muted, fontSize = 8.5.sp, maxLines = 1)
                }
            }
            val ab = RoundedCornerShape(10.dp)
            FocusBox(Modifier.height(30.dp).shadow(6.dp, ab, ambientColor = Color(0xFF58B4FF), spotColor = Color(0xFF58B4FF)), ab, onClick = { assistant(ctx) }) {
                Row(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x552A8CFF), Color(0x331A3A7A)))).border(1.dp, Color(0xFF58B4FF), ab).padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Mic, "Sesli asistan", tint = Color(0xFF8FD3FF), modifier = Modifier.size(13.dp))
                    if (!compact) Text("Sesli Asistan", color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
        // Hava (5 gün), altın, döviz, namaz, saat
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (wx != null && wx.days.isNotEmpty()) FocusBox(Modifier.height(41.dp), RoundedCornerShape(12.dp), onClick = { ui.go("cards") }) {
                Row(Modifier.fillMaxHeight().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    wx.days.take(5).forEach { d ->
                        Column(Modifier.width(25.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x14FFFFFF)).padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(d.label.take(3), color = Ink.muted, fontSize = 6.5.sp, maxLines = 1)
                            Icon(wxIcon(d.code), wxText(d.code), tint = Ink.text, modifier = Modifier.size(12.dp))
                            Text(d.max.toString() + "°C", color = Ink.text, fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
            if (goldOn && gold != null) Row(Modifier.height(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x1AFFFFFF)).padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(16.dp).clip(CircleShape).background(Gold), Alignment.Center) { Text("A", color = Color(0xFF3A2A00), fontSize = 9.sp, fontWeight = FontWeight.Black) }
                Column { Text("Altın (gr)", color = Ink.muted, fontSize = 6.sp, maxLines = 1); Text(goldText(gold), color = Ink.text, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
            }
            if (fxOn && fx != null) Column(Modifier.height(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x1AFFFFFF)).padding(horizontal = 7.dp), verticalArrangement = Arrangement.Center) {
                Text("$ " + fxText(fx.usd), color = Ink.text, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                Text("€ " + fxText(fx.eur), color = Ink.text, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
            if (next != null) Row(Modifier.height(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x1AFFFFFF)).padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.NightsStay, "Namaz", tint = Gold, modifier = Modifier.size(15.dp))
                Column { Text("NAMAZ", color = Ink.muted, fontSize = 5.5.sp, maxLines = 1); Text(next.name + " " + Prayer.fmt(next.millis), color = Ink.text, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
            }
            Column(Modifier.height(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x1AFFFFFF)).border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp)).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(java.text.SimpleDateFormat(if (ui.cfg.clock24.value) "HH:mm" else "h:mm", java.util.Locale("tr")).format(java.util.Date(now)), color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                Text("SAAT", color = Ink.muted, fontSize = 5.5.sp, maxLines = 1)
            }
        }
        // Durum simgeleri
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            HubRound(if (s.netOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, "Ağ") { ui.quick() }
            HubRound(if (ui.live.bluetooth == false) Icons.Rounded.BluetoothDisabled else Icons.Rounded.Bluetooth, "Bluetooth") { ui.quick() }
            HubRound(if (ui.live.muted || ui.live.volumePct == 0) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, "Ses") { ui.quick() }
            HubRound(Icons.Rounded.Notifications, "Bildirimler", ui.live.notifCount) { ui.go("notif") }
        }
    }
    }
}

@Composable
private fun HubRound(icon: ImageVector, desc: String, badge: Int = 0, onClick: () -> Unit) {
    FocusBox(Modifier.size(27.dp), CircleShape, onClick = onClick) {
        Box(Modifier.fillMaxSize(), Alignment.Center) {
            Icon(icon, desc, tint = Ink.text, modifier = Modifier.size(14.dp))
            if (badge > 0) Box(Modifier.align(Alignment.TopEnd).size(10.dp).clip(CircleShape).background(Color(0xFFFF4D5E)), Alignment.Center) {
                Text(if (badge > 9) "9+" else badge.toString(), color = Color.White, fontSize = 6.sp)
            }
        }
    }
}

@Composable
private fun HeroCard(modifier: Modifier, title: String, sub: String, bmp: ImageBitmap?, count: Int, index: Int, onPrev: () -> Unit, onNext: () -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    FocusBox(modifier.shadow(10.dp, shape, ambientColor = Color(0xFF3AA8FF), spotColor = Color(0xFF3AA8FF)), shape, onClick = onClick) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF14264A), Color(0xFF0A1020)))).border(1.5.dp, Brush.linearGradient(listOf(Color(0xFF46E0D0), Color(0xFF5B6CFF), Color(0xFF9B5BFF))), shape)) {
            bmp?.let { Image(it, title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xE6000000), Color(0x66000000), Color.Transparent))))
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(sub, color = Color(0xCCFFFFFF), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x66222B3A)).border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(7.dp)).padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.PlayArrow, "İzle", tint = Color.White, modifier = Modifier.size(11.dp)); Text("İzle", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    (0 until count.coerceAtMost(14)).forEach { i -> Box(Modifier.size(if (i == index) 16.dp else 5.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(if (i == index) Color.White else Color(0x66FFFFFF))) }
                    Spacer(Modifier.weight(1f))
                    FocusBox(Modifier.size(20.dp), CircleShape, onClick = onPrev) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.ChevronLeft, "Önceki", tint = Ink.text, modifier = Modifier.size(14.dp)) } }
                    Text((index + 1).toString() + " / " + count, color = Ink.text, fontSize = 8.sp)
                    FocusBox(Modifier.size(20.dp), CircleShape, onClick = onNext) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.ChevronRight, "Sonraki", tint = Ink.text, modifier = Modifier.size(14.dp)) } }
                }
            }
        }
    }
}

@Composable
private fun ShelfLabel(label: String) {
    val accent = when (label) { "FİLMLER" -> Gold; "DİZİLER" -> Color(0xFF3DD6C6); else -> Color(0xFFFF8A4D) }
    val text = if (label == "KANALLAR") accent else Color.White
    val shape = RoundedCornerShape(10.dp)
    Box(Modifier.width(30.dp).fillMaxHeight().clip(shape).background(Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x14FFFFFF)))).border(1.dp, Color(0x33FFFFFF), shape), Alignment.Center) {
        Box(Modifier.align(Alignment.CenterStart).fillMaxHeight(0.7f).width(2.dp).background(accent))
        Text(label, color = text, fontSize = 9.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, textAlign = TextAlign.Center, modifier = Modifier.requiredWidth(120.dp).rotate(-90f))
    }
}

@Composable
private fun ShelfBlock(label: String, list: List<HubEntry>, icons: Map<String, ImageBitmap>, note: String, modifier: Modifier, ui: UiCtx, open: (String) -> Unit) {
    val ctx = LocalContext.current
    var chip by remember(label) { mutableStateOf("Tümü") }
    val chips = entryChips(list)
    val shown = entryFilter(list, chip)
    val chipState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ShelfLabel(label)
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().height(17.dp), verticalAlignment = Alignment.CenterVertically) {
                LazyRow(Modifier.weight(1f), state = chipState, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    items(chips.size) { i ->
                        val sel = chips[i] == chip
                        val fill = if (i == 0) Color(0xFF14161C) else ChipColors[(i - 1) % ChipColors.size]
                        FocusBox(Modifier.height(16.dp).widthIn(min = 44.dp), SkewShape, selected = sel, onClick = { chip = chips[i] }) {
                            Box(Modifier.fillMaxSize().background(fill).then(if (sel) Modifier.border(1.dp, Gold, SkewShape) else Modifier).padding(horizontal = 11.dp), Alignment.Center) {
                                Text(chips[i], color = if (i == 0) Gold else Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
                if (note.isNotBlank()) Text("TMDB: $note", color = Ink.muted, fontSize = 7.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                if (chips.size > 6) FocusBox(Modifier.size(17.dp), CircleShape, onClick = { scope.launch { chipState.animateScrollBy(420f) } }) { Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Rounded.ChevronRight, "Daha fazla tür", tint = Ink.text, modifier = Modifier.size(12.dp)) } }
            }
            if (list.isEmpty()) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Color(0x14FFFFFF)).padding(10.dp)) {
                Text(when (label) { "KANALLAR" -> "Canlı TV uygulaması ya da IPTV listesi yok. Canlı TV sayfasından M3U / Xtream ekleyebilirsin; HayalOS kanal listesi sağlamaz."; else -> "Cihazda film/dizi uygulaması bulunamadı. Uygulamalar öneri paylaştığında ya da Ayarlar → Genel → Çevrimiçi film/dizi önerileri açıldığında burada görünür." }, color = Ink.muted, fontSize = 8.5.sp)
            } else LazyRow(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (label == "KANALLAR") item(key = "edit") {
                    FocusBox(Modifier.fillMaxHeight().width(92.dp), RoundedCornerShape(10.dp), onClick = { ui.go("iptv") }) {
                        Box(Modifier.fillMaxSize().background(Color(0x22101A40)), Alignment.Center) { Text("DÜZENLE", color = Ink.text, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                items(shown, key = { it.key }) { e ->
                    val isCh = e.key.startsWith("ch:")
                    EntryCard(e, icons = icons, onLong = if (isCh) ({ Iptv.toggleFav(ctx, e.key.removePrefix("ch:")); Toast.makeText(ctx, if (e.key.removePrefix("ch:") in Iptv.favs) "Favoriye eklendi" else "Favoriden çıkarıldı", Toast.LENGTH_SHORT).show() }) else null) { open(e.key) }
                }
            }
        }
    }
}

@Composable
private fun DockTile(a: TvApp, onClick: () -> Unit) {
    val icon = IconOv.map[a.pkg] ?: a.icon
    val tint = remember(a.pkg, IconOv.version) {
        try {
            val s = android.graphics.Bitmap.createScaledBitmap(icon.asAndroidBitmap(), 8, 8, true)
            val px = IntArray(64); s.getPixels(px, 0, 8, 0, 0, 8, 8); Color(tintOf(px))
        } catch (_: Throwable) { Gold }
    }
    FocusBox(Modifier.width(66.dp).height(24.dp), SkewShape, onClick = onClick) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.55f), tint.copy(alpha = 0.18f)))).border(1.dp, tint.copy(alpha = 0.9f), SkewShape), Alignment.Center) {
            Image(icon, a.label, Modifier.size(17.dp))
        }
    }
}

/** Alt dock: eğik renkli uygulama kutuları + altın "TÜMÜ". Renk, uygulamanın simgesinden alınır. */
@Composable
private fun HubDock(ui: UiCtx) {
    Row(Modifier.fillMaxWidth().height(27.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        ui.dock.take(7).forEach { a -> DockTile(a) { ui.open(a) } }
        FocusBox(Modifier.width(66.dp).height(24.dp), SkewShape, onClick = { ui.goApps("Tümü") }) {
            Row(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Gold.copy(alpha = 0.45f), Gold.copy(alpha = 0.12f)))).border(1.dp, Gold, SkewShape), Arrangement.Center, Alignment.CenterVertically) {
                Icon(Icons.Rounded.Apps, "Tüm uygulamalar", tint = Gold, modifier = Modifier.size(10.dp)); Spacer(Modifier.width(3.dp))
                Text("TÜMÜ", color = Gold, fontSize = 7.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false)
            }
        }
    }
}
