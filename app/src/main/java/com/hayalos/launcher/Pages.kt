package com.hayalos.launcher

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hayalos.launcher.service.HayalNotificationListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private val tr = Locale("tr")

// ───────────────────────── Açılış ─────────────────────────
@Composable
fun BootScreen() {
    val h = LocalHues.current
    val inf = rememberInfiniteTransition(label = "boot")
    val a = inf.animateFloat(0f, 360f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "bootAngle")
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 3.dp.toPx()
                val sz = Size(size.width - sw * 2, size.height - sw * 2)
                drawArc(brush = Brush.linearGradient(listOf(h.a, h.b)), startAngle = a.value, sweepAngle = 250f, useCenter = false, topLeft = Offset(sw, sw), size = sz, style = Stroke(sw, cap = StrokeCap.Round))
                drawArc(color = h.c.copy(alpha = 0.7f), startAngle = -a.value * 1.5f, sweepAngle = 70f, useCenter = false, topLeft = Offset(sw * 6, sw * 6), size = Size(size.width - sw * 12, size.height - sw * 12), style = Stroke(sw, cap = StrokeCap.Round))
            }
            Text("H", color = Ink.text, fontSize = 52.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(22.dp))
        Text("HAYALOS", color = Ink.text, fontSize = 28.sp, letterSpacing = 9.sp, fontWeight = FontWeight.Bold)
        Text("O R B I T", color = h.a, fontSize = 11.sp, letterSpacing = 6.sp)
    }
}

@Composable
private fun PageHeader(title: String, subtitle: String, onBack: () -> Unit, right: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(title, color = Ink.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Ink.muted, fontSize = 12.sp)
        }
        Spacer(Modifier.weight(1f))
        right()
        Spacer(Modifier.width(10.dp))
        GlassButton("Ana ekran", Icons.Rounded.Home, onClick = onBack)
    }
}

@Composable
private fun StatusChip(icon: ImageVector, text: String, on: Boolean = true) {
    val h = LocalHues.current
    Row(
        Modifier.clip(CircleShape).background(Ink.glass).padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (on) h.a else Ink.muted, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = Ink.text, fontSize = 11.sp, maxLines = 1)
    }
}

