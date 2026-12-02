package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

fun openLink(ctx: Context, url: String) {
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (_: Exception) { Toast.makeText(ctx, "Bu cihazda bağlantıyı açacak tarayıcı yok", Toast.LENGTH_LONG).show() }
}

// ───────────────────────── Haber kartı ─────────────────────────
@Composable
fun NewsPanel(ui: UiCtx, modifier: Modifier = Modifier) {
    val h = LocalTheme.current.hues
    val ctx = LocalContext.current
    val items = ui.live.news
    var idx by remember { mutableIntStateOf(0) }
    LaunchedEffect(items.size, ui.cfg.anim.value) {
        while (items.size > 1) { delay(7000); idx = (idx + 1) % items.size }
    }
    val srcs = newsSources(ui.cfg); val src = srcs[ui.cfg.newsSrc.intValue.coerceIn(0, srcs.size - 1)].first
    val cur = items.getOrNull(idx % maxOf(1, items.size))
    Panel(modifier, "Haberler • $src", onClick = { if (cur != null) openLink(ctx, cur.link) else ui.go("cards") }) {
        if (cur == null) {
            Text(if (ui.live.newsFailed) "Haber akışı alınamadı (internet gerekir)" else "Haberler yükleniyor…", color = Ink.muted, fontSize = 10.sp)
        } else {
            Crossfade(cur, animationSpec = tween(500), label = "news") { n ->
                Column {
                    Text(n.title, color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    Text(listOf(n.source, n.time).filter { it.isNotBlank() }.joinToString(" • ") + "  (${idx % items.size + 1}/${items.size})", color = h.a, fontSize = 8.sp)
                }
            }
        }
    }
}

// ───────────────────────── Döviz kartı ─────────────────────────
@Composable
private fun FxRow(r: FxRate, big: Boolean = false) {
    val h = LocalTheme.current.hues
    val v by animateFloatAsState(r.rate.toFloat(), tween(900), label = "fx")
    val delta = if (r.prev != null && r.prev > 0) (r.rate - r.prev) / r.prev * 100 else null
    val up = (delta ?: 0.0) >= 0
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(r.code + "/TRY", color = Ink.muted, fontSize = if (big) 12.sp else 9.sp, modifier = Modifier.weight(1f))
        Text(String.format(Locale("tr"), "%.2f", v), color = Ink.text, fontSize = if (big) 16.sp else 11.sp, fontWeight = FontWeight.Bold)
        if (delta != null) {
            Icon(if (up) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown, null, tint = if (up) Color(0xFF3DDC97) else Color(0xFFFF5C6C), modifier = Modifier.size(if (big) 22.dp else 16.dp))
            Text(String.format(Locale("tr"), "%.2f%%", Math.abs(delta)), color = if (up) Color(0xFF3DDC97) else Color(0xFFFF5C6C), fontSize = if (big) 11.sp else 8.sp)
        } else Spacer(Modifier.width(24.dp))
    }
}

@Composable
fun FxPanel(ui: UiCtx, modifier: Modifier = Modifier) {
    val fx = ui.live.fx
    Panel(modifier, "Döviz • ECB", onClick = { ui.go("cards") }) {
        if (fx.isEmpty()) Text(if (ui.live.fxFailed) "Kur alınamadı (internet gerekir)" else "Kurlar yükleniyor…", color = Ink.muted, fontSize = 10.sp)
        else fx.forEach { FxRow(it) }
    }
}

// ───────────────────────── Kaldığın yerden devam ─────────────────────────
/** Yalnızca HayalOS'tan açılan video ve müzik uygulamalarını gösterir; uygulama içi izleme konumu Android'de okunamaz. */
@Composable
fun ContinuePanel(ui: UiCtx, modifier: Modifier = Modifier) {
    val list = ui.recents.filter { it.kind == Kind.VIDEO || it.kind == Kind.MUSIC }.take(6)
    Panel(modifier, "Devam et") {
        if (list.isEmpty()) Text("Video veya müzik uygulaması açtıkça burada görünür.", color = Ink.muted, fontSize = 9.sp)
        else LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(list, key = { it.pkg }) { a ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AppTile(a, ui, 34.dp, label = false)
                    Text(agoText(ui.store.last[a.pkg] ?: 0L), color = Ink.muted, fontSize = 7.sp, maxLines = 1)
                }
            }
        }
    }
}

