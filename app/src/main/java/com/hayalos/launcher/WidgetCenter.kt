package com.hayalos.launcher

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Hangi temanın hangi widget'ı gösterdiğini belirtir (Layouts.kt'deki düzenlerden çıkarılmıştır). */
val ThemeWidgets: Map<String, Set<String>> = mapOf("cosmic" to setOf("wClock", "wDock", "wFav", "wMedia", "wPrayer", "wQuick", "wRecent", "wSystem", "wWeather"), "aurora" to setOf("wCalendar", "wClock", "wDock", "wFav", "wMedia", "wNews", "wNote", "wPrayer", "wRecent", "wSystem", "wTimer", "wWeather", "wWorld"), "ocean" to setOf("wAnalog", "wClock", "wContinue", "wDock", "wFav", "wFrame", "wMedia", "wPrayer", "wRecent", "wSystem", "wTimer", "wWeather", "wWorld"), "gtv" to setOf("wClock", "wContinue", "wFav", "wFx", "wMedia", "wNews", "wSports", "wWeather"), "tizen" to setOf("wClock", "wContinue", "wFrame", "wFx", "wMedia", "wNews"), "webos" to setOf("wClock", "wFx", "wNews", "wPrayer", "wWeather"), "tvos" to setOf("wClock", "wContinue", "wFav", "wFx", "wSports"), "firetv" to setOf("wClock", "wContinue", "wFrame", "wFx", "wMedia", "wNews", "wSports"))

private class WDef(val key: String, val title: String, val desc: String, val cat: String, val st: MutableState<Boolean>)

@Composable
private fun WidgetCard(d: WDef, themeShows: Boolean, modifier: Modifier, onToggle: () -> Unit) {
    val h = LocalTheme.current.hues
    val on = d.st.value
    FocusBox(modifier.height(78.dp), RoundedCornerShape(14.dp), selected = on, onClick = onToggle) { f ->
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(d.title, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(d.desc, color = Ink.muted, fontSize = 9.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    if (!on) "Gizli" else if (themeShows) "Bu temada görünür" else "Bu temada yer yok",
                    color = if (!on) Ink.muted else if (themeShows) h.a else Color(0xFFFFB84D), fontSize = 9.sp, fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.width(40.dp).height(22.dp).clip(RoundedCornerShape(11.dp)).background(if (on) h.a else Ink.line)) {
                Box(Modifier.padding(2.dp).size(18.dp).align(if (on) Alignment.CenterEnd else Alignment.CenterStart).clip(CircleShape).background(Color.White))
            }
        }
    }
}

