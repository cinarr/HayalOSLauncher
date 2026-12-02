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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
        "aurora" -> AuroraHome(ui)
        "ocean" -> OceanHome(ui)
        "crimson" -> CrimsonHome(ui)
        "gtv" -> GtvHome(ui)
        "tizen" -> TizenHome(ui)
        "webos" -> WebosHome(ui)
        "tvos" -> TvosHome(ui)
        "firetv" -> FireHome(ui)
        else -> CosmicHome(ui)
    }
}

private fun greeting(): String {
    val h = SimpleDateFormat("H", Locale.US).format(Date()).toInt()
    return when { h < 6 -> "İyi geceler"; h < 12 -> "Günaydın"; h < 18 -> "İyi günler"; else -> "İyi akşamlar" }
}

private const val noFav = "Henüz favori yok. Bir uygulamaya uzun bas veya Menü tuşuna bas."
private const val noRecent = "Uygulama açtıkça burada görünür."

@Composable
private fun TopBar(ui: UiCtx, modifier: Modifier = Modifier, theme: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        BrandMark()
        Spacer(Modifier.weight(1f))
        StatusIcons(ui)
        if (theme) { Spacer(Modifier.width(8.dp)); ThemeChip(ui) }
    }
}

@Composable
private fun Big(ui: UiCtx, content: @Composable () -> Unit) { content() }

// ───────────── COSMIC INFINITY ─────────────
@Composable
private fun CosmicHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar(ui, Modifier.fillMaxWidth().height(40.dp))
        Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (c.wClock.value) ClockBlock(ui, 54.sp, Modifier.weight(1.3f), 13.sp)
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
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().dockH(c, 60), 40.dp)
        Row(Modifier.fillMaxWidth().height(94.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wRecent.value) AppRowPanel(ui, "Son uygulamalar", ui.recents, noRecent, Modifier.weight(1.2f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Son kullanılan") }
            if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1.2f).fillMaxHeight(), 34.dp, "Tümünü gör") { ui.goApps("Favoriler") }
        }
    }
}

// ───────────── OBSIDIAN LUXURY ─────────────
@Composable
private fun ObsidianHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(horizontal = 34.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar(ui, Modifier.fillMaxWidth())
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
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().dockH(c, 58), 38.dp)
    }
}

// ───────────── CYBER DIMENSION ─────────────
@Composable
private fun CyberHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            BrandMark(); Spacer(Modifier.width(16.dp))
            if (c.wClock.value) ClockBlock(ui, 24.sp, dateSize = 8.sp)
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(2.3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.fillMaxWidth().weight(1f).padding(start = 6.dp), verticalArrangement = Arrangement.Center) {
                    Text("HAYALOS", color = Ink.text, fontSize = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                    Text("BEYOND THE SCREEN", color = h.a, fontSize = 13.sp, letterSpacing = 4.sp, fontWeight = FontWeight.SemiBold)
                }
                Panel(Modifier.fillMaxWidth(), greeting() + "!", "Tümü", { ui.goApps("Tümü") }) {
                    val list = (ui.favorites + ui.top + ui.apps).distinctBy { it.pkg }.take(14)
                    if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
                    else LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(list, key = { it.pkg }) { AppTile(it, ui, 48.dp) } }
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





// ───────────── AURORA (kutu ızgarası) ─────────────
@Composable
private fun AuroraHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar(ui, Modifier.fillMaxWidth().height(40.dp))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.wClock.value) ClockBlock(ui, 70.sp, Modifier.fillMaxWidth(), 13.sp)
                Text(greeting() + ", HayalOS'a hoş geldin", color = LocalTheme.current.hues.a, fontSize = 12.sp)
                if (c.wWeather.value) WeatherPanel(ui, Modifier.fillMaxWidth(), forecast = true)
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.fillMaxWidth().weight(1f))
            }
            Column(Modifier.weight(1.8f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1f).fillMaxHeight(), 40.dp)
                    if (c.wRecent.value) AppRowPanel(ui, "Son kullanılan", ui.recents, noRecent, Modifier.weight(1f).fillMaxHeight(), 40.dp)
                }
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.wCalendar.value) CalendarPanel(Modifier.weight(1f).fillMaxHeight())
                    if (c.wWorld.value) WorldClockPanel(Modifier.weight(0.9f).fillMaxHeight())
                    if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
                }
                Row(Modifier.fillMaxWidth().height(86.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
                    if (c.wNote.value) NotesPanel(ui, Modifier.weight(1f).fillMaxHeight())
                    if (c.wTimer.value) TimerPanel(ui, Modifier.weight(1f).fillMaxHeight())
                    if (c.wNews.value) NewsPanel(ui, Modifier.weight(1.3f).fillMaxHeight())
                }
            }
        }
        if (c.wDock.value) DockBar(ui, Modifier.fillMaxWidth().dockH(c, 58), 38.dp)
    }
}