// ───────────────────────── Ana ekran ─────────────────────────
@Composable
fun HomePage(
    cfg: Cfg, store: Store, ring: List<TvApp>, scene: Scene, onScene: (Scene) -> Unit,
    turn: Int, onTurn: (Int) -> Unit, stats: Stats,
    onOpen: (TvApp) -> Unit, onSheet: (TvApp) -> Unit, onPage: (String) -> Unit, onInfo: (TvApp) -> Unit, onRemove: (TvApp) -> Unit
) {
    val h = LocalHues.current
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(120); try { fr.requestFocus() } catch (_: Exception) {} }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(5000) } }
    val time = SimpleDateFormat(if (cfg.clock24.value) "HH:mm" else "h:mm a", tr).format(Date(now))
    val date = SimpleDateFormat("EEEE, d MMMM", tr).format(Date(now))

    val sel = if (ring.isEmpty()) null else ring[Math.floorMod(turn, ring.size)]
    val visible = intArrayOf(5, 7, 9)[cfg.orbitCount.intValue.coerceIn(0, 2)]
    val curve = intArrayOf(0, 8, 14)[cfg.curve.intValue.coerceIn(0, 2)]
    val iconDp = intArrayOf(84, 104, 124)[cfg.iconSize.intValue.coerceIn(0, 2)]

    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 22.dp)) {
        // Üst şerit
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(time, color = Ink.text, fontSize = 40.sp, fontWeight = FontWeight.Light)
                if (cfg.showDate.value) Text(date.uppercase(tr), color = h.a, fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            if (cfg.showStats.value) {
                StatusChip(if (stats.netOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, stats.net, stats.netOn)
                Spacer(Modifier.width(8.dp))
                StatusChip(Icons.Rounded.Memory, "RAM %" + stats.ramPct)
                Spacer(Modifier.width(14.dp))
            }
            IconBtn(Icons.Rounded.Search) { onPage("search") }
            Spacer(Modifier.width(8.dp))
            IconBtn(Icons.Rounded.Notifications) { onPage("notif") }
            Spacer(Modifier.width(8.dp))
            IconBtn(Icons.Rounded.Dashboard) { onPage("panel") }
            Spacer(Modifier.width(8.dp))
            IconBtn(Icons.Rounded.Settings) { onPage("settings") }
        }

        // Orbit
        OrbitCarousel(
            apps = ring, turn = turn, onTurn = onTurn, onLaunch = onOpen,
            visible = visible, curveDp = curve, iconDp = iconDp, animate = cfg.anim.value,
            focusRequester = fr, modifier = Modifier.weight(1f).fillMaxWidth()
        )

        // Seçili uygulama paneli
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            if (sel != null) {
                Column(Modifier.weight(1f)) {
                    Text(sel.label, color = Ink.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val c = store.counts[sel.pkg] ?: 0
                    Text(sel.kind.label + " • " + c + " açılış" + (if (sel.pkg in store.favorites) " • ★ Favori" else ""), color = Ink.muted, fontSize = 11.sp)
                }
                GlassButton("Aç", Icons.Rounded.PlayArrow) { onOpen(sel) }
                Spacer(Modifier.width(6.dp))
                val fav = sel.pkg in store.favorites
                GlassButton(if (fav) "Favoriden çıkar" else "Favori", if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder) { store.toggleFav(sel.pkg) }
                Spacer(Modifier.width(6.dp))
                GlassButton("Gizle", Icons.Rounded.VisibilityOff) { store.toggleHidden(sel.pkg) }
                Spacer(Modifier.width(6.dp))
                GlassButton("Bilgi", Icons.Rounded.Info) { onInfo(sel) }
                Spacer(Modifier.width(6.dp))
                GlassButton("Kaldır", Icons.Rounded.Delete) { onRemove(sel) }
            } else {
                Text(if (scene == Scene.FAV) "Henüz favori yok. Bir uygulamada Favori'ye bas." else "Bu sahnede gösterilecek uygulama yok.", color = Ink.muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(12.dp))

        // Sahneler
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("SAHNE", color = Ink.muted, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.padding(end = 6.dp))
            Scene.values().forEach { s -> GlassButton(s.title, s.icon, selected = s == scene) { onScene(s) } }
            Spacer(Modifier.weight(1f))
            GlassButton("Tüm uygulamalar", Icons.Rounded.Apps) { onPage("apps") }
        }
    }
}

// ───────────────────────── Uygulama menüsü ─────────────────────────
@Composable
fun AppSheet(
    app: TvApp, isFav: Boolean, onDismiss: () -> Unit, onOpen: () -> Unit, onFav: () -> Unit,
    onHide: () -> Unit, onInfo: () -> Unit, onRemove: () -> Unit
) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(80); try { fr.requestFocus() } catch (_: Exception) {} }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.width(340.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xF2101828)).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(app.icon, null, Modifier.size(64.dp))
            Text(app.label, color = Ink.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            GlassButton("Aç", Icons.Rounded.PlayArrow, Modifier.fillMaxWidth().focusRequester(fr), onClick = onOpen)
            GlassButton(if (isFav) "Favorilerden çıkar" else "Favorilere ekle", if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder, Modifier.fillMaxWidth(), onClick = onFav)
            GlassButton("Gizle", Icons.Rounded.VisibilityOff, Modifier.fillMaxWidth(), onClick = onHide)
            GlassButton("Uygulama bilgisi", Icons.Rounded.Info, Modifier.fillMaxWidth(), onClick = onInfo)
            GlassButton("Kaldır", Icons.Rounded.Delete, Modifier.fillMaxWidth(), onClick = onRemove)
        }
    }
}