@Composable
private fun ExtraRow(r: SRow) {
    FocusBox(Modifier.fillMaxWidth().height(48.dp), RoundedCornerShape(12.dp), onClick = r.onClick) { f ->
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(r.title, color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(r.desc, color = Ink.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(r.value, color = LocalTheme.current.hues.a, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun WidgetStudioPage(ui: UiCtx, onBack: () -> Unit) {
    val c = ui.cfg
    val theme = Themes[c.theme.intValue.coerceIn(0, Themes.size - 1)]
    val inTheme = ThemeWidgets[theme.id] ?: emptySet()
    val defs = listOf(
        WDef("wClock", "Dijital saat", "Saat ve tarih", "Zaman", c.wClock),
        WDef("wAnalog", "Analog saat", "Akrep ve yelkovanlı saat", "Zaman", c.wAnalog),
        WDef("wCalendar", "Takvim", "Ay görünümü", "Zaman", c.wCalendar),
        WDef("wWorld", "Dünya saati", "Farklı şehirlerin saati", "Zaman", c.wWorld),
        WDef("wTimer", "Zamanlayıcı", "Geri sayım", "Zaman", c.wTimer),
        WDef("wWeather", "Hava durumu", "Open-Meteo canlı veri", "Hava ve konum", c.wWeather),
        WDef("wPrayer", "Namaz vakitleri", "Çevrimdışı hesap, 24 şehir", "Hava ve konum", c.wPrayer),
        WDef("wSystem", "Sistem durumu", "RAM, depolama, ağ", "Sistem", c.wSystem),
        WDef("wQuick", "Hızlı durum", "Wi-Fi, Bluetooth, ses, pil", "Sistem", c.wQuick),
        WDef("wDock", "Dock", "Alt uygulama çubuğu", "Sistem", c.wDock),
        WDef("wMedia", "Medya oynatıcı", "Çalan içerik ve kontroller", "Medya", c.wMedia),
        WDef("wFrame", "Fotoğraf çerçevesi", "Kendi fotoğraf veya videon", "Medya", c.wFrame),
        WDef("wContinue", "Devam et", "Son açtığın video ve müzik", "Medya", c.wContinue),
        WDef("wNews", "Haber akışı", "RSS başlıkları", "Haber ve finans", c.wNews),
        WDef("wFx", "Döviz kurları", "USD, EUR, GBP", "Haber ve finans", c.wFx),
        WDef("wSports", "Maç sonuçları", "Son oynanan maçlar (canlı değil)", "Haber ve finans", c.wSports),
        WDef("wNote", "Kişisel not", "Ana ekranda kısa not", "Kişisel", c.wNote),
        WDef("wFav", "Favoriler", "Favori uygulama rafı", "Kişisel", c.wFav),
        WDef("wRecent", "Son kullanılanlar", "Sık ve yeni açılanlar", "Kişisel", c.wRecent)
    )
    val cats = listOf("Tümü", "Zaman", "Hava ve konum", "Sistem", "Medya", "Haber ve finans", "Kişisel")
    var cat by remember { mutableIntStateOf(0) }
    val shown = if (cat == 0) defs else defs.filter { it.cat == cats[cat] }
    val onCount = defs.count { it.st.value }
    val extras = buildList {
        if (cat == 0 || cat == 1) {
            add(SRow("24 saat biçimi", "Saat gösterimi", if (c.clock24.value) "24 sa" else "12 sa") { c.flip("clock24", c.clock24) })
            add(SRow("Tarihi göster", "Saatin altında tarih", if (c.showDate.value) "Açık" else "Kapalı") { c.flip("showDate", c.showDate) })
        }
        if (cat == 0 || cat == 2) add(SRow("Şehir", "Hava ve namaz vakitleri için", ui.city.name) { c.cycle("city", c.city, Cities.size) })
        if (cat == 0 || cat == 4) add(SRow("Fotoğraf ve video çerçevesi", "Ekle, sil, geçiş süresi", "Aç") { ui.go("frame") })
        if (cat == 0 || cat == 5) {
            val srcs = newsSources(c)
            add(SRow("Haber kaynağı", "OK ile sıradaki kaynak", srcs[c.newsSrc.intValue.coerceIn(0, srcs.size - 1)].first) { c.cycle("newsSrc", c.newsSrc, srcs.size) })
            add(SRow("Özel RSS adresi", "Yalnızca https", if (c.customRss.value.isBlank()) "Yok" else "Var") { Dlg.rss?.invoke() })
            add(SRow("Spor ligi", "OK ile sıradaki lig", SportsLeagues[c.sportsLeague.intValue.coerceIn(0, SportsLeagues.size - 1)].first) { c.cycle("sportsLeague", c.sportsLeague, SportsLeagues.size) })
            add(SRow("Kart merkezi", "Ayrıntılı hava, namaz, döviz, haber", "Aç") { ui.go("cards") })
        }
        if (cat == 0 || cat == 6) add(SRow("Notu düzenle", "Ana ekran notu", "Düzenle") { ui.editNote() })
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Widget merkezi", theme.title + " teması • " + onCount + "/" + defs.size + " widget açık • kartlara OK ile aç/kapat", onBack)
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(190.dp).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                cats.forEachIndexed { i, n -> GlassButton(n, Icons.Rounded.Dashboard, Modifier.fillMaxWidth(), selected = cat == i) { cat = i } }
                Spacer(Modifier.height(8.dp))
                GlassButton("Tümünü aç", Icons.Rounded.Check, Modifier.fillMaxWidth()) { defs.forEach { c.setBool(it.key, it.st, true) } }
                GlassButton("Tümünü kapat", Icons.Rounded.Close, Modifier.fillMaxWidth()) { defs.forEach { c.setBool(it.key, it.st, false) } }
                GlassButton("Bu temaya uydur", Icons.Rounded.Check, Modifier.fillMaxWidth()) { defs.forEach { c.setBool(it.key, it.st, it.key in inTheme) } }
            }
            Spacer(Modifier.width(16.dp))
            LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown.chunked(2), key = { it.first().key }) { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { d -> WidgetCard(d, d.key in inTheme, Modifier.weight(1f)) { c.flip(d.key, d.st) } }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if (extras.isNotEmpty()) {
                    item { Text("İlgili ayarlar", color = Ink.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp)) }
                    items(extras) { ExtraRow(it) }
                }
            }
        }
    }
}