// ───────────── MIDNIGHT OCEAN (dikey dock) ─────────────
@Composable
private fun OceanHome(ui: UiCtx) {
    val c = ui.cfg
    Row(Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (c.wDock.value) DockRail(ui, Modifier.width(66.dp).fillMaxHeight(), 40.dp)
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                if (c.wClock.value) ClockBlock(ui, 28.sp, dateSize = 9.sp)
                Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
            }
            Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wAnalog.value) AnalogClockPanel(Modifier.size(120.dp))
                if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1.3f).fillMaxHeight(), forecast = true)
                if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1f).fillMaxHeight())
                if (c.wFrame.value) PhotoFramePanel(ui, Modifier.weight(1f).fillMaxHeight())
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(2f).fillMaxHeight(), 52.dp, "Tümünü gör") { ui.goApps("Favoriler") }
                if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
            }
            Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wRecent.value) AppRowPanel(ui, "Son uygulamalar", ui.recents, noRecent, Modifier.weight(1.3f).fillMaxHeight(), 36.dp)
                if (c.wWorld.value) WorldClockPanel(Modifier.weight(0.9f).fillMaxHeight())
                if (c.wTimer.value) TimerPanel(ui, Modifier.weight(1f).fillMaxHeight())
                if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
                if (c.wContinue.value) ContinuePanel(ui, Modifier.weight(1.1f).fillMaxHeight())
            }
        }
    }
}

// ───────────── CRIMSON FORGE (konsol, üst dock) ─────────────
@Composable
private fun CrimsonHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BrandMark()
            if (c.wDock.value) DockBar(ui, Modifier.weight(1f).fillMaxHeight(), 36.dp)
            StatusIcons(ui)
        }
        Panel(Modifier.fillMaxWidth().weight(1f), "OYNA  •  " + greeting().uppercase(), "Tümü", { ui.goApps("Tümü") }) {
            val list = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(16)
            if (list.isEmpty()) Text("Uygulama bulunamadı.", color = Ink.muted, fontSize = 10.sp)
            else LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxHeight()) {
                items(list, key = { it.pkg }) { AppTile(it, ui, 86.dp) }
            }
        }
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (c.wClock.value) Panel(Modifier.weight(1.2f).fillMaxHeight()) { ClockBlock(ui, 44.sp, Modifier.fillMaxWidth(), 11.sp) }
            if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wSystem.value) SystemPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (c.wRecent.value) AppRowPanel(ui, "Son oynanan", ui.recents, noRecent, Modifier.weight(1.4f).fillMaxHeight(), 30.dp)
            if (c.wTimer.value) TimerPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wNote.value) NotesPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wQuick.value) QuickPanel(ui, Modifier.weight(1.1f).fillMaxHeight())
        }
    }
}





// ═════════════ Gerçek TV arayüzlerinden esinlenen düzenler ═════════════
private fun heroSub(ui: UiCtx): String {
    val m = ui.live.media
    if (m != null && m.title.isNotBlank()) return "Şimdi çalıyor • " + m.title + (if (m.artist.isNotBlank()) " • " + m.artist else "")
    val w = ui.live.weather
    return if (w != null) ui.city.name + " • " + w.temp + "°C • " + wxText(w.code) else ui.city.name
}

private fun appList(ui: UiCtx) = (ui.favorites + ui.top + ui.recents + ui.apps).distinctBy { it.pkg }.take(20)

@Composable
private fun NavTabs(tabs: List<Pair<String, () -> Unit>>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        tabs.forEachIndexed { i, (t, a) ->
            FocusBox(Modifier, RoundedCornerShape(20.dp), selected = i == 0, onClick = a) { f ->
                Text(t, color = if (f || i == 0) Ink.text else Ink.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
            }
        }
    }
}

