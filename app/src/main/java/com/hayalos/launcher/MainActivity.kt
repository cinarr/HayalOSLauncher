package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hayalos.launcher.service.HayalNotificationListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Night = Color(0xFF080D18)
private val Panel = Color(0xFF111D30)
private val Panel2 = Color(0xFF192A42)
private val AccentColor = mutableStateOf(Color(0xFF39DDF2))
private val VioletColor = mutableStateOf(Color(0xFF8C78FF))
private val Cyan: Color get() = AccentColor.value
private val Violet: Color get() = VioletColor.value
private val White = Color(0xFFF3F7FF)
private val Muted = Color(0xFF9AAAC1)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8,13,24)
        window.navigationBarColor = android.graphics.Color.rgb(8,13,24)
        setContent { HayalOSApp() }
    }
}

data class TvApp(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)
data class SettingItem(val title: String, val detail: String, val group: String, val type: String = "toggle", val default: Boolean = false)

@Composable
fun HayalOSApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("hayalos_preferences", Context.MODE_PRIVATE) }
    LaunchedEffect(Unit) { applyStyle(prefs.getString("selected_style", "Sinematik") ?: "Sinematik") }
    var page by remember { mutableStateOf("home") }
    var quickPanel by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Görünüm") }
    var refresh by remember { mutableIntStateOf(0) }
    var booting by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(1450); booting = false }
    val apps = remember(refresh) { loadApps(context) }
    val categories = listOf("Hazır stiller", "Görünüm", "Ana ekran", "Dock", "Kartlar", "Dynamic Island", "Bildirimler", "Animasyonlar", "Ses", "Uygulamalar", "Ekran", "Kumanda", "Erişilebilirlik", "Gizlilik", "Yedekleme", "Sistem", "Gelişmiş")
    val settings = remember { buildSettings() }
    BackHandler(enabled = true) {
        when {
            showNotifications -> showNotifications = false
            quickPanel -> quickPanel = false
            page != "home" -> page = "home"
        }
    }

    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Night, Color(0xFF0C1830), Color(0xFF11152B))))) {
        if (booting) {
            BootScreen()
        } else {
        // Atmospheric ambient glows
        Box(Modifier.align(Alignment.TopEnd).size(440.dp).offset(x = 110.dp, y = (-190).dp).background(Brush.radialGradient(listOf(Color(0x3339DDF2), Color.Transparent)), CircleShape))
        Box(Modifier.align(Alignment.BottomStart).size(390.dp).offset(x = (-150).dp, y = 180.dp).background(Brush.radialGradient(listOf(Color(0x228C78FF), Color.Transparent)), CircleShape))
        Column(Modifier.fillMaxSize().padding(horizontal = 42.dp, vertical = 26.dp)) {
            TopBar(onQuick = { quickPanel = !quickPanel }, onNotifications = { showNotifications = !showNotifications }, onSettings = { page = "settings" })
            Spacer(Modifier.height(20.dp))
            AnimatedContent(page, label = "page-transition") { current ->
                when (current) {
                    "apps" -> AppLibrary(apps, search, { search = it }, { launchApp(context, it.packageName) }, { page = "home" })
                    "settings" -> SettingsScreen(categories, selectedCategory, { selectedCategory = it }, settings, prefs, { refresh++ }, { page = "home" })
                    "live" -> ContentScreen("Canlı & Yayın", "Canlı yayın ve video uygulamalarına hızlı erişim", listOf("YouTube", "Canlı TV", "Medya Merkezi", "IPTV uygulamanı ekle"), { page = "apps" })
                    "video" -> ContentScreen("Keşfet", "İzlemeye devam et ve içeriklerini düzenle", listOf("Son izlenenler", "Favori kanallar", "Video uygulamaları", "Medya kitaplığı"), { page = "apps" })
                    else -> HomeScreen(apps, prefs, { page = it }, { launchApp(context, it.packageName) }, { quickPanel = true }, { showNotifications = true })
                }
            }
        }
        if (quickPanel) QuickPanel(context, { quickPanel = false }, { page = "settings" })
        if (showNotifications) NotificationPanel(context, { showNotifications = false })
        // Bottom navigation rail remains discoverable with remote and touch.
        if (page == "home") BottomDock(onApps = { page = "apps" }, onLive = { page = "live" }, onVideo = { page = "video" }, onSettings = { page = "settings" })
        }
    }
}

