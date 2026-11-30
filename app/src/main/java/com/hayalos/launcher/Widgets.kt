package com.hayalos.launcher

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val trLocale = Locale("tr")

/** Ekranların ortak durumu ve eylemleri. */
class UiCtx(
    val cfg: Cfg, val store: Store, val live: Live,
    val apps: List<TvApp>,
    val open: (TvApp) -> Unit, val sheet: (TvApp) -> Unit,
    val go: (String) -> Unit, val goApps: (String) -> Unit,
    val system: (String) -> Unit
) {
    val city: City get() = Cities[cfg.city.intValue.coerceIn(0, Cities.size - 1)]
    val favorites = apps.filter { it.pkg in store.favorites }
    val recents = apps.filter { (store.last[it.pkg] ?: 0L) > 0L }.sortedByDescending { store.last[it.pkg] ?: 0L }.take(10)
    val top = apps.filter { (store.counts[it.pkg] ?: 0) > 0 }.sortedByDescending { store.counts[it.pkg] ?: 0 }.take(10)
    val dock: List<TvApp> = if (store.dock.isNotEmpty()) store.dock.mapNotNull { p -> apps.firstOrNull { it.pkg == p } }
    else (favorites + top + apps).distinctBy { it.pkg }.take(9)
}

@Composable
fun rememberNow(periodMs: Long): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(periodMs) { while (true) { now = System.currentTimeMillis(); delay(periodMs) } }
    return now
}