@Composable
private fun HeroCard(modifier: Modifier, brush: Brush, title: String, sub: String, kicker: String, onClick: () -> Unit) {
    FocusBox(modifier, RoundedCornerShape(LocalTheme.current.corner), onClick = onClick) { _ ->
        Box(Modifier.fillMaxSize().background(brush).padding(20.dp)) {
            Column(Modifier.align(Alignment.BottomStart)) {
                Text(kicker, color = Ink.text.copy(alpha = 0.75f), fontSize = 10.sp, letterSpacing = 2.sp)
                Text(title, color = Ink.text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(sub, color = Ink.text.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun WideAppCard(app: TvApp, ui: UiCtx, w: androidx.compose.ui.unit.Dp, h: androidx.compose.ui.unit.Dp) {
    val t = LocalTheme.current
    FocusBox(Modifier.width(w).height(h), RoundedCornerShape(t.corner * 0.6f), onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { f ->
        Column(Modifier.fillMaxSize().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(IconOv.map[app.pkg] ?: app.icon, app.label, Modifier.size(h * 0.52f).clip(RoundedCornerShape(10.dp)))
            Text(app.label, color = if (f) Ink.text else Ink.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ───────────── GOOGLE TV ─────────────
@Composable
private fun GtvHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(horizontal = 34.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            if (c.wClock.value) ClockBlock(ui, 22.sp, Modifier, 9.sp)
            Spacer(Modifier.width(18.dp))
            NavTabs(listOf("Sana özel" to {}, "Uygulamalar" to { ui.goApps("Tümü") }, "Kartlar" to { ui.go("cards") }, "Ara" to { ui.go("search") }))
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HeroCard(Modifier.weight(2.2f).fillMaxHeight(), Brush.linearGradient(listOf(Color(0xFF1F3A5F), Color(0xFF4A2A6B), Color(0xFF14202F))), greeting(), heroSub(ui), "SANA ÖZEL") { ui.goApps("Tümü") }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (c.wWeather.value) WeatherPanel(ui, Modifier.fillMaxWidth().weight(1f))
                if (c.wMedia.value) MediaPanel(ui, Modifier.fillMaxWidth().weight(1f))
                else if (c.wNews.value) NewsPanel(ui, Modifier.fillMaxWidth().weight(1f))
            }
        }
        Text("Uygulamalarınız", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        LazyRow(Modifier.fillMaxWidth().height(92.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            items(ui.dock, key = { it.pkg }) { AppTile(it, ui, 56.dp) }
            item { GlassButton("Tümü", Icons.Rounded.Apps) { ui.goApps("Tümü") } }
        }
        Row(Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1f).fillMaxHeight(), 34.dp)
            if (c.wContinue.value) ContinuePanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wFx.value) FxPanel(ui, Modifier.weight(0.8f).fillMaxHeight())
        }
    }
}

// ───────────── SAMSUNG SMART HUB ─────────────
@Composable
private fun TizenHome(ui: UiCtx) {
    val c = ui.cfg
    val h = LocalTheme.current.hues
    val next = Prayer.next(ui.city, System.currentTimeMillis())
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        FocusBox(Modifier.fillMaxWidth().weight(1f), RoundedCornerShape(14.dp), onClick = { ui.go("cards") }) { _ ->
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xFF0D2A66), Color(0xFF16102E)))).padding(22.dp)) {
                Column(Modifier.align(Alignment.CenterStart)) {
                    if (c.wClock.value) ClockBlock(ui, 76.sp, Modifier, 12.sp)
                    Text(greeting() + " • " + heroSub(ui), color = h.c, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (next != null) Text(next.name + " " + Prayer.fmt(next.millis) + " • kalan " + Prayer.remaining(next.millis, System.currentTimeMillis()), color = Ink.muted, fontSize = 10.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wNews.value) NewsPanel(ui, Modifier.weight(1.4f).fillMaxHeight())
            if (c.wFx.value) FxPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wContinue.value) ContinuePanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
            if (c.wFrame.value) PhotoFramePanel(ui, Modifier.weight(0.9f).fillMaxHeight())
        }
        Row(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xCC000000)).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconBtn(Icons.Rounded.Settings) { ui.go("settings") }
            IconBtn(Icons.Rounded.Search) { ui.go("search") }
            IconBtn(Icons.Rounded.Apps) { ui.goApps("Tümü") }
            Spacer(Modifier.width(8.dp))
            LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                items(ui.dock, key = { it.pkg }) { AppTile(it, ui, 46.dp, label = false) }
            }
        }
    }
}