@Composable
private fun BootScreen() {
    val scale by animateFloatAsState(1f, tween(900, easing = FastOutSlowInEasing), label = "boot-scale")
    val alpha by animateFloatAsState(1f, tween(700), label = "boot-alpha")
    Column(Modifier.fillMaxSize().alpha(alpha), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(116.dp).scale(scale).clip(RoundedCornerShape(32.dp)).background(Brush.linearGradient(listOf(Cyan, Violet))), contentAlignment = Alignment.Center) {
            Text("H", color = Night, fontSize = 76.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(22.dp))
        Text("HAYALOS", color = White, fontSize = 30.sp, letterSpacing = 7.sp, fontWeight = FontWeight.ExtraBold)
        Text("BEYOND THE SCREEN", color = Cyan, fontSize = 10.sp, letterSpacing = 3.sp)
        Spacer(Modifier.height(28.dp))
        LinearProgressIndicator(modifier = Modifier.width(150.dp).height(2.dp).clip(CircleShape), color = Cyan, trackColor = Panel2)
    }
}

@Composable
private fun TopBar(onQuick: () -> Unit, onNotifications: () -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    var time by remember { mutableStateOf(nowTime()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(30_000); time = nowTime() } }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Cyan, Violet))), contentAlignment = Alignment.Center) {
                Text("H", color = Night, fontSize = 27.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("HAYALOS", color = White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                Text("BEYOND THE SCREEN", color = Muted, fontSize = 8.sp, letterSpacing = 2.2.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(CircleShape).background(Panel.copy(alpha = .85f)).border(1.dp, Color(0x5539DDF2), CircleShape).clickable(onClick = onQuick).padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(Cyan)); Spacer(Modifier.width(8.dp)); Text("HAYALOS LIVE", color = White, fontSize = 9.sp, letterSpacing = 1.sp); Spacer(Modifier.width(7.dp)); Icon(Icons.Default.ExpandMore, null, tint = Cyan, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(16.dp))
        Text(time, color = White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(18.dp))
        HeaderIcon(Icons.Default.Wifi, "Bağlantı", onQuick)
        HeaderIcon(Icons.Default.NotificationsNone, "Bildirimler", onNotifications)
        HeaderIcon(Icons.Default.Tune, "Ayarlar", onSettings)
    }
}

@Composable
private fun HeaderIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.padding(start = 5.dp).clip(RoundedCornerShape(13.dp)).background(if (focused) Panel2 else Color.Transparent).onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = if (focused) Cyan else Muted, modifier = Modifier.size(20.dp))
        Text(label, color = Muted, fontSize = 9.sp)
    }
}