// ───────────────────────── Uygulama simgeleri ─────────────────────────
@Composable
fun AppTile(app: TvApp, ui: UiCtx, size: Dp = 48.dp, label: Boolean = true) {
    FocusBox(Modifier, RoundedCornerShape(14.dp), onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { f ->
        Column(Modifier.width(size + 12.dp).padding(horizontal = 4.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(app.icon, app.label, Modifier.size(size))
            if (label) Text(app.label, color = if (f) Ink.text else Ink.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun AppRowPanel(ui: UiCtx, title: String, list: List<TvApp>, empty: String, modifier: Modifier = Modifier, size: Dp = 40.dp, action: String? = null, onAction: (() -> Unit)? = null) {
    Panel(modifier, title, action, onAction) {
        if (list.isEmpty()) Text(empty, color = Ink.muted, fontSize = 10.sp)
        else LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) { items(list, key = { it.pkg }) { AppTile(it, ui, size) } }
    }
}

// ───────────────────────── Saat ─────────────────────────
@Composable
fun ClockBlock(ui: UiCtx, size: TextUnit, modifier: Modifier = Modifier, dateSize: TextUnit = 12.sp, shadow: Boolean = false) {
    val t = LocalTheme.current
    val now = rememberNow(10_000)
    val d = Date(now)
    val time = SimpleDateFormat(if (ui.cfg.clock24.value) "HH:mm" else "h:mm", trLocale).format(d)
    val date = SimpleDateFormat("d MMMM yyyy", trLocale).format(d) + "  " + SimpleDateFormat("EEEE", trLocale).format(d)
    val st = if (shadow) TextStyle(shadow = Shadow(Color(0x99000000), Offset(0f, 2f), 8f)) else TextStyle.Default
    Column(modifier) {
        Text(time, color = Ink.text, fontSize = size, fontWeight = t.clockWeight, style = st, lineHeight = size)
        if (ui.cfg.showDate.value) Text(date, color = Ink.text.copy(alpha = 0.9f), fontSize = dateSize, style = st)
    }
}

// ───────────────────────── Hava durumu ─────────────────────────
@Composable
fun WeatherPanel(ui: UiCtx, modifier: Modifier = Modifier, forecast: Boolean = false) {
    val h = LocalTheme.current.hues
    val w = ui.live.weather
    Panel(modifier) {
        if (w == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Public, null, tint = Ink.muted, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(if (ui.live.weatherFailed) "Hava verisi alınamadı" else "Hava yükleniyor…", color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(ui.city.name + " • internet gerekir", color = Ink.muted, fontSize = 9.sp)
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(wxIcon(w.code), null, tint = h.a, modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(w.temp.toString() + "°C", color = Ink.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(wxText(w.code), color = Ink.text, fontSize = 10.sp)
                    Text(ui.city.name + " • nem %" + w.humidity + " • " + w.wind + " km/s", color = Ink.muted, fontSize = 8.sp, maxLines = 1)
                }
            }
            if (forecast && w.days.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    w.days.drop(1).take(5).forEach { d ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(d.label, color = Ink.muted, fontSize = 8.sp)
                            Icon(wxIcon(d.code), null, tint = h.a, modifier = Modifier.size(14.dp))
                            Text(d.max.toString() + "°", color = Ink.text, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────── Namaz vakitleri ─────────────────────────
@Composable
fun PrayerPanel(ui: UiCtx, modifier: Modifier = Modifier, list: Boolean = false) {
    val h = LocalTheme.current.hues
    val now = rememberNow(1000)
    val city = ui.city
    val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    val today = remember(city, day) { Prayer.times(city, Calendar.getInstance()) }
    val next = Prayer.next(city, now)
    Panel(modifier, "Namaz vakitleri") {
        if (list) {
            today.forEach { p ->
                val isNext = next != null && p.millis == next.millis
                Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                    Text(p.name, color = if (isNext) h.a else Ink.muted, fontSize = 10.sp, modifier = Modifier.weight(1f), fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal)
                    Text(Prayer.fmt(p.millis), color = if (isNext) h.a else Ink.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else if (next != null) {
            Text(next.name + " • " + city.name, color = Ink.muted, fontSize = 9.sp)
            Text(Prayer.fmt(next.millis), color = Ink.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Kalan süre: " + Prayer.remaining(next.millis, now), color = h.a, fontSize = 10.sp)
        } else Text("Vakit hesaplanamadı", color = Ink.muted, fontSize = 10.sp)
    }
}

// ───────────────────────── Sistem durumu ─────────────────────────
@Composable
fun MiniRing(pct: Int, label: String, size: Dp = 52.dp) {
    val h = LocalTheme.current.hues
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val sw = 5.dp.toPx()
                val tl = Offset(sw / 2, sw / 2); val sz = Size(this.size.width - sw, this.size.height - sw)
                drawArc(color = Ink.line, startAngle = -90f, sweepAngle = 360f, useCenter = false, topLeft = tl, size = sz, style = Stroke(sw))
                drawArc(brush = Brush.linearGradient(listOf(h.a, h.b)), startAngle = -90f, sweepAngle = 360f * pct.coerceIn(0, 100) / 100f, useCenter = false, topLeft = tl, size = sz, style = Stroke(sw, cap = StrokeCap.Round))
            }
            Text("%$pct", color = Ink.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, color = Ink.muted, fontSize = 8.sp)
    }
}

@Composable
fun SystemPanel(ui: UiCtx, modifier: Modifier = Modifier) {
    val s = ui.live.stats
    val b = ui.live.battery
    Panel(modifier, "Sistem durumu") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            MiniRing(s.ramPct, "RAM")
            MiniRing(s.storagePct, "Depolama")
            if (b != null) MiniRing(b, "Pil") else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(if (s.netOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, null, tint = LocalTheme.current.hues.a, modifier = Modifier.size(24.dp))
                Text(s.net, color = Ink.muted, fontSize = 8.sp)
            }
        }
    }
}

// ───────────────────────── Medya ─────────────────────────
@Composable
fun MediaPanel(ui: UiCtx, modifier: Modifier = Modifier) {
    val h = LocalTheme.current.hues
    val m = ui.live.media
    Panel(modifier, "Şu an çalıyor") {
        when {
            !ui.live.mediaPermission -> {
                Text("Medya bilgisi için bildirim erişimi gerekir.", color = Ink.muted, fontSize = 9.sp)
                Spacer(Modifier.height(4.dp))
                GlassButton("İzin ver", Icons.Rounded.Notifications) { ui.system("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS") }
            }
            m == null -> Text("Çalan medya yok.", color = Ink.muted, fontSize = 10.sp)
            else -> Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(Ink.glass)) {
                    if (m.art != null) Image(m.art, null, Modifier.fillMaxSize())
                    else Icon(Icons.Rounded.ViewInAr, null, tint = h.a, modifier = Modifier.align(Alignment.Center).size(22.dp))
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.title, color = Ink.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (m.artist.isBlank()) m.app else m.artist + " • " + m.app, color = Ink.muted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MiniIcon(Icons.Rounded.SkipPrevious) { try { m.controller.transportControls.skipToPrevious() } catch (_: Exception) {} }
                        MiniIcon(if (m.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow) {
                            try { if (m.playing) m.controller.transportControls.pause() else m.controller.transportControls.play() } catch (_: Exception) {}
                        }
                        MiniIcon(Icons.Rounded.SkipNext) { try { m.controller.transportControls.skipToNext() } catch (_: Exception) {} }
                    }
                }
            }
        }
    }
}

@Composable
fun MiniIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    FocusBox(Modifier.size(26.dp), CircleShape, onClick = onClick) { f ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (f) h.a else Ink.text, modifier = Modifier.size(15.dp))
        }
    }
}

// ───────────────────────── Hızlı erişim ─────────────────────────
@Composable
fun QuickPanel(ui: UiCtx, modifier: Modifier = Modifier) {
    Panel(modifier, "Hızlı erişim") {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GlassButton("Wi‑Fi", Icons.Rounded.Wifi, Modifier.weight(1f)) { ui.system(Settings.ACTION_WIFI_SETTINGS) }
            GlassButton("Bluetooth", Icons.Rounded.Bluetooth, Modifier.weight(1f)) { ui.system(Settings.ACTION_BLUETOOTH_SETTINGS) }
        }
        Spacer(Modifier.height(5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            GlassButton("Ekran", Icons.Rounded.Tune, Modifier.weight(1f)) { ui.system(Settings.ACTION_DISPLAY_SETTINGS) }
            GlassButton("Ses", Icons.Rounded.VolumeUp, Modifier.weight(1f)) { ui.system(Settings.ACTION_SOUND_SETTINGS) }
        }
    }
}

// ───────────────────────── Durum simgeleri ─────────────────────────
@Composable
fun StatusIcons(ui: UiCtx) {
    val h = LocalTheme.current.hues
    val s = ui.live.stats
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(if (s.netOn) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, null, tint = if (s.netOn) h.a else Ink.muted, modifier = Modifier.size(18.dp))
        ui.live.bluetooth?.let { on -> Icon(if (on) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled, null, tint = if (on) h.a else Ink.muted, modifier = Modifier.size(18.dp)) }
        if (ui.live.usb > 0) Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Usb, null, tint = h.a, modifier = Modifier.size(18.dp)); Text(ui.live.usb.toString(), color = Ink.text, fontSize = 10.sp)
        }
        ui.live.battery?.let { b -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.BatteryStd, null, tint = if (ui.live.charging) h.c else h.a, modifier = Modifier.size(18.dp)); Text("%$b", color = Ink.text, fontSize = 10.sp)
        } }
        FocusBox(Modifier.size(30.dp), CircleShape, onClick = { ui.go("notif") }) { f ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Notifications, null, tint = if (f) h.a else Ink.text, modifier = Modifier.size(17.dp))
                if (ui.live.notifCount > 0) Box(Modifier.align(Alignment.TopEnd).size(12.dp).clip(CircleShape).background(Color(0xFFFF4D5E)), contentAlignment = Alignment.Center) {
                    Text(if (ui.live.notifCount > 9) "9+" else ui.live.notifCount.toString(), color = Color.White, fontSize = 7.sp)
                }
            }
        }
        FocusBox(Modifier.size(30.dp), CircleShape, onClick = { ui.go("settings") }) { f ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Settings, null, tint = if (f) h.a else Ink.text, modifier = Modifier.size(17.dp)) }
        }
    }
}