// ───────────── LG WEBOS ─────────────
@Composable
private fun WebosHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconBtn(Icons.Rounded.Search) { ui.go("search") }
            IconBtn(Icons.Rounded.Settings) { ui.go("settings") }
            IconBtn(Icons.Rounded.Notifications) { ui.go("notif") }
            Spacer(Modifier.weight(1f))
            if (c.wClock.value) ClockBlock(ui, 20.sp, Modifier, 8.sp)
            Spacer(Modifier.width(10.dp)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        HeroCard(Modifier.fillMaxWidth().weight(1f), Brush.linearGradient(listOf(Color(0xFFB0124F), Color(0xFF5B2BB8), Color(0xFF241046))), greeting(), heroSub(ui), "ÖNE ÇIKAN") { ui.goApps("Tümü") }
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wWeather.value) WeatherPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wPrayer.value) PrayerPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wFx.value) FxPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wNews.value) NewsPanel(ui, Modifier.weight(1.3f).fillMaxHeight())
        }
        Text("Uygulamalar", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        LazyRow(Modifier.fillMaxWidth().height(84.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            items(appList(ui), key = { it.pkg }) { WideAppCard(it, ui, 122.dp, 78.dp) }
        }
    }
}

// ───────────── APPLE TVOS ─────────────
@Composable
private fun TvosHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            if (c.wClock.value) ClockBlock(ui, 18.sp, Modifier, 8.sp)
            Spacer(Modifier.width(12.dp)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        LazyRow(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            items(appList(ui), key = { it.pkg }) { WideAppCard(it, ui, 132.dp, 80.dp) }
        }
        HeroCard(Modifier.fillMaxWidth().weight(1f), Brush.linearGradient(listOf(Color(0xFF48484A), Color(0xFF2C2C2E), Color(0xFF111113))), greeting(), heroSub(ui), "ÖNE ÇIKAN") { ui.go("cards") }
        Row(Modifier.fillMaxWidth().height(84.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (c.wFav.value) AppRowPanel(ui, "Favoriler", ui.favorites, noFav, Modifier.weight(1f).fillMaxHeight(), 34.dp)
            if (c.wContinue.value) ContinuePanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wFx.value) FxPanel(ui, Modifier.weight(0.8f).fillMaxHeight())
        }
    }
}

// ───────────── AMAZON FIRE TV ─────────────
@Composable
private fun FireHome(ui: UiCtx) {
    val c = ui.cfg
    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
            NavTabs(listOf("Ana ekran" to {}, "Uygulamalar" to { ui.goApps("Tümü") }, "Kartlar" to { ui.go("cards") }, "Ara" to { ui.go("search") }, "Ayarlar" to { ui.go("settings") }))
            Spacer(Modifier.weight(1f))
            if (c.wClock.value) ClockBlock(ui, 20.sp, Modifier, 8.sp)
            Spacer(Modifier.width(10.dp)); StatusIcons(ui); Spacer(Modifier.width(8.dp)); ThemeChip(ui)
        }
        HeroCard(Modifier.fillMaxWidth().weight(1f), Brush.horizontalGradient(listOf(Color(0xFF0B3C5D), Color(0xFF0A6FA0), Color(0xFF0F171E))), greeting(), heroSub(ui), "HAYALOS") { ui.goApps("Tümü") }
        Text("Sıradaki", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (c.wNews.value) NewsPanel(ui, Modifier.weight(1.5f).fillMaxHeight())
            if (c.wFx.value) FxPanel(ui, Modifier.weight(1f).fillMaxHeight())
            if (c.wContinue.value) ContinuePanel(ui, Modifier.weight(1.1f).fillMaxHeight())
            if (c.wMedia.value) MediaPanel(ui, Modifier.weight(1.2f).fillMaxHeight())
            if (c.wFrame.value) PhotoFramePanel(ui, Modifier.weight(0.9f).fillMaxHeight())
        }
        Text("Uygulamalar", color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        LazyRow(Modifier.fillMaxWidth().height(78.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            items(appList(ui), key = { it.pkg }) { AppTile(it, ui, 46.dp) }
        }
    }
}