@Composable
private fun HomeScreen(apps: List<TvApp>, prefs: android.content.SharedPreferences, onPage: (String) -> Unit, onLaunch: (TvApp) -> Unit, onQuick: () -> Unit, onNotify: () -> Unit) {
    val featured = listOf("Sinema deneyimine hoş geldin", "Tüm eğlencen tek ekranda", "HayalOS ile keşfet")
    var hero by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().padding(bottom = 88.dp)) {
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1.08f).padding(end = 25.dp)) {
                Text("${SimpleDateFormat("EEEE • d MMMM yyyy", Locale("tr")).format(Date()).uppercase(Locale("tr"))}", color = Cyan, fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(13.dp))
                Text(featured[hero % featured.size], color = White, fontSize = 35.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text("Televizyonun artık sadece bir ekran değil.\nKendi düzenin, kendi dünyan.", color = Muted, fontSize = 15.sp, lineHeight = 23.sp)
                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryAction("Uygulamaları aç", Icons.Default.Apps, { onPage("apps") })
                    SecondaryAction("Hızlı ayarlar", Icons.Default.Tune, onQuick)
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { repeat(3) { i -> Box(Modifier.width(if (i == hero % 3) 26.dp else 7.dp).height(5.dp).clip(CircleShape).background(if (i == hero % 3) Cyan else Panel2).clickable { hero = i }) } }
            }
            Box(Modifier.weight(0.92f).fillMaxHeight(0.88f).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF173A57), Color(0xFF29204F), Color(0xFF101B30)))).border(1.dp, Color(0x4439DDF2), RoundedCornerShape(28.dp))) {
                Box(Modifier.align(Alignment.TopEnd).size(230.dp).offset(x = 50.dp, y = (-65).dp).background(Brush.radialGradient(listOf(Color(0x6639DDF2), Color.Transparent)), CircleShape))
                Box(Modifier.align(Alignment.BottomStart).size(240.dp).offset(x = (-65).dp, y = 70.dp).background(Brush.radialGradient(listOf(Color(0x558C78FF), Color.Transparent)), CircleShape))
                Column(Modifier.align(Alignment.Center).padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(100.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Cyan, Violet))), contentAlignment = Alignment.Center) { Text("H", color = Night, fontSize = 66.sp, fontWeight = FontWeight.Black) }
                    Spacer(Modifier.height(20.dp))
                    Text("HAYALOS", color = White, fontSize = 29.sp, letterSpacing = 5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("BEYOND THE SCREEN", color = Cyan, fontSize = 10.sp, letterSpacing = 3.sp)
                }
                Text("01 / 03", Modifier.align(Alignment.BottomEnd).padding(20.dp), color = Muted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("UYGULAMALARIN", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(apps.take(10), key = { it.packageName }) { app -> AppTile(app, { onLaunch(app) }) }
            item { AddTile { onPage("apps") } }
        }
        Spacer(Modifier.height(14.dp))
        Text("AKILLI KARTLAR", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmartInfoCard("SAAT", nowTime(), "Yerel cihaz saati", Icons.Default.Schedule, Modifier.weight(1f))
            SmartInfoCard("TARİH", SimpleDateFormat("d MMMM yyyy", Locale("tr")).format(Date()), "Takvim bilgisi", Icons.Default.CalendarMonth, Modifier.weight(1f))
            SmartInfoCard("UYGULAMA", "${apps.size} uygulama", "Kurulu başlatıcılar", Icons.Default.Apps, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SmartInfoCard(title: String, value: String, detail: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Row(modifier.height(66.dp).clip(RoundedCornerShape(14.dp)).background(Panel.copy(alpha = .9f)).border(1.dp, Color(0x2239DDF2), RoundedCornerShape(14.dp)).padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Cyan, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
            Text(value, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = Muted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AppTile(app: TvApp, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, tween(140), label = "tile-scale")
    Column(Modifier.width(94.dp).scale(scale).clip(RoundedCornerShape(17.dp)).background(if (focused) Panel2 else Panel.copy(alpha = .88f)).border(if (focused) 1.5.dp else 1.dp, if (focused) Cyan else Color(0x223B5975), RoundedCornerShape(17.dp)).onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.Image(remember(app.packageName) { app.icon.toBitmapImage() }, null, Modifier.size(42.dp))
        Spacer(Modifier.height(8.dp))
        Text(app.label, color = White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AddTile(onClick: () -> Unit) {
    Column(Modifier.width(94.dp).height(95.dp).clip(RoundedCornerShape(17.dp)).background(Color(0x55111D30)).border(1.dp, Color(0x4439DDF2), RoundedCornerShape(17.dp)).clickable(onClick = onClick).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.Add, null, tint = Cyan, modifier = Modifier.size(30.dp)); Text("Daha fazla", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun PrimaryAction(text: String, icon: ImageVector, onClick: () -> Unit) {
    Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Night), shape = RoundedCornerShape(13.dp), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)) { Icon(icon, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(8.dp)); Text(text, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
}
@Composable
private fun SecondaryAction(text: String, icon: ImageVector, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, border = BorderStroke(1.dp, Color(0x665F7998)), colors = ButtonDefaults.outlinedButtonColors(contentColor = White), shape = RoundedCornerShape(13.dp), contentPadding = PaddingValues(horizontal = 17.dp, vertical = 12.dp)) { Icon(icon, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(8.dp)); Text(text, fontSize = 12.sp) }
}

@Composable
private fun BottomDock(onApps: () -> Unit, onLive: () -> Unit, onVideo: () -> Unit, onSettings: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Row(Modifier.padding(bottom = 13.dp).clip(RoundedCornerShape(21.dp)).background(Color(0xDD111D30)).border(1.dp, Color(0x3339DDF2), RoundedCornerShape(21.dp)).padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DockButton("Ana ekran", Icons.Default.Home, true) {}
            DockButton("Uygulamalar", Icons.Default.Apps, false, onApps)
            DockButton("Canlı", Icons.Default.LiveTv, false, onLive)
            DockButton("Video", Icons.Default.PlayCircle, false, onVideo)
            DockButton("Ayarlar", Icons.Default.Settings, false, onSettings)
        }
    }
}
@Composable
private fun DockButton(label: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    var focus by remember { mutableStateOf(false) }
    Column(Modifier.clip(RoundedCornerShape(13.dp)).background(if (active || focus) Panel2 else Color.Transparent).onFocusChanged { focus = it.isFocused }.clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = if (active || focus) Cyan else Muted, modifier = Modifier.size(20.dp))
        Text(label, color = if (active || focus) White else Muted, fontSize = 9.sp)
    }
}

@Composable
private fun AppLibrary(apps: List<TvApp>, search: String, onSearch: (String) -> Unit, onLaunch: (TvApp) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(bottom = 82.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("Uygulama merkezi", color = White, fontSize = 28.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); OutlinedButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null); Text("Ana ekran") } }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = search, onValueChange = onSearch, modifier = Modifier.fillMaxWidth(0.55f), placeholder = { Text("Uygulama ara…") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White, focusedBorderColor = Cyan, unfocusedBorderColor = Muted))
        Spacer(Modifier.height(17.dp))
        if (apps.isEmpty()) Text("Bu cihazda listelenebilir uygulama bulunamadı.", color = Muted)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(apps.filter { it.label.contains(search, true) }.chunked(5)) { rowApps ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { rowApps.forEach { app -> AppLibraryTile(app, Modifier.weight(1f)) { onLaunch(app) } } }
            }
        }
    }
}
@Composable
private fun AppLibraryTile(app: TvApp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focus by remember { mutableStateOf(false) }
    Row(modifier.height(70.dp).clip(RoundedCornerShape(14.dp)).background(if (focus) Panel2 else Panel).border(1.dp, if (focus) Cyan else Color.Transparent, RoundedCornerShape(14.dp)).onFocusChanged { focus = it.isFocused }.clickable(onClick = onClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.Image(remember(app.packageName) { app.icon.toBitmapImage() }, null, Modifier.size(38.dp)); Spacer(Modifier.width(9.dp)); Text(app.label, color = White, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ContentScreen(title: String, subtitle: String, cards: List<String>, onApps: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(bottom = 90.dp)) {
        Text(title, color = White, fontSize = 32.sp, fontWeight = FontWeight.Bold); Text(subtitle, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            cards.forEachIndexed { i, item ->
                Column(Modifier.weight(1f).height(180.dp).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Panel2, Color(0xFF202348)))).border(1.dp, Color(0x3339DDF2), RoundedCornerShape(20.dp)).clickable(onClick = onApps).padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Icon(if (i % 2 == 0) Icons.Default.PlayCircle else Icons.Default.LiveTv, null, tint = Cyan, modifier = Modifier.size(30.dp)); Text(item, color = White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(15.dp)); Text("Not: İçerik sağlayıcıları cihazındaki kurulu uygulamalara göre çalışır. HayalOS kendi başına TV kanalı veya video yayını sağlamaz.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun QuickPanel(context: Context, onClose: () -> Unit, onSettings: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x99030812)).clickable(onClick = onClose), contentAlignment = Alignment.CenterEnd) {
        Column(Modifier.fillMaxHeight().fillMaxWidth(0.38f).background(Panel).border(1.dp, Color(0x4439DDF2)).clickable(enabled = false) {}.padding(24.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Kontrol merkezi", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); IconButton(onClick = onClose) { Icon(Icons.Default.Close, null, tint = White) } }
            Text("Hızlı erişim", color = Muted, fontSize = 12.sp)
            QuickItem("Wi-Fi ve ağ", Icons.Default.Wifi) { openSettings(context, Settings.ACTION_WIFI_SETTINGS) }
            QuickItem("Bluetooth", Icons.Default.Bluetooth) { openSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS) }
            QuickItem("Ses düzeyi", Icons.Default.VolumeUp) { (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI) }
            QuickItem("Ekran ayarları", Icons.Default.DisplaySettings) { openSettings(context, Settings.ACTION_DISPLAY_SETTINGS) }
            QuickItem("Bildirim erişimi", Icons.Default.Notifications) { openSettings(context, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS") }
            Spacer(Modifier.weight(1f)); Button(onClick = onSettings, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Night)) { Icon(Icons.Default.Settings, null); Spacer(Modifier.width(8.dp)); Text("Tüm ayarlar") }
        }
    }
}
@Composable
private fun QuickItem(title: String, icon: ImageVector, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Panel2).clickable(onClick = onClick).padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Cyan); Spacer(Modifier.width(13.dp)); Text(title, color = White, fontSize = 13.sp) }
}

@Composable
private fun NotificationPanel(context: Context, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x99030812)).clickable(onClick = onClose), contentAlignment = Alignment.CenterEnd) {
        Column(Modifier.fillMaxHeight().fillMaxWidth(0.43f).background(Panel).clickable(enabled = false) {}.padding(23.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Bildirim merkezi", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); IconButton(onClick = onClose) { Icon(Icons.Default.Close, null, tint = White) } }
            Text("Son bildirimler • izin verilmişse", color = Muted, fontSize = 11.sp); Spacer(Modifier.height(13.dp))
            val items = HayalNotificationListener.items.toList()
            if (items.isEmpty()) Text("Henüz bildirim yok. Bildirimleri görüntülemek için HayalOS'a Bildirim Erişimi izni verebilirsin.", color = Muted, fontSize = 13.sp)
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) { items(items) { n -> Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Panel2).padding(13.dp)) { Text(n.title, color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp); Text(n.body, color = Muted, fontSize = 11.sp); Text(n.packageName, color = Cyan, fontSize = 9.sp) } } }
            Spacer(Modifier.weight(1f)); TextButton(onClick = { openSettings(context, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS") }) { Text("Bildirim erişimini yönet", color = Cyan) }
        }
    }
}

@Composable
private fun SettingsScreen(categories: List<String>, selected: String, onSelect: (String) -> Unit, settings: List<SettingItem>, prefs: android.content.SharedPreferences, onChanged: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxSize().padding(bottom = 85.dp)) {
        Column(Modifier.width(205.dp).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Color(0x88111D30)).padding(10.dp)) {
            Text("HAYALOS", color = Cyan, fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.padding(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) { items(categories) { category ->
                val active = selected == category
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (active) Panel2 else Color.Transparent).clickable { onSelect(category) }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (active) Cyan else Muted)); Spacer(Modifier.width(10.dp)); Text(category, color = if (active) White else Muted, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                }
            } }
        }
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) { Column { Text("Ayarlar", color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold); Text("HayalOS deneyimini kendine göre düzenle", color = Muted, fontSize = 11.sp) }; Spacer(Modifier.weight(1f)); OutlinedButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null); Text("Geri") } }
            Spacer(Modifier.height(15.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(settings.filter { it.group == selected }) { item ->
                    val key = "${item.group}.${item.title}"
                    val value = prefs.getBoolean(key, item.default)
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Panel.copy(alpha = .86f)).padding(horizontal = 15.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(item.title, color = White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold); Text(item.detail, color = Muted, fontSize = 10.sp) }
                        when (item.type) {
                            "action" -> TextButton(onClick = {
                                val action = when {
                                    item.title.contains("ağ", true) || item.title.contains("wifi", true) -> Settings.ACTION_WIFI_SETTINGS
                                    item.title.contains("bluetooth", true) -> Settings.ACTION_BLUETOOTH_SETTINGS
                                    item.title.contains("ekran", true) -> Settings.ACTION_DISPLAY_SETTINGS
                                    item.title.contains("bildirim", true) -> "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"
                                    else -> Settings.ACTION_SETTINGS
                                }
                                openSettings(context, action)
                            }) { Text("Aç", color = Cyan) }
                            "select" -> TextButton(onClick = { val next = !prefs.getBoolean(key, item.default); prefs.edit().putBoolean(key, next).apply(); onChanged() }) { Text(if (value) "Etkin" else "Varsayılan", color = Cyan) }
                            "style" -> TextButton(onClick = {
                                val styles = listOf("Sinematik", "Neon Evren", "OLED Minimal", "Premium Cam", "Dashboard", "Uzay Derinliği", "Klasik TV")
                                val current = prefs.getString("selected_style", "Sinematik") ?: "Sinematik"
                                val next = styles[(styles.indexOf(current).coerceAtLeast(0) + 1) % styles.size]
                                prefs.edit().putString("selected_style", next).apply(); applyStyle(next); onChanged()
                            }) { Text(prefs.getString("selected_style", "Sinematik") ?: "Sinematik", color = Cyan) }
                            else -> Switch(checked = value, onCheckedChange = { prefs.edit().putBoolean(key, it).apply(); onChanged() }, colors = SwitchDefaults.colors(checkedThumbColor = Night, checkedTrackColor = Cyan))
                        }
                    }
                }
            }
        }
    }
}