@Composable
fun ThemeChip(ui: UiCtx) {
    val t = LocalTheme.current
    GlassButton(t.title.lowercase().replaceFirstChar { it.uppercase() } + " ▾", Icons.Rounded.Dashboard) { ui.cfg.cycle("theme", ui.cfg.theme, Themes.size) }
}

@Composable
fun TopInfoBar(ui: UiCtx, modifier: Modifier = Modifier, showTheme: Boolean = true) {
    val h = LocalTheme.current.hues
    val w = ui.live.weather
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (ui.cfg.wClock.value) ClockBlock(ui, 26.sp, dateSize = 9.sp)
        Spacer(Modifier.width(14.dp))
        if (ui.cfg.wWeather.value && w != null) {
            Icon(wxIcon(w.code), null, tint = h.a, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(5.dp))
            Column { Text(w.temp.toString() + "°C", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.Bold); Text(ui.city.name, color = Ink.muted, fontSize = 8.sp) }
        }
        Spacer(Modifier.weight(1f))
        StatusIcons(ui)
        if (showTheme) { Spacer(Modifier.width(10.dp)); ThemeChip(ui) }
    }
}

// ───────────────────────── Dock ─────────────────────────
@Composable
fun DockBar(ui: UiCtx, modifier: Modifier = Modifier, size: Dp = 38.dp) {
    val t = LocalTheme.current
    val shape = if (t.dockPill) RoundedCornerShape(40.dp) else t.shape()
    val g = LocalGlass.current
    Row(
        modifier.clip(shape).background(t.panelFill.copy(alpha = (t.panelFill.alpha * g).coerceIn(0.05f, 0.97f)))
            .then(Modifier.background(Brush.horizontalGradient(listOf(t.hues.a.copy(alpha = 0.06f), t.hues.b.copy(alpha = 0.10f)))))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            items(ui.dock, key = { it.pkg }) { AppTile(it, ui, size, label = false) }
        }
        GlassButton("Tümü", Icons.Rounded.Apps) { ui.goApps("Tümü") }
    }
}