// ───────────────────────── Tüm uygulamalar ─────────────────────────
@Composable
fun AppsPage(cfg: Cfg, store: Store, apps: List<TvApp>, onOpen: (TvApp) -> Unit, onSheet: (TvApp) -> Unit, onBack: () -> Unit) {
    val h = LocalHues.current
    val sortNames = listOf("Alfabetik", "En çok kullanılan", "Son kullanılan")
    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 22.dp)) {
        PageHeader("Tüm uygulamalar", apps.size.toString() + " uygulama • uzun bas veya menü için seç", onBack) {
            GlassButton("Sıralama: " + sortNames[cfg.sort.intValue.coerceIn(0, 2)], Icons.Rounded.Tune) { cfg.cycle("sort", cfg.sort, 3) }
        }
        if (apps.isEmpty()) Text("Listelenecek uygulama bulunamadı.", color = Ink.muted)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(128.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp)
        ) {
            items(apps, key = { it.pkg }) { app ->
                FocusBox(Modifier.fillMaxWidth().aspectRatio(1.05f), RoundedCornerShape(20.dp), onLongClick = { onSheet(app) }, onClick = { onOpen(app) }) { f ->
                    Column(Modifier.fillMaxSize().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Image(app.icon, null, Modifier.size(54.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(app.label, color = if (f) Ink.text else Ink.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                    if (app.pkg in store.favorites) Icon(Icons.Rounded.Star, null, tint = h.a, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(14.dp))
                }
            }
        }
    }
}

// ───────────────────────── Cihaz paneli ─────────────────────────
@Composable
fun PanelPage(store: Store, apps: List<TvApp>, stats: Stats, onOpen: (TvApp) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val h = LocalHues.current
    val top = apps.filter { (store.counts[it.pkg] ?: 0) > 0 }.sortedByDescending { store.counts[it.pkg] ?: 0 }.take(8)
    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 22.dp).verticalScroll(rememberScrollState())) {
        PageHeader("Cihaz paneli", deviceName() + " • Android " + Build.VERSION.RELEASE, onBack)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Ink.glass).padding(18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Gauge(stats.ramPct, "Bellek", stats.ramText)
            Gauge(stats.storagePct, "Depolama", stats.storageText)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.height(140.dp)) {
                Icon(if (stats.netOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, null, tint = if (stats.netOn) h.a else Ink.muted, modifier = Modifier.size(46.dp))
                Spacer(Modifier.height(8.dp))
                Text(stats.net, color = Ink.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Ağ durumu", color = Ink.muted, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("HIZLI ERİŞİM", color = Ink.muted, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Wi‑Fi", Icons.Rounded.Wifi) { openSys(ctx, Settings.ACTION_WIFI_SETTINGS) }
            GlassButton("Bluetooth", Icons.Rounded.Bluetooth) { openSys(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) }
            GlassButton("Ekran", Icons.Rounded.Tune) { openSys(ctx, Settings.ACTION_DISPLAY_SETTINGS) }
            GlassButton("Ses", Icons.Rounded.VolumeUp) { openSys(ctx, Settings.ACTION_SOUND_SETTINGS) }
            GlassButton("Android ayarları", Icons.Rounded.Settings) { openSys(ctx, Settings.ACTION_SETTINGS) }
        }
        Spacer(Modifier.height(18.dp))
        Text("EN ÇOK KULLANILAN", color = Ink.muted, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        if (top.isEmpty()) Text("Uygulama açtıkça burada görünecek.", color = Ink.muted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            top.forEach { app ->
                FocusBox(Modifier.size(86.dp), RoundedCornerShape(18.dp), onClick = { onOpen(app) }) { _ ->
                    Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Image(app.icon, null, Modifier.size(40.dp))
                        Text((store.counts[app.pkg] ?: 0).toString() + "×", color = Ink.muted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

// ───────────────────────── Arama ─────────────────────────
@Composable
fun SearchPage(apps: List<TvApp>, onOpen: (TvApp) -> Unit, onSheet: (TvApp) -> Unit, onBack: () -> Unit) {
    val h = LocalHues.current
    var q by remember { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(150); try { fr.requestFocus() } catch (_: Exception) {} }
    val results = if (q.isBlank()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 22.dp)) {
        PageHeader("Ara", "Uygulama adını yaz", onBack)
        OutlinedTextField(
            value = q, onValueChange = { q = it }, singleLine = true,
            modifier = Modifier.fillMaxWidth(0.6f).focusRequester(fr),
            placeholder = { Text("Uygulama ara…") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Ink.text, unfocusedTextColor = Ink.text,
                focusedBorderColor = h.a, unfocusedBorderColor = Ink.line, cursorColor = h.a,
                focusedPlaceholderColor = Ink.muted, unfocusedPlaceholderColor = Ink.muted,
                focusedLeadingIconColor = h.a, unfocusedLeadingIconColor = Ink.muted
            )
        )
        Spacer(Modifier.height(14.dp))
        if (results.isEmpty()) Text("Sonuç yok.", color = Ink.muted)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(128.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp)
        ) {
            items(results, key = { it.pkg }) { app ->
                FocusBox(Modifier.fillMaxWidth().aspectRatio(1.05f), RoundedCornerShape(20.dp), onLongClick = { onSheet(app) }, onClick = { onOpen(app) }) { f ->
                    Column(Modifier.fillMaxSize().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Image(app.icon, null, Modifier.size(54.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(app.label, color = if (f) Ink.text else Ink.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// ───────────────────────── Bildirimler ─────────────────────────
@Composable
fun NotifPage(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf(HayalNotificationListener.items.toList()) }
    LaunchedEffect(Unit) { while (true) { list = HayalNotificationListener.items.toList(); delay(1500) } }
    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 22.dp)) {
        PageHeader("Bildirim merkezi", "Yalnızca izin verirsen ve bu cihazda tutulur", onBack) {
            GlassButton("Bildirim erişimi", Icons.Rounded.Notifications) { openSys(ctx, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS") }
        }
        if (list.isEmpty()) Text("Henüz bildirim yok. Bildirimleri görmek için HayalOS'a bildirim erişimi ver.", color = Ink.muted, fontSize = 13.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list, key = { it.key }) { n ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink.glass).padding(14.dp)) {
                    Text(n.title, color = Ink.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(n.body, color = Ink.muted, fontSize = 12.sp)
                    Text(n.packageName, color = LocalHues.current.a, fontSize = 9.sp)
                }
            }
        }
    }
}

// ───────────────────────── Ayarlar ─────────────────────────
private data class SRow(val title: String, val desc: String, val value: String, val onClick: () -> Unit)

@Composable
fun SettingsPage(cfg: Cfg, store: Store, apps: List<TvApp>, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val tabs = listOf("Görünüm", "Orbit", "Uygulamalar", "Sistem")
    var tab by remember { mutableStateOf(0) }
    fun onOff(b: Boolean) = if (b) "Açık" else "Kapalı"
    val bgNames = listOf("Aurora", "Yıldız tozu", "OLED siyah")
    val countNames = listOf("5 uygulama", "7 uygulama", "9 uygulama")
    val curveNames = listOf("Düz", "Orta", "Derin")
    val sizeNames = listOf("Küçük", "Orta", "Büyük")
    val sortNames = listOf("Alfabetik", "En çok kullanılan", "Son kullanılan")

    val rows: List<SRow> = when (tab) {
        0 -> listOf(
            SRow("Renk paleti", "Ana vurgu renkleri", Palettes[cfg.palette.intValue.coerceIn(0, Palettes.size - 1)].name) { cfg.cycle("palette", cfg.palette, Palettes.size) },
            SRow("Sahneye göre renk", "Sinema, Oyun, Müzik sahnelerinde renkler değişir", onOff(cfg.sceneColors.value)) { cfg.flip("sceneColors", cfg.sceneColors) },
            SRow("Arka plan", "Aurora ışıkları, yıldız tozu veya saf siyah", bgNames[cfg.bg.intValue.coerceIn(0, 2)]) { cfg.cycle("bg", cfg.bg, 3) },
            SRow("Animasyonlar", "Kapatınca düşük donanımlı cihazlarda daha akıcı olur", onOff(cfg.anim.value)) { cfg.flip("anim", cfg.anim) },
            SRow("Açılış animasyonu", "HayalOS açılırken logo gösterilir", onOff(cfg.boot.value)) { cfg.flip("boot", cfg.boot) },
            SRow("24 saat biçimi", "Kapalıyken 12 saat (AM/PM)", onOff(cfg.clock24.value)) { cfg.flip("clock24", cfg.clock24) },
            SRow("Tarihi göster", "Saatin altında gün ve tarih", onOff(cfg.showDate.value)) { cfg.flip("showDate", cfg.showDate) },
            SRow("Durum çipleri", "Ağ ve bellek bilgisi üst şeritte", onOff(cfg.showStats.value)) { cfg.flip("showStats", cfg.showStats) }
        )
        1 -> listOf(
            SRow("Yörüngede görünen", "Aynı anda görünen uygulama sayısı", countNames[cfg.orbitCount.intValue.coerceIn(0, 2)]) { cfg.cycle("orbitCount", cfg.orbitCount, 3) },
            SRow("Yay eğimi", "Yörüngenin kavis derinliği", curveNames[cfg.curve.intValue.coerceIn(0, 2)]) { cfg.cycle("curve", cfg.curve, 3) },
            SRow("Simge boyutu", "Yörüngedeki kart boyutu", sizeNames[cfg.iconSize.intValue.coerceIn(0, 2)]) { cfg.cycle("iconSize", cfg.iconSize, 3) },
            SRow("Sıralama", "Uygulamaların diziliş sırası", sortNames[cfg.sort.intValue.coerceIn(0, 2)]) { cfg.cycle("sort", cfg.sort, 3) },
            SRow("Favoriler önde", "Favori uygulamalar yörüngenin başında", onOff(cfg.favFirst.value)) { cfg.flip("favFirst", cfg.favFirst) }
        )
        2 -> {
            val hiddenApps = apps.filter { it.pkg in store.hidden }
            val base = listOf(
                SRow("Kullanım geçmişini sıfırla", "Açılış sayaçlarını siler", "Sıfırla") { store.clearUsage() },
                SRow("Favorileri temizle", store.favorites.size.toString() + " favori uygulama", "Temizle") { store.clearFavorites() }
            )
            base + hiddenApps.map { a -> SRow(a.label, "Gizli uygulama", "Göster") { store.toggleHidden(a.pkg) } }
        }
        else -> listOf(
            SRow("Varsayılan ana ekran", "HayalOS'u ana ekran olarak seç", "Aç") { openSys(ctx, Settings.ACTION_HOME_SETTINGS) },
            SRow("Wi‑Fi", "Ağ ayarları", "Aç") { openSys(ctx, Settings.ACTION_WIFI_SETTINGS) },
            SRow("Bluetooth", "Kumanda ve kulaklık eşleştirme", "Aç") { openSys(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) },
            SRow("Ekran", "Çözünürlük ve görüntü", "Aç") { openSys(ctx, Settings.ACTION_DISPLAY_SETTINGS) },
            SRow("Ses", "Ses ve çıkış aygıtı", "Aç") { openSys(ctx, Settings.ACTION_SOUND_SETTINGS) },
            SRow("Uygulamalar", "Android uygulama yöneticisi", "Aç") { openSys(ctx, Settings.ACTION_APPLICATION_SETTINGS) },
            SRow("Bildirim erişimi", "Bildirim merkezi için izin", "Aç") { openSys(ctx, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS") },
            SRow("Tüm Android ayarları", "Sistem ayarlarını aç", "Aç") { openSys(ctx, Settings.ACTION_SETTINGS) },
            SRow("HayalOS ayarlarını sıfırla", "Tüm görünüm tercihlerini varsayılana döndürür", "Sıfırla") { cfg.reset() },
            SRow("Sürüm", deviceName() + " • Android " + Build.VERSION.RELEASE, "HayalOS Orbit 2.0") {}
        )
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 22.dp)) {
        PageHeader("Ayarlar", "HayalOS Orbit deneyimini düzenle", onBack)
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(200.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { i, t ->
                    GlassButton(t, if (i == 0) Icons.Rounded.Tune else if (i == 1) Icons.Rounded.Apps else if (i == 2) Icons.Rounded.Visibility else Icons.Rounded.Settings, Modifier.fillMaxWidth(), selected = tab == i) { tab = i }
                }
            }
            Spacer(Modifier.width(20.dp))
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows) { r ->
                    FocusBox(Modifier.fillMaxWidth(), RoundedCornerShape(16.dp), onClick = r.onClick) { f ->
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.title, color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(r.desc, color = Ink.muted, fontSize = 11.sp)
                            }
                            Text(r.value, color = if (f) LocalHues.current.a else Ink.muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