// ───────────────────────── Kart merkezi ─────────────────────────
@Composable
fun CardsPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = ui.cfg
    val h = LocalTheme.current.hues
    val w = ui.live.weather
    val today = remember(ui.city) { Prayer.times(ui.city, java.util.Calendar.getInstance()) }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Kart merkezi", "Hava, namaz, döviz ve haberler • veriler canlı kaynaklardan", onBack)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Panel(Modifier.fillMaxWidth(), "Hava durumu • " + ui.city.name, onClick = { c.cycle("city", c.city, Cities.size) }) {
                    if (w == null) Text(if (ui.live.weatherFailed) "Hava verisi alınamadı" else "Yükleniyor…", color = Ink.muted, fontSize = 11.sp)
                    else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(wxIcon(w.code), null, tint = h.a, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(w.temp.toString() + "°C • " + wxText(w.code), color = Ink.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                Text("Nem %" + w.humidity + " • Rüzgar " + w.wind + " km/s • şehri değiştirmek için OK", color = Ink.muted, fontSize = 10.sp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            w.days.take(6).forEach { d ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(d.label, color = Ink.muted, fontSize = 10.sp)
                                    Icon(wxIcon(d.code), null, tint = h.a, modifier = Modifier.size(22.dp))
                                    Text(d.max.toString() + "° / " + d.min + "°", color = Ink.text, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Panel(Modifier.fillMaxWidth(), "Namaz vakitleri • " + ui.city.name + " (çevrimdışı hesap)") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        today.forEach { p ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(p.name, color = Ink.muted, fontSize = 10.sp)
                                Text(Prayer.fmt(p.millis), color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item {
                Panel(Modifier.fillMaxWidth(), "Döviz • Avrupa Merkez Bankası referans kuru") {
                    if (ui.live.fx.isEmpty()) Text(if (ui.live.fxFailed) "Kur alınamadı" else "Yükleniyor…", color = Ink.muted, fontSize = 11.sp)
                    else ui.live.fx.forEach { FxRow(it, true) }
                    ui.live.fx.firstOrNull()?.let { Text("Tarih: " + it.date + " • değişim bir önceki iş gününe göre", color = Ink.muted, fontSize = 9.sp) }
                }
            }
            item {
                val srcs = newsSources(c)
                val s = srcs[c.newsSrc.intValue.coerceIn(0, srcs.size - 1)].first
                SettingsList(listOf(
                    SRow("Haber kaynağı", "OK ile sıradaki kaynağa geç", s) { c.cycle("newsSrc", c.newsSrc, srcs.size) },
                    SRow("Özel RSS adresi", if (c.customRss.value.isBlank()) "https:// ile başlayan bir RSS adresi gir" else c.customRss.value, "Düzenle") { Dlg.rss?.invoke() }
                ), Modifier.fillMaxWidth().height(120.dp))
            }
            if (ui.live.news.isEmpty()) item { Text(if (ui.live.newsFailed) "Haber akışı alınamadı." else "Haberler yükleniyor…", color = Ink.muted, fontSize = 11.sp) }
            items(ui.live.news) { n ->
                FocusBox(Modifier.fillMaxWidth(), RoundedCornerShape(14.dp), onClick = { openLink(ctx, n.link) }) { f ->
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text(n.title, color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(n.source + (if (n.time.isNotBlank()) " • " + n.time else "") + " • tarayıcıda aç", color = if (f) h.a else Ink.muted, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

// ───────────────────────── Performance Lab ─────────────────────────
@Composable
fun PerfLabPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val h = LocalTheme.current.hues
    val hist = remember { mutableStateListOf<Int>() }
    val ram = ui.live.stats.ramPct
    LaunchedEffect(Unit) { while (true) { hist.add(ui.live.stats.ramPct); if (hist.size > 60) hist.removeAt(0); delay(3000) } }
    val rt = Runtime.getRuntime()
    val heapUsed = (rt.totalMemory() - rt.freeMemory()) / 1048576
    val heapMax = rt.maxMemory() / 1048576
    val st = remember { Perf.stats(ctx) }
    val dm = ctx.resources.displayMetrics
    val rows = listOf(
        SRow("Performans modu", "Tasarruf: animasyon, cam efekti ve açılış animasyonu kapanır; yoklama aralığı uzar", if (ui.cfg.perf.intValue == 1) "Tasarruf" else "Normal") { ui.cfg.setPerf(1 - ui.cfg.perf.intValue) },
        SRow("Bu açılış (ilk kare)", "İşlem başlangıcından ilk ekran karesine", if (Perf.firstFrameMs > 0) "${Perf.firstFrameMs} ms" else "—") {},
        SRow("Ortalama açılış", "Kayıtlı ${st.third} açılışın ortalaması", if (st.third > 0) "${st.second} ms" else "—") {},
        SRow("Uygulama listesi yükleme", "Arka planda yüklenir, arayüzü bekletmez", if (Perf.appsMs > 0) "${Perf.appsMs} ms" else "…") {},
        SRow("Sistem RAM", ui.live.stats.ramText, "%$ram") {},
        SRow("HayalOS yığın belleği", "Kullanılan / üst sınır", "$heapUsed / $heapMax MB") {},
        SRow("Ekran", "${dm.widthPixels}×${dm.heightPixels} px", "${dm.densityDpi} dpi") {},
        SRow("Cihaz", deviceName(), "Android " + Build.VERSION.RELEASE) {}
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Performance Lab", "Gerçek ölçümler • son 3 dakikalık RAM grafiği", onBack)
        Panel(Modifier.fillMaxWidth().height(90.dp), "Sistem RAM kullanımı (%)") {
            Canvas(Modifier.fillMaxSize()) {
                if (hist.size > 1) {
                    val p = Path()
                    hist.forEachIndexed { i, v ->
                        val x = size.width * i / 59f
                        val y = size.height * (1f - v.coerceIn(0, 100) / 100f)
                        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                    }
                    drawPath(p, Brush.horizontalGradient(listOf(h.a, h.b)), style = Stroke(3.dp.toPx()))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        SettingsList(rows, Modifier.weight(1f))
    }
}

// ───────────────────────── TV Input Manager ─────────────────────────
@Composable
fun TvInputPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val inputs = remember {
        try {
            val m = ctx.getSystemService(Context.TV_INPUT_SERVICE) as? android.media.tv.TvInputManager
            m?.tvInputList?.filter { it.isPassthroughInput }?.map { i ->
                val state = try { when (m.getInputState(i.id)) { android.media.tv.TvInputManager.INPUT_STATE_CONNECTED -> "Bağlı"; android.media.tv.TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> "Bekleme"; else -> "Bağlı değil" } } catch (_: Exception) { "Bilinmiyor" }
                Triple(i.id, i.loadLabel(ctx)?.toString() ?: i.id, state)
            } ?: emptyList()
        } catch (_: Exception) { emptyList() }
    }
    val rows = if (inputs.isEmpty()) listOf(SRow("Giriş bulunamadı", "Bu cihaz TV Input Framework üzerinden HDMI/harici giriş bildirmiyor (ör. kutu/dongle). Giriş değiştirme yalnızca TV'lerde çalışır.", "—") {})
    else inputs.map { (id, label, state) ->
        SRow(label, "Durum: $state • OK ile bu girişe geç", "Geç") {
            try { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.media.tv.TvContract.buildChannelUriForPassthroughInput(id)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (_: Exception) { Toast.makeText(ctx, "Üretici bu girişe geçişe izin vermiyor", Toast.LENGTH_LONG).show() }
        }
    } + SRow("Sistem giriş seçici", "Android'in kendi giriş listesini açar", "Aç") { ui.system("android.settings.SETTINGS") }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("TV Input Manager", "Android TV Input Framework • yalnızca cihazın bildirdiği girişler", onBack)
        SettingsList(rows, Modifier.weight(1f))
    }
}

// ───────────────────────── Update Center ─────────────────────────
data class Release(val tag: String, val name: String, val body: String, val url: String, val date: String)

fun fetchLatestRelease(): Pair<Release?, String> {
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL("https://api.github.com/repos/cinarr/HayalOSLauncher/releases/latest").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000; readTimeout = 8000
            setRequestProperty("User-Agent", "HayalOS-UpdateCenter"); setRequestProperty("Accept", "application/vnd.github+json")
        }
        when (conn.responseCode) {
            200 -> {
                val j = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                Release(j.optString("tag_name"), j.optString("name"), j.optString("body"), j.optString("html_url"), j.optString("published_at").take(10)) to ""
            }
            404 -> null to "Henüz yayınlanmış (release) sürüm yok."
            else -> null to "Sunucu yanıtı: ${conn.responseCode}"
        }
    } catch (_: Exception) { null to "Bağlantı kurulamadı (internet gerekir)." } finally { conn?.disconnect() }
}

private fun verParts(v: String) = v.trim().trimStart('v', 'V').split('.', '-').mapNotNull { it.toIntOrNull() }
internal fun isNewer(remote: String, local: String): Boolean {
    val a = verParts(remote); val b = verParts(local)
    for (i in 0 until maxOf(a.size, b.size)) { val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }; if (x != y) return x > y }
    return false
}

@Composable
fun UpdateCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var nonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(nonce) { Updates.check() }
    val r = Updates.latest
    val rows = buildList {
        add(SRow("Yüklü sürüm", "HayalOS Launcher", BuildConfig.VERSION_NAME) {})
        when {
            Updates.checking && r == null -> add(SRow("Denetleniyor…", "GitHub sürümleri kontrol ediliyor", "…") {})
            r == null -> add(SRow("Yeni sürüm bilgisi yok", Updates.error.ifBlank { "Sürüm bilgisi alınamadı" }, "Yeniden dene") { nonce++ })
            else -> {
                val newer = Updates.hasNew()
                add(SRow(if (newer) "Yeni sürüm var: " + r.tag else "Güncelsin", (r.name.ifBlank { r.tag }) + " • " + r.date, if (newer) "İndir" else "Yeniden dene") { if (newer) openLink(ctx, r.url) else nonce++ })
                if (r.body.isNotBlank()) add(SRow("Değişiklik geçmişi", r.body.lines().filter { it.isNotBlank() }.take(6).joinToString(" • ").take(260), "") {})
            }
        }
        add(SRow("Otomatik denetim", "Açılışta ve 6 saatte bir sürüm sayfasına bakar; kişisel veri göndermez", if (ui.cfg.autoUpdate.value) "Açık" else "Kapalı") { ui.cfg.flip("autoUpdate", ui.cfg.autoUpdate) })
        if (Updates.lastCheck > 0) add(SRow("Son denetim", "Bu oturumda", agoText(Updates.lastCheck)) {})
        add(SRow("Güvenlik", "İndirme tarayıcıda açılır; kurulum onayını Android sistemi sorar. HayalOS APK'yı kendi başına kurmaz.", "") {})
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Update Center", "GitHub sürümleri • cinarr/HayalOSLauncher", onBack)
        SettingsList(rows, Modifier.weight(1f))
    }
}

// ───────────────────────── Secure ADB bilgisi ─────────────────────────
fun adbRows(ctx: Context, ui: UiCtx): List<SRow> {
    val adb = try { Settings.Global.getInt(ctx.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1 } catch (_: Exception) { false }
    val dev = try { Settings.Global.getInt(ctx.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1 } catch (_: Exception) { false }
    return listOf(
        SRow("Geliştirici seçenekleri", "Sistem durumu (salt okunur)", if (dev) "Açık" else "Kapalı") {},
        SRow("USB/ADB hata ayıklama", "Sistem durumu (salt okunur) • HayalOS bunu kendi başına değiştirmez", if (adb) "Açık" else "Kapalı") {},
        SRow("Geliştirici seçeneklerini aç", "Android'in kendi ekranı", "Aç") { ui.system(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) },
        SRow("Güvenlik ve kısıtlamalar", "Bilinmeyen kaynaklar ve uygulama izinleri için sistem ayarları", "Aç") { ui.system(Settings.ACTION_SECURITY_SETTINGS) }
    )
}

// ───────────────────────── Maç sonuçları kartı ─────────────────────────
@Composable
fun SportsPanel(ui: UiCtx, modifier: Modifier = Modifier) {
    val c = ui.cfg
    val lg = SportsLeagues[c.sportsLeague.intValue.coerceIn(0, SportsLeagues.size - 1)].first
    Panel(modifier, "Son maçlar • $lg", onClick = { c.cycle("sportsLeague", c.sportsLeague, SportsLeagues.size) }) {
        val m = ui.live.matches
        if (m.isEmpty()) Text(if (ui.live.matchesFailed) "Sonuç alınamadı (internet gerekir)" else "Yükleniyor…", color = Ink.muted, fontSize = 10.sp)
        else m.take(3).forEach {
            Text(it.home + "  " + it.hs + " - " + it.aws + "  " + it.away, color = Ink.text, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