private fun buildSettings(): List<SettingItem> {
    val data = linkedMapOf(
        "Hazır stiller" to listOf("Ekran stili"),
        "Görünüm" to listOf("Dinamik renk paleti", "OLED siyah arka plan", "Cam yüzey efekti", "Vurgu parıltısı", "Gradyan arka plan", "Yüksek kontrast", "Büyük metin", "Kompakt metin", "Sembol animasyonu", "Duvar kâğıdını karart", "Kart köşeleri", "Kart gölgesi"),
        "Ana ekran" to listOf("Karşılama alanını göster", "Tarih ve saati göster", "Hava durumu kartı", "Son kullanılanlar", "Öne çıkan içerik", "Öneri satırı", "Uygulama satırı", "Otomatik sayfa kaydırma", "Ana ekranı kilitle", "Yatay yerleşim", "Açılışta ana sayfayı göster"),
        "Dock" to listOf("Dock'u göster", "Dock etiketleri", "Dock arka planı", "Dock otomatik gizle", "Dock büyütme efekti", "Son uygulamaları dock'a ekle", "Favorileri sabitle", "Dock simge boyutu", "Dock boşlukları", "Dock saydamlığı"),
        "Kartlar" to listOf("Saat kartı", "Takvim kartı", "Hava durumu kartı", "Medya kartı", "Son uygulamalar kartı", "Depolama kartı", "Ağ durumu kartı", "USB cihaz kartı", "Favori içerikler", "Kartları sürükleyerek sırala"),
        "Dynamic Island" to listOf("Akıllı durum kapsülü", "Medya oynatma durumu", "Ses seviyesi bildirimi", "Ağ bağlantısı bildirimi", "USB bağlantısı bildirimi", "Bluetooth bildirimi", "Zamanlayıcı bildirimi", "Genişletilmiş görünüm", "Kapsül titreşimi"),
        "Bildirimler" to listOf("Bildirim merkezini etkinleştir", "Uygulama bildirimleri", "Bildirim geçmişi", "Sessiz bildirimler", "Bildirim rozetleri", "Otomatik temizleme", "Bildirim sesleri", "Rahatsız etmeyin göstergesi"),
        "Animasyonlar" to listOf("Arayüz animasyonları", "Açılış animasyonu", "Kart geçişleri", "Dock geçişleri", "Odak parıltısı", "Arka plan hareketi", "Yumuşak kaydırma", "Az hareket modu", "Animasyon hızı"),
        "Ses" to listOf("Arayüz sesleri", "Odak sesi", "Açılış sesi", "Medya ses göstergesi", "Ses tuşu göstergesi", "Sessiz mod göstergesi"),
        "Uygulamalar" to listOf("Uygulama arama", "Uygulama kategorileri", "Gizli uygulamalar", "Favori uygulamalar", "Son kullanılanlar", "Uygulama bilgisi kısayolu", "Uygulama otomatik yenileme", "Uygulama simge etiketi"),
        "Ekran" to listOf("Ekran parlaklığı kısayolu", "Ekran koruyucu", "Uyku zamanlayıcısı", "Ekran çözünürlüğü kısayolu", "Renk modu kısayolu", "Saat ekran koruyucu"),
        "Kumanda" to listOf("D-pad odak vurgusu", "OK tuşu geri bildirimi", "Uzun basma menüsü", "Geri tuşu davranışı", "Kumanda ipuçları", "Odak hatırlama", "Klavye ile arama"),
        "Erişilebilirlik" to listOf("Yüksek kontrast", "Büyük odak alanı", "Büyük yazı", "Az hareket", "Sesli geri bildirim", "Renk körlüğü dostu vurgu"),
        "Gizlilik" to listOf("Kişisel önerileri kapat", "Kullanım geçmişini tutma", "Bildirim içeriğini gizle", "Tanılama verisi gönderme"),
        "Yedekleme" to listOf("Ayarları dışa aktarma", "Dock düzenini yedekle", "Görünüm yedeği", "Otomatik yedekleme"),
        "Sistem" to listOf("Başlangıçta HayalOS", "Durum çubuğu bilgisi", "Cihaz bilgileri", "Depolama bilgisi", "Ağ bilgisi", "Sistem ayarlarına kısayol", "Güncelleme denetimi"),
        "Gelişmiş" to listOf("Geliştirici seçenekleri", "Deneysel kartlar", "Günlük kayıtları", "Performans modu", "Düşük bellek modu", "Önbellek temizleme", "Tanılama ekranı")
    )
    return data.flatMap { (group, names) -> names.mapIndexed { index, name ->
        val action = name.contains("kısayol") || name.contains("bilgileri")
        val type = when { group == "Hazır stiller" -> "style"; action -> "action"; else -> "toggle" }
        SettingItem(name, when { group == "Hazır stiller" -> "7 hazır ana ekran görünümü arasında geçiş yap"; action -> "Android'in ilgili sistem ekranına güvenli kısayol"; else -> "Bu tercihi cihazında kaydet ve yönet" }, group, type, default = index < 2)
    } }
}

