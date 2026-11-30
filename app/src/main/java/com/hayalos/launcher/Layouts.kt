package com.hayalos.launcher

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeLayout(ui: UiCtx, theme: AppTheme) {
    when (theme.id) {
        "obsidian" -> ObsidianHome(ui)
        "cyber" -> CyberHome(ui)
        "quantum" -> QuantumHome(ui)
        "nebula" -> NebulaHome(ui)
        else -> CosmicHome(ui)
    }
}

private fun greeting(): String {
    val h = SimpleDateFormat("H", Locale.US).format(Date()).toInt()
    return when { h < 6 -> "İyi geceler"; h < 12 -> "Günaydın"; h < 18 -> "İyi günler"; else -> "İyi akşamlar" }
}

private val noFav = "Henüz favori yok. Bir uygulamaya uzun bas veya Menü tuşuna bas."
private val noRecent = "Uygulama açtıkça burada görünür."

// ───────────── COSMIC INFINITY ─────────────
@Composable
private fun CosmicHome(ui: UiCtx) {
    val c = ui.cfg
    Row(Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Sidebar(ui, "home", Modifier.width(146.dp).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) { Spacer(Modifier.weight(1f)); StatusIcons(ui) }
            Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (c.wClock.value) ClockBlock(ui, 50.sp, Modifier.weight(1.3f), 12.sp)
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(0.9f).fillMaxHeight())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1.1f).fillMaxHeight())
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroBanner("Dünyaların ötesinde yeni bir deneyim", "BEYOND THE SCREEN", "Keşfet", { ui.goApps("Tümü") }, Modifier.weight(2.2f).fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.wMedia.value) MediaPanel(ui, Modifier.fillMaxWidth().weight(1f))
                    if (c.wQuick.value) QuickPanel(ui, Modifier.fillMaxWidth())
                }
            }
            if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(60.dp), 40.dp)
            Row(Modifier.fillMaxWidth().height(94.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
                if (c.wRecent.value) AppRowPanel(ui, "Son uygulamalar", ui.recents, noRecent, Modifier.weight(1.2f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Son kullanılan") }
                if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1.2f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Favoriler") }
            }
        }
    }
}

// ───────────── OBSIDIAN LUXURY ─────────────
@Composable
private fun ObsidianHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(horizontal = 34.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HLogo(34.dp); Spacer(Modifier.width(8.dp))
            Text("HAYALOS", color = h.a, fontSize = 12.sp, letterSpacing = 6.sp)
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(10.dp)); ThemeChip(ui)
        }
        Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (c.wClock.value) ClockBlock(ui, 104.sp, Modifier.fillMaxWidth(), 13.sp)
            Text(greeting() + ".", color = h.a, fontSize = 13.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.width(210.dp))
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.width(210.dp))
            }
        }
        Row(Modifier.fillMaxWidth().height(112.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1f).fillMaxHeight(), 46.dp)
            if (c.wRecent.value) AppRowPanel(ui, "Son kullanılanlar", ui.recents, noRecent, Modifier.weight(1f).fillMaxHeight(), 46.dp)
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(58.dp), 38.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
            GlassButton("Uygulamalar", Icons.Rounded.Apps) { ui.goApps("Tümü") }
            GlassButton("Widget'lar", Icons.Rounded.Dashboard) { ui.go("widgets") }
            GlassButton("Kontrol merkezi", Icons.Rounded.Tune) { ui.go("control") }
            GlassButton("Ayarlar", Icons.Rounded.Settings) { ui.go("settings") }
        }
    }
}

// ───────────── CYBER DIMENSION ─────────────
@Composable
private fun CyberHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Sidebar(ui, "home", Modifier.width(142.dp).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TopInfoBar(ui, Modifier.fillMaxWidth().height(40.dp))
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(2.3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.fillMaxWidth().weight(1f).padding(start = 6.dp), verticalArrangement = Arrangement.Center) {
                        Text("HAYALOS", color = Ink.text, fontSize = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                        Text("BEYOND THE SCREEN", color = h.a, fontSize = 13.sp, letterSpacing = 4.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Panel(Modifier.fillMaxWidth(), greeting() + "!", "Tümü", { ui.goApps("Tümü") }) {
                        val list = (ui.favorites + ui.top + ui.apps).distinctBy { it.pkg }.take(12)
                        if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
                        else LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(list, key = { it.pkg }) { AppTile(it, ui, 46.dp) }
                        }
                    }
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.wWeather.value) WeatherPanel(ui, Modifier.fillMaxWidth(), forecast = true)
                    if (c.wPrayer.value) PrayerPanel(ui, Modifier.fillMaxWidth().weight(1f))
                }
            }
            Row(Modifier.fillMaxWidth().height(104.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1f).fillMaxHeight(), 40.dp)
                if (c.wRecent.value) AppRowPanel(ui, "Son kullanılanlar", ui.recents, noRecent, Modifier.weight(1.1f).fillMaxHeight(), 40.dp)
                if (c.wSystem.value) SystemPanel(ui, Modifier.weight(0.9f).fillMaxHeight())
            }
            Row(Modifier.fillMaxWidth().height(60.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wDock.value) DockBar(ui, Modifier.weight(3f).fillMaxHeight(), 38.dp)
                if (c.wQuick.value) QuickPanel(ui, Modifier.weight(1.3f).fillMaxHeight())
            }
        }
    }
}