// ───────────────────────── Kenar menüsü ─────────────────────────
@Composable
fun Sidebar(ui: UiCtx, current: String, modifier: Modifier = Modifier) {
    val t = LocalTheme.current
    val items = listOf(
        Triple("Ana ekran", Icons.Rounded.Home, "home"),
        Triple("Uygulamalar", Icons.Rounded.Apps, "apps"),
        Triple("Widget'lar", Icons.Rounded.Dashboard, "widgets"),
        Triple("Orbit", Icons.Rounded.Public, "orbit"),
        Triple("Favoriler", Icons.Rounded.Star, "fav"),
        Triple("Son kullanılanlar", Icons.Rounded.History, "recent"),
        Triple("Kontrol merkezi", Icons.Rounded.Tune, "control"),
        Triple("Ayarlar", Icons.Rounded.Settings, "settings")
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HLogo(46.dp)
            Spacer(Modifier.width(6.dp))
            Column {
                Text("HAYALOS", color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("COSMIC INFINITY", color = t.hues.a, fontSize = 6.sp, letterSpacing = 1.5.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        items.forEach { (title, icon, id) ->
            GlassButton(title, icon, Modifier.fillMaxWidth(), selected = current == id) {
                when (id) {
                    "fav" -> ui.goApps("Favoriler")
                    "recent" -> ui.goApps("Son kullanılan")
                    else -> ui.go(id)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Panel(Modifier.fillMaxWidth(), pad = 8.dp) {
            Text(deviceName(), color = Ink.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Android " + Build.VERSION.RELEASE + " • API " + Build.VERSION.SDK_INT, color = Ink.muted, fontSize = 8.sp)
        }
    }
}