private fun applyStyle(name: String) {
    val palette = when (name) {
        "Neon Evren" -> Color(0xFFFF4FD8) to Color(0xFF6C63FF)
        "OLED Minimal" -> Color(0xFFE6EAF2) to Color(0xFF7B8798)
        "Premium Cam" -> Color(0xFF73E5C2) to Color(0xFF65A8FF)
        "Dashboard" -> Color(0xFFFFC857) to Color(0xFFFF7B54)
        "Uzay Derinliği" -> Color(0xFF8D9BFF) to Color(0xFFCB78FF)
        "Klasik TV" -> Color(0xFF62B5FF) to Color(0xFF4267B2)
        else -> Color(0xFF39DDF2) to Color(0xFF8C78FF)
    }
    AccentColor.value = palette.first
    VioletColor.value = palette.second
}

private fun loadApps(context: Context): List<TvApp> {
    return try {
        val pm = context.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val tv = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        (pm.queryIntentActivities(main, 0) + pm.queryIntentActivities(tv, 0)).mapNotNull { ri ->
            val ai = ri.activityInfo.applicationInfo
            if (ai.packageName == context.packageName) null else TvApp(ri.loadLabel(pm).toString(), ai.packageName, ri.loadIcon(pm))
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase(Locale.getDefault()) }
    } catch (_: Exception) { emptyList() }
}

private fun launchApp(context: Context, packageName: String) {
    try { context.packageManager.getLaunchIntentForPackage(packageName)?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } } catch (_: Exception) { }
}
private fun openSettings(context: Context, action: String) { try { context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { try { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {} } }
private fun nowTime() = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun android.graphics.drawable.Drawable.toBitmapImage(): androidx.compose.ui.graphics.ImageBitmap {
    val bmp = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val oldBounds = copyBounds()
    setBounds(0, 0, canvas.width, canvas.height); draw(canvas); bounds = oldBounds
    return bmp.asImageBitmap()
}