// ───────────── QUANTUM GLASS ─────────────
@Composable
private fun QuantumHome(ui: UiCtx) {
    val c = ui.cfg
    val t = LocalTheme.current
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
            HLogo(38.dp); Spacer(Modifier.width(6.dp))
            Column { Text("HAYALOS", color = Ink.text, fontSize = 13.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold); Text("COSMIC INFINITY", color = Ink.text.copy(alpha = 0.8f), fontSize = 7.sp, letterSpacing = 2.sp) }
            Spacer(Modifier.weight(1f))
            Panel(Modifier, pad = 4.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GlassButton("Ana ekran", Icons.Rounded.Home, selected = true) {}
                    GlassButton("Uygulamalar", Icons.Rounded.Apps) { ui.goApps("Tümü") }
                    GlassButton("Widget'lar", Icons.Rounded.Dashboard) { ui.go("widgets") }
                    GlassButton("Ayarlar", Icons.Rounded.Settings) { ui.go("settings") }
                }
            }
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Panel(Modifier.width(178.dp).fillMaxHeight(), pad = 10.dp) {
                Text(greeting(), color = Ink.muted, fontSize = 10.sp)
                Text("HayalOS", color = Ink.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                GlassButton("Kontrol merkezi", Icons.Rounded.Tune, Modifier.fillMaxWidth()) { ui.go("control") }
                Spacer(Modifier.height(4.dp))
                GlassButton("Bildirimler", Icons.Rounded.Notifications, Modifier.fillMaxWidth()) { ui.go("notif") }
                Spacer(Modifier.height(4.dp))
                GlassButton("Orbit", Icons.Rounded.Dashboard, Modifier.fillMaxWidth()) { ui.go("orbit") }
                Spacer(Modifier.height(4.dp))
                GlassButton("Yedekleme", Icons.Rounded.Settings, Modifier.fillMaxWidth()) { ui.go("settings") }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("HAYALOS", color = Ink.text, fontSize = 40.sp, letterSpacing = 8.sp, fontWeight = FontWeight.Bold,
                        style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(androidx.compose.ui.graphics.Color(0x99000000), androidx.compose.ui.geometry.Offset(0f, 3f), 12f)))
                    Text("C O S M I C   I N F I N I T Y", color = Ink.text, fontSize = 12.sp)
                    Text("Beyond the screen", color = Ink.text.copy(alpha = 0.9f), fontSize = 11.sp)
                }
                Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (c.wFav.value) AppRowPanel(ui, "Favori uygulamalar", ui.favorites, noFav, Modifier.weight(2.2f).fillMaxHeight(), 40.dp, "Tümünü gör") { ui.goApps("Favoriler") }
                    if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
                }
            }
            Column(Modifier.width(180.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wClock.value) Panel(Modifier.fillMaxWidth()) { ClockBlock(ui, 40.sp, Modifier.fillMaxWidth(), 10.sp) }
                if (c.wWeather.value) WeatherPanel(ui, Modifier.fillMaxWidth())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.fillMaxWidth().weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wRecent.value) AppRowPanel(ui, "Son uygulamalar", ui.recents, noRecent, Modifier.weight(1f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Son kullanılan") }
            AppRowPanel(ui, "Öne çıkanlar", ui.top, "Kullandıkça öne çıkanlar burada.", Modifier.weight(1.3f).fillMaxHeight(), 34.dp)
            if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(56.dp), 38.dp)
    }
}

// ───────────── NEBULA ─────────────
@Composable
private fun NebulaHome(ui: UiCtx) {
    val c = ui.cfg
    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Sidebar(ui, "home", Modifier.width(142.dp).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TopInfoBar(ui, Modifier.fillMaxWidth().height(40.dp))
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroBanner("Sonsuz bir deneyim, sınırsız olasılıklar", "BEYOND THE SCREEN", "Keşfet", { ui.goApps("Tümü") }, Modifier.weight(3f).fillMaxHeight())
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1f).fillMaxHeight(), list = true)
            }
            Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wFav.value) AppRowPanel(ui, "Favori uygulamalar", ui.favorites, noFav, Modifier.weight(3f).fillMaxHeight(), 42.dp, "Tümünü gör") { ui.goApps("Favoriler") }
                if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.3f).fillMaxHeight())
            }
            Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
                if (c.wRecent.value) AppRowPanel(ui, "Son uygulamalar", ui.recents, noRecent, Modifier.weight(1.3f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Son kullanılan") }
                if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
                if (c.wQuick.value) QuickPanel(ui, Modifier.weight(1.1f).fillMaxHeight())
            }
            if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().height(54.dp), 36.dp)
        }
    }
}
