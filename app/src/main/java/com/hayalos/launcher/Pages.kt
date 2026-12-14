package com.hayalos.launcher

import android.app.Activity
import android.content.Intent
import androidx.compose.material.icons.rounded.Mic
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent as AndroidKeyEvent
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hayalos.launcher.service.HayalNotificationListener
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

val TrLocale = Locale("tr")

fun orderApps(list: List<TvApp>, cfg: Cfg, store: Store): List<TvApp> {
    val sorted = when (cfg.sort.intValue) {
        1 -> list.sortedWith(compareByDescending<TvApp> { store.counts[it.pkg] ?: 0 }.thenBy { it.label.lowercase(TrLocale) })
        2 -> list.sortedWith(compareByDescending<TvApp> { store.last[it.pkg] ?: 0L }.thenBy { it.label.lowercase(TrLocale) })
        else -> list.sortedBy { it.label.lowercase(TrLocale) }
    }
    return if (cfg.favFirst.value) sorted.sortedByDescending { it.pkg in store.favorites } else sorted
}

// ───────────────────────── Açılış animasyonu ─────────────────────────
/** Açılış animasyonu: marka görseli yumuşakça belirir, yavaşça yakınlaşır; halka altın renkte dolar. Herhangi bir tuşla atlanır. */
@Composable
fun BootScreen() {
    val img = androidx.compose.ui.graphics.ImageBitmap.imageResource(R.drawable.hayalos_splash)
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(3200, easing = LinearEasing)) }
    Canvas(Modifier.fillMaxSize().background(Color.Black)) {
        val v = p.value
        val fade = minOf((v / 0.18f).coerceIn(0f, 1f), ((1f - v) / 0.1f).coerceIn(0f, 1f))
        val s = maxOf(size.width / img.width, size.height / img.height) * (1f + 0.06f * v)
        val dw = img.width * s; val dh = img.height * s
        val ox = (size.width - dw) / 2f; val oy = (size.height - dh) / 2f
        drawImage(img, dstOffset = androidx.compose.ui.unit.IntOffset(ox.toInt(), oy.toInt()), dstSize = androidx.compose.ui.unit.IntSize(dw.toInt(), dh.toInt()), alpha = fade)
        // Görseldeki halkanın üstünde ilerleyen altın yay (halka görselde ~ (0.499, 0.726), yarıçap ~0.0215 genişlik)
        val c = Offset(ox + 0.499f * dw, oy + 0.726f * dh); val r = 0.0215f * dw
        drawArc(Color(0xFFFFC21A), -90f, 360f * ((v - 0.12f) / 0.8f).coerceIn(0f, 1f), false, Offset(c.x - r, c.y - r), androidx.compose.ui.geometry.Size(2 * r, 2 * r),
            alpha = fade, style = androidx.compose.ui.graphics.drawscope.Stroke(0.0045f * dw, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
}

// ───────────────────────── Ortak parçalar ─────────────────────────
@Composable
fun PageHeader(title: String, subtitle: String, onBack: () -> Unit, right: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        HLogo(36.dp)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, color = Ink.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Ink.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.weight(1f))
        right()
        Spacer(Modifier.width(8.dp))
        GlassButton("Ana ekran", Icons.Rounded.Home, onClick = onBack)
    }
}

/** İki adımlı onay: aynı anahtara art arda basınca (yeni durum, işlemi yap). */
fun confirmStep(armed: String, key: String): Pair<String, Boolean> = if (armed == key) "" to true else key to false

data class SRow(val title: String, val desc: String, val value: String, val onClick: () -> Unit)

@Composable
fun SettingsList(rows: List<SRow>, modifier: Modifier = Modifier) {
    val h = LocalTheme.current.hues
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
        items(rows) { r ->
            FocusBox(Modifier.fillMaxWidth(), RoundedCornerShape(14.dp), onClick = r.onClick) { f ->
                Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.title, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(r.desc, color = Ink.muted, fontSize = 10.sp)
                    }
                    Text(r.value, color = if (f) h.a else Ink.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun onOff(b: Boolean) = if (b) "Açık" else "Kapalı"

// ───────────────────────── Uygulama menüsü ─────────────────────────
@Composable
fun AppSheet(
    app: TvApp, store: Store, onDismiss: () -> Unit, onOpen: () -> Unit, onRename: () -> Unit,
    onInfo: () -> Unit, onRemove: () -> Unit, onIcon: () -> Unit = {}, onIconReset: (() -> Unit)? = null, onFolder: () -> Unit = {}
) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(80); try { fr.requestFocus() } catch (_: Exception) {} }
    val fav = app.pkg in store.favorites
    val inDock = app.pkg in store.dock
    val hidden = app.pkg in store.hidden
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.width(330.dp).heightIn(max = 470.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF2101828))
                .padding(18.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(app.icon, null, Modifier.size(56.dp))
            Text(app.label, color = Ink.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(app.pkg, color = Ink.muted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            GlassButton("Aç", Icons.Rounded.PlayArrow, Modifier.fillMaxWidth().focusRequester(fr), onClick = onOpen)
            GlassButton(if (fav) "Favorilerden çıkar" else "Favorilere ekle", if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, Modifier.fillMaxWidth()) { store.toggleFav(app.pkg); onDismiss() }
            GlassButton(if (inDock) "Dock'tan çıkar" else "Dock'a ekle", Icons.Rounded.Apps, Modifier.fillMaxWidth()) { store.toggleDock(app.pkg); onDismiss() }
            if (inDock) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassButton("← Sola taşı", Icons.Rounded.Apps, Modifier.weight(1f)) { store.moveDock(app.pkg, -1) }
                GlassButton("Sağa taşı →", Icons.Rounded.Apps, Modifier.weight(1f)) { store.moveDock(app.pkg, 1) }
            }
            GlassButton("Yeniden adlandır", Icons.Rounded.Edit, Modifier.fillMaxWidth(), onClick = onRename)
            GlassButton("Klasörler…", Icons.Rounded.Folder, Modifier.fillMaxWidth(), onClick = onFolder)
            GlassButton("Özel simge seç", Icons.Rounded.Apps, Modifier.fillMaxWidth(), onClick = onIcon)
            if (onIconReset != null) GlassButton("Varsayılan simge", Icons.Rounded.Home, Modifier.fillMaxWidth(), onClick = onIconReset)
            GlassButton(if (hidden) "Göster" else "Gizle", if (hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, Modifier.fillMaxWidth()) { store.toggleHidden(app.pkg); onDismiss() }
            GlassButton("Uygulama bilgisi", Icons.Rounded.Info, Modifier.fillMaxWidth(), onClick = onInfo)
            GlassButton("Kaldır (sistem ekranı)", Icons.Rounded.Delete, Modifier.fillMaxWidth(), onClick = onRemove)
        }
    }
}

@Composable
fun RenameDialog(app: TvApp, store: Store, original: String, onDismiss: () -> Unit) {
    val h = LocalTheme.current.hues
    var text by remember { mutableStateOf(store.names[app.pkg] ?: original) }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(120); try { fr.requestFocus() } catch (_: Exception) {} }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.width(360.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF2101828)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Uygulama adı", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Yalnızca HayalOS içinde görünür. Orijinal uygulama değişmez.", color = Ink.muted, fontSize = 10.sp)
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth().focusRequester(fr),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink.text, unfocusedTextColor = Ink.text, focusedBorderColor = h.a, unfocusedBorderColor = Ink.line, cursorColor = h.a)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Kaydet", Icons.Rounded.Edit) { store.rename(app.pkg, text); onDismiss() }
                GlassButton("Varsayılan ad", Icons.Rounded.Home) { store.rename(app.pkg, ""); onDismiss() }
            }
        }
    }
}

// ───────────────────────── Uygulama merkezi ─────────────────────────
const val FOLDER_PREFIX = "▣ "
val AppTabs = listOf("Tümü", "Kullanıcı", "Sistem", "Oyun", "Medya", "Favoriler", "Son kullanılan", "Son yüklenen", "Gizli")

@Composable
fun AppsPage(ui: UiCtx, all: List<TvApp>, initialTab: String, onBack: () -> Unit) {
    val cfg = ui.cfg; val store = ui.store
    var tab by remember { mutableStateOf(if (initialTab in AppTabs) initialTab else "Tümü") }
    val sortNames = listOf("Alfabetik", "En çok kullanılan", "Son kullanılan")
    val visible = all.filter { it.pkg !in store.hidden }
    val list = when (tab) {
        "Kullanıcı" -> orderApps(visible.filter { !it.system }, cfg, store)
        "Sistem" -> orderApps(visible.filter { it.system }, cfg, store)
        "Oyun" -> orderApps(visible.filter { it.kind == Kind.GAME }, cfg, store)
        "Medya" -> orderApps(visible.filter { it.kind == Kind.VIDEO || it.kind == Kind.MUSIC }, cfg, store)
        "Favoriler" -> orderApps(visible.filter { it.pkg in store.favorites }, cfg, store)
        "Son kullanılan" -> visible.filter { (store.last[it.pkg] ?: 0L) > 0L }.sortedByDescending { store.last[it.pkg] ?: 0L }
        "Son yüklenen" -> visible.sortedByDescending { it.installed }
        "Gizli" -> orderApps(all.filter { it.pkg in store.hidden }, cfg, store)
        else -> if (tab.startsWith(FOLDER_PREFIX)) (store.folders[tab.removePrefix(FOLDER_PREFIX)] ?: emptyList()).mapNotNull { p -> visible.firstOrNull { it.pkg == p } } else orderApps(visible, cfg, store)
    }
    val h = LocalTheme.current.hues
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Uygulama merkezi", list.size.toString() + " uygulama • uzun bas veya Menü tuşu: seçenekler", onBack) {
            GlassButton("Sıralama: " + sortNames[cfg.sort.intValue.coerceIn(0, 2)], Icons.Rounded.Tune) { cfg.cycle("sort", cfg.sort, 3) }
            Spacer(Modifier.width(8.dp))
            GlassButton("Ara", Icons.Rounded.Search) { ui.go("search") }
            if (tab.startsWith(FOLDER_PREFIX)) { Spacer(Modifier.width(8.dp)); GlassButton("Klasörü sil", Icons.Rounded.Delete) { store.deleteFolder(tab.removePrefix(FOLDER_PREFIX)); tab = "Tümü" } }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            items(AppTabs + store.folders.keys.map { FOLDER_PREFIX + it }) { t -> GlassButton(t, if (t.startsWith(FOLDER_PREFIX)) Icons.Rounded.Folder else Icons.Rounded.Apps, selected = tab == t) { tab = t } }
        }
        if (list.isEmpty()) Text(
            when (tab) { "Favoriler" -> "Henüz favori yok."; "Son kullanılan" -> "Henüz uygulama açılmadı."; "Gizli" -> "Gizli uygulama yok."; else -> "Bu kategoride uygulama yok." },
            color = Ink.muted, fontSize = 12.sp
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(120.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(5.dp)
        ) {
            items(list, key = { it.pkg }) { app ->
                FocusBox(Modifier.fillMaxWidth().aspectRatio(1.05f), LocalTheme.current.shape(-6.dp), onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { f ->
                    Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Image(app.icon, null, Modifier.size(50.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(app.label, color = if (f) Ink.text else Ink.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                    if (app.pkg in store.favorites) Icon(Icons.Rounded.Star, null, tint = h.a, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(13.dp))
                }
            }
        }
    }
}

// ───────────────────────── Arama ─────────────────────────
@Composable
fun SearchPage(ui: UiCtx, apps: List<TvApp>, onBack: () -> Unit) {
    val h = LocalTheme.current.hues
    var q by remember { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(150); try { fr.requestFocus() } catch (_: Exception) {} }
    val results = if (q.isBlank()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
    val ctxS = LocalContext.current
    val tv = rememberTvItems()
    val contentHits = remember(q, tv) { if (q.isBlank()) emptyList() else (tv ?: emptyList()).filter { it.title.contains(q, ignoreCase = true) }.take(20) }
    val appBy = remember(apps) { apps.associateBy { it.pkg } }
    val voice = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { q = it }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Ara", "Uygulama veya içerik adını yaz ya da söyle", onBack)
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
        Spacer(Modifier.height(8.dp))
        GlassButton("Sesle ara", Icons.Rounded.Mic) {
            try {
                voice.launch(Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "tr-TR"))
            } catch (_: Exception) { Toast.makeText(ctxS, "Bu cihazda sesli arama bileşeni yok", Toast.LENGTH_LONG).show() }
        }
        Spacer(Modifier.height(8.dp))
        if (contentHits.isNotEmpty()) {
            Text("İçerik önerilerinde bulunanlar", color = Ink.muted, fontSize = 11.sp)
            androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(contentHits) { PosterCard(it, appBy[it.pkg], Modifier.width(108.dp).fillMaxHeight()) }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (results.isEmpty() && contentHits.isEmpty()) Text("Sonuç yok.", color = Ink.muted)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(120.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(5.dp)
        ) {
            items(results, key = { it.pkg }) { app ->
                FocusBox(Modifier.fillMaxWidth().aspectRatio(1.05f), LocalTheme.current.shape(-6.dp), onLongClick = { ui.sheet(app) }, onClick = { ui.open(app) }) { f ->
                    Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Image(app.icon, null, Modifier.size(50.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(app.label, color = if (f) Ink.text else Ink.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// ───────────────────────── Bildirimler ─────────────────────────
@Composable
fun NotifPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val h = LocalTheme.current.hues
    val rev = HayalNotificationListener.rev
    val list = remember(rev) { HayalNotificationListener.items.toList() }
    val fmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
    val upd = Updates.latest
    val hasUpd = Updates.hasNew() && upd != null
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Bildirim merkezi", list.size.toString() + " bildirim" + (if (hasUpd) " • 1 güncelleme" else "") + " • yalnızca bu cihazda tutulur", onBack) {
            GlassButton("Temizle", Icons.Rounded.Delete) { HayalNotificationListener.clearAll() }
            Spacer(Modifier.width(8.dp))
            GlassButton("Erişim izni", Icons.Rounded.Notifications) { ui.system("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS") }
        }
        if (list.isEmpty() && !hasUpd) Text("Henüz bildirim yok. Bildirimleri görmek için HayalOS'a bildirim erişimi ver.", color = Ink.muted, fontSize = 12.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (hasUpd) item(key = "upd") {
                Panel(Modifier.fillMaxWidth(), onClick = { ui.go("update") }) {
                    Text("HayalOS " + upd!!.tag + " yayınlandı", color = Ink.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Update Center'ı açmak için OK", color = Ink.muted, fontSize = 11.sp)
                    Text("HayalOS • güncelleme", color = h.c, fontSize = 9.sp)
                }
            }
            items(list, key = { it.key }) { n ->
                val app = ui.apps.firstOrNull { it.pkg == n.packageName }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Panel(Modifier.weight(1f), onClick = {
                        val pi = n.intent
                        val ok = try { if (pi != null) { pi.send(); true } else false } catch (_: Exception) { false }
                        if (!ok && app != null) ui.open(app)
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (app != null) { Image(app.icon, null, Modifier.size(30.dp)); Spacer(Modifier.width(10.dp)) }
                            Column(Modifier.weight(1f)) {
                                Text(n.title, color = Ink.text, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(n.body, color = Ink.muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text((app?.label ?: n.packageName), color = h.a, fontSize = 9.sp)
                            }
                            Text(fmt.format(Date(n.time)), color = Ink.muted, fontSize = 10.sp)
                        }
                    }
                    IconBtn(Icons.Rounded.Delete) { HayalNotificationListener.dismiss(n.key) }
                }
            }
        }
    }
}

// ───────────────────────── Kontrol merkezi ─────────────────────────
@Composable
private fun CCTile(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    FocusBox(modifier, LocalTheme.current.shape(-4.dp), onClick = onClick) { f ->
        Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = if (f) h.a else Ink.text, modifier = Modifier.size(24.dp))
            Column {
                Text(title, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(sub, color = Ink.muted, fontSize = 9.sp, maxLines = 1)
            }
        }
    }
}

@Composable
fun ControlCenterPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val audio = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var vol by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)) }
    val s = ui.live.stats
    fun setVol(dir: Int) {
        try { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI) } catch (_: Exception) {}
        vol = audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp).verticalScroll(rememberScrollState())) {
        PageHeader("Kontrol merkezi", "Menü tuşu ile her yerden açılır • işlemler cihaz yetkilerine göre çalışır", onBack)
        val tiles = listOf<Triple<String, String, Pair<androidx.compose.ui.graphics.vector.ImageVector, () -> Unit>>>(
            Triple("Wi‑Fi", s.net, Icons.Rounded.Wifi to { ui.system(Settings.ACTION_WIFI_SETTINGS) }),
            Triple("Bluetooth", when (ui.live.bluetooth) { true -> "Açık"; false -> "Kapalı"; null -> "Desteklenmiyor" }, Icons.Rounded.Bluetooth to { ui.system(Settings.ACTION_BLUETOOTH_SETTINGS) }),
            Triple("Ses +", "%$vol", Icons.Rounded.VolumeUp to { setVol(AudioManager.ADJUST_RAISE) }),
            Triple("Ses −", "%$vol", Icons.Rounded.VolumeDown to { setVol(AudioManager.ADJUST_LOWER) }),
            Triple("Ekran", "Çözünürlük ve görüntü", Icons.Rounded.Tune to { ui.system(Settings.ACTION_DISPLAY_SETTINGS) }),
            Triple("Uygulama yönetimi", "Android uygulamaları", Icons.Rounded.Apps to { ui.system(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS) }),
            Triple("Depolama", s.storageText, Icons.Rounded.Storage to { ui.system(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) }),
            Triple("Ekran koruyucu", "Sistem ayarı", Icons.Rounded.Dashboard to { ui.system("android.settings.DREAM_SETTINGS") }),
            Triple("Renk teması", paletteTitle(LocalTheme.current), Icons.Rounded.Dashboard to { ui.cfg.nextPalette() }),
            Triple("Bildirimler", ui.live.notifCount.toString() + " bildirim", Icons.Rounded.Notifications to { ui.go("notif") }),
            Triple("Orbit", "Dairesel gezinme", Icons.Rounded.Dashboard to { ui.go("orbit") }),
            Triple("Android ayarları", "Tüm sistem ayarları", Icons.Rounded.Settings to { ui.system(Settings.ACTION_SETTINGS) })
        )
        tiles.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().height(84.dp).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (t, sub, ic) -> CCTile(t, sub, ic.first, Modifier.weight(1f).fillMaxHeight(), ic.second) }
            }
        }
        Panel(Modifier.fillMaxWidth(), "Sistem bilgisi") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                MiniRing(s.ramPct, "RAM", 64.dp)
                MiniRing(s.storagePct, "Depolama", 64.dp)
                ui.live.battery?.let { MiniRing(it, "Pil", 64.dp) }
                Column {
                    Text(deviceName(), color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")", color = Ink.muted, fontSize = 10.sp)
                    Text("Bellek: " + s.ramText, color = Ink.muted, fontSize = 10.sp)
                    Text("USB aygıt: " + ui.live.usb, color = Ink.muted, fontSize = 10.sp)
                    Text("HayalOS " + BuildConfig.VERSION_NAME + " Cosmic Infinity", color = Ink.muted, fontSize = 10.sp)
                }
            }
        }
    }
}



// ───────────────────────── Yedekleme ─────────────────────────
private fun backupFile(ctx: Context): File = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "hayalos-backup.json")

fun exportBackup(ctx: Context): String? = try {
    val p = ctx.getSharedPreferences("hayalos_v2", Context.MODE_PRIVATE)
    val out = JSONObject()
    p.all.forEach { (k, v) ->
        val o = JSONObject()
        when (v) {
            is Int -> { o.put("t", "i"); o.put("v", v) }
            is Long -> { o.put("t", "l"); o.put("v", v) }
            is Boolean -> { o.put("t", "b"); o.put("v", v) }
            is String -> { o.put("t", "s"); o.put("v", v) }
            is Set<*> -> { o.put("t", "set"); o.put("v", JSONArray(v.map { it.toString() })) }
            else -> return@forEach
        }
        out.put(k, o)
    }
    val root = JSONObject().put("app", "HayalOS").put("version", 3).put("prefs", out)
    val f = backupFile(ctx)
    f.writeText(root.toString(2))
    f.absolutePath
} catch (_: Exception) { null }

/** Bozuk yedekleri kontrol eder; başarılıysa true. */
fun importBackup(ctx: Context): Boolean {
    return try {
        val f = backupFile(ctx)
        if (!f.exists()) return false
        val root = JSONObject(f.readText())
        if (root.optString("app") != "HayalOS") return false
        val prefs = root.getJSONObject("prefs")
        val e = ctx.getSharedPreferences("hayalos_v2", Context.MODE_PRIVATE).edit().clear()
        prefs.keys().forEach { k ->
            val o = prefs.getJSONObject(k)
            when (o.getString("t")) {
                "i" -> e.putInt(k, o.getInt("v"))
                "l" -> e.putLong(k, o.getLong("v"))
                "b" -> e.putBoolean(k, o.getBoolean("v"))
                "s" -> e.putString(k, o.getString("v"))
                "set" -> { val a = o.getJSONArray("v"); e.putStringSet(k, (0 until a.length()).map { a.getString(it) }.toSet()) }
            }
        }
        e.commit()
    } catch (_: Exception) { false }
}

private fun Context.findActivity(): Activity? {
    var c = this
    while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
    return null
}

// ───────────────────────── Tuş test ekranı ─────────────────────────
@Composable
fun KeyTestPage(onBack: () -> Unit) {
    val log = remember { mutableStateListOf<String>() }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(100); try { fr.requestFocus() } catch (_: Exception) {} }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)
            .onPreviewKeyEvent { e ->
                if (e.key == Key.Back) false else {
                    val n = e.nativeKeyEvent
                    log.add(0, AndroidKeyEvent.keyCodeToString(n.keyCode) + " (" + n.keyCode + ") • scan " + n.scanCode + " • " + (if (e.type == KeyEventType.KeyDown) "BAS" else "BIRAK"))
                    while (log.size > 14) log.removeAt(log.lastIndex)
                    true
                }
            }
            .focusRequester(fr).focusable()
    ) {
        PageHeader("Tuş test ekranı", "Kumandada bir tuşa bas • Geri tuşu çıkar", onBack)
        if (log.isEmpty()) Text("Henüz tuş basılmadı.", color = Ink.muted, fontSize = 12.sp)
        log.forEachIndexed { i, l -> Text(l, color = if (i == 0) LocalTheme.current.hues.a else Ink.muted, fontSize = if (i == 0) 18.sp else 12.sp, fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal) }
    }
}

// ───────────────────────── Ayarlar ─────────────────────────
@Composable
fun SettingsPage(ui: UiCtx, all: List<TvApp>, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = ui.cfg; val store = ui.store
    val tabs = listOf("Menü", "Akıllı sahneler", "Genel", "Görünüm", "Okunurluk ve erişim", "Saat ve selam", "Veri ve gizlilik", "Ana ekran", "Uygulamalar", "Dock", "Orbit", "Profiller", "Çocuk uygulamaları", "Performans", "Yedekleme", "Kumanda", "Güvenlik (ADB)", "Sistem")
    val childStore = remember { Store(ctx.getSharedPreferences(ProfileIds.prefsName(ProfileIds.CHILD), android.content.Context.MODE_PRIVATE)) }
    val dockRowsN = listOf("Tek sıra", "Çift sıra", "Üç sıra"); val dockStyleN = listOf("Tema", "Cam hap", "Yüzen", "Minimal", "Klasik", "Keskin"); val safeN = listOf("Kapalı", "Küçük", "TV (%5)", "Geniş"); val dockIconN = listOf("Tema", "Daire", "Yuvarlak kare", "Kare"); val dockBgN = listOf("Tema", "Şeffaf", "Koyu")
    val prof = ui.prof
    var tab by remember { mutableStateOf(0) }
    var nameEdit by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf("") }
    var keyEdit by remember { mutableStateOf(false) }
    if (keyEdit) TextEditDialog("TMDB API anahtarı", "themoviedb.org'da ücretsiz hesap açıp Ayarlar → API'den aldığın v3 anahtarı yapıştır. Boş bırakırsan TMDB kullanılmaz. Anahtar yalnızca bu cihazda saklanır.", c.tmdbKey.value, { v -> c.saveTmdbKey(v); keyEdit = false }) { keyEdit = false }
    if (nameEdit) TextEditDialog("Karşılama adı", "Selamda görünür (en çok 20 karakter). Boş bırakırsan yalnızca selam gösterilir. Yalnızca bu cihazda saklanır.", c.userName.value, { v -> c.saveName(v); nameEdit = false }) { nameEdit = false }
    val glassN = listOf("Düşük", "Orta", "Yüksek"); val growN = listOf("Düşük", "Orta", "Yüksek")
    val countN = listOf("5 uygulama", "7 uygulama", "9 uygulama"); val curveN = listOf("Düz", "Orta", "Derin"); val sizeN = listOf("Küçük", "Orta", "Büyük")
    val sortN = listOf("Alfabetik", "En çok kullanılan", "Son kullanılan")

    val rows: List<SRow> = when (tabs[tab]) {
        "Menü" -> listOf(
            SRow("Uygulamalar", "Tüm uygulamalar ve kategoriler", "Aç") { ui.goApps("Tümü") },
            SRow("Favoriler", store.favorites.size.toString() + " favori uygulama", "Aç") { ui.goApps("Favoriler") },
            SRow("Son kullanılanlar", "HayalOS'tan açtıkların", "Aç") { ui.goApps("Son kullanılan") },
            SRow("Ara", "Uygulama ara", "Aç") { ui.go("search") },
            SRow("Widget Studio", "Widget'ları aç/kapat", "Aç") { ui.go("widgets") },
            SRow("Orbit", "Dairesel uygulama gezintisi", "Aç") { ui.go("orbit") },
            SRow("Kontrol merkezi", "Sistem kısayolları ve bilgi", "Aç") { ui.go("control") },
            SRow("Hızlı ayarlar", "Wi‑Fi, Bluetooth, ses", "Aç") { ui.quick() },
            SRow("Bildirimler", ui.live.notifCount.toString() + " bildirim", "Aç") { ui.go("notif") },
            SRow("Kart merkezi", "Hava, namaz, döviz, haber", "Aç") { ui.go("cards") },
            SRow("TV Input Manager", "HDMI ve harici girişler", "Aç") { ui.go("tvinput") },
            SRow("Icon Studio", "Simge biçimi, arka planı, boyutu", "Aç") { ui.go("icons") },
            SRow("Canlı TV: son kanalla aç", "Ana ekrandaki Canlı TV düğmesi listeye değil, en son izlediğin kanala gider", onOff(c.tvResume.value)) { c.flip("tvResume", c.tvResume) },
            SRow("Canlı TV (IPTV)", "Kendi M3U listen ve XMLTV rehberinle tam ekran oynatıcı (Media3)", "Aç") { ui.go("iptv") },
            SRow("HayStore", "Açık kaynaklı ve resmî TV uygulamalarını GitHub / Play Store'dan kur, güncelle, aç, kaldır", "Aç") { ui.go("market") },
            SRow("Oyun odası", "2048, Yılan, Blok Düşür; XOX, Dört Taş, Hafıza ve Mangala (Kalaha kuralları)", "Aç") { ui.go("games") },
            SRow("Telefonla düzenle", "Telefondan tema, widget ve not ayarla (yerel ağ, kodlu)", "Aç") { ui.go("phone") },
            SRow("Ses kontrol merkezi", "Ses profilleri ve açılış sesi", "Aç") { ui.go("audio") },
            SRow("Fotoğraf çerçevesi", "Kendi fotoğraflarınla çerçeve", "Aç") { ui.go("frame") },
            SRow("Duvar kâğıdı merkezi", "Özel görsel, karartma, bulanıklık", "Aç") { ui.go("wallpaper") },
            SRow("Performance Lab", "RAM grafiği ve açılış ölçümleri", "Aç") { ui.go("perf") },
            SRow("Update Center", if (Updates.hasNew()) "Yeni sürüm: " + (Updates.latest?.tag ?: "") else "Yeni sürüm denetimi", if (Updates.hasNew()) "Güncelle" else "Aç") { ui.go("update") }
        )
        "Akıllı sahneler" -> listOf(
            SRow("Sinema modu", "SİNEMA stili + Obsidyen, hafif karartma, sade widget'lar", "Uygula") { c.applyPreset("cinema") },
            SRow("Oyun modu", "SAHNE stili + Aurora, büyük odak", "Uygula") { c.applyPreset("game") },
            SRow("Gece modu", "VİTRİN + Obsidyen, animasyonsuz, orta karartma, otomatik gece", "Uygula") { c.applyPreset("night") },
            SRow("Minimal mod", "VİTRİN stili, yalnızca saat ve dock", "Uygula") { c.applyPreset("minimal") },
            SRow("Tasarruf modu", "Animasyon ve cam efekti kapalı, hızlı başlatma", "Uygula") { c.applyPreset("saver") },
            SRow("Varsayılan görünüm", "SİNEMA + Cosmic ve tüm widget'lar açık", "Uygula") { c.applyPreset("default") }
        )
        "Genel" -> listOf(
            SRow("Ekran koruyucu", "Boşta kalınca fotoğraf çerçevesi tam ekran açılır; herhangi bir tuş kapatır (çerçevede fotoğraf gerekir)",
                if (Idle.saverMin == 0) "Kapalı" else Idle.saverMin.toString() + " dk") {
                val o = Idle.saverOptions; Idle.setSaverMin(ctx, o[(o.indexOf(Idle.saverMin) + 1) % o.size])
            },
            SRow("Açılışta uygulama başlat", "TV açılınca seçilen uygulama otomatik açılır (cihaz açıldıktan sonraki ilk 3 dk). Seçenekler: dock ve favoriler",
                if (Idle.bootApp.isBlank()) "Kapalı" else (all.firstOrNull { it.pkg == Idle.bootApp }?.label ?: "Kapalı")) {
                val cand = listOf("") + (ui.dock + ui.favorites).map { it.pkg }.distinct()
                Idle.setBootApp(ctx, cand[(cand.indexOf(Idle.bootApp) + 1) % cand.size])
            },
            SRow("TMDB afiş ve içerik", "Kurulu Netflix, Prime, Disney+ vb. için o platformun popüler film ve dizilerini afişli çeker (kendi ücretsiz TMDB anahtarınla). Bu ürün TMDB API'sini kullanır ancak TMDB tarafından onaylanmamıştır", if (c.tmdbKey.value.isBlank()) "Anahtar yok" else if (Tmdb.error.isNotBlank()) Tmdb.error else "Açık") { keyEdit = true },
            SRow("Çevrimiçi film/dizi önerileri", "VİTRİN PRO raflarına afişli popüler film ve diziler ekler (Stremio Cinemeta); açınca cinemeta kataloğuna kişisel veri içermeyen istek gider", onOff(c.onlineRec.value)) { c.flip("onlineRec", c.onlineRec) },
            SRow("Ekran yönü", "Telefon ve tabletlerde ana ekranı yatay kilitler (TV'de etkisi yoktur)", if (c.landLock.value) "Yatay kilitli" else "Otomatik") { c.flip("landLock", c.landLock) },
            SRow("Ekran hep açık", "HayalOS açıkken TV ekranı kendiliğinden kararmaz (sistem uykusunu engeller)", onOff(c.keepOn.value)) { c.flip("keepOn", c.keepOn) },
            SRow("Açılış animasyonu", "Parçacık, logo ve portal animasyonu", onOff(c.boot.value)) { c.flip("boot", c.boot) },
            SRow("Şehir", "Hava durumu ve namaz vakitleri için", ui.city.name) { c.cycle("city", c.city, Cities.size) }
        )
        "Görünüm" -> listOf(
            SRow("Ana ekran stili", LayoutStyles.first { it.id == LocalTheme.current.layout }.tagline, layoutTitle(LocalTheme.current)) { c.nextLayout() },
            SRow("ORBIT yazıları", "ORBIT kart başlığı ile saat ve tarih yazıları: görseldeki gibi İngilizce (Continue Watching, 10:42 PM) ya da Türkçe", if (c.orbitEn.value) "Görseldeki gibi" else "Türkçe") { c.flip("orbitEn", c.orbitEn) },
            SRow("Renk teması", "Renkler, cam yüzey ve arka plan", paletteTitle(LocalTheme.current)) { c.nextPalette() },
            SRow("Cam şeffaflığı", "Panel yüzey yoğunluğu", glassN[c.glass.intValue.coerceIn(0, 2)]) { c.cycle("glass", c.glass, 3) },
            SRow("Köşe yuvarlaklığı", "Kartların ve panellerin köşeleri", listOf("Keskin", "Tema", "Yuvarlak", "Çok yuvarlak")[c.cornerLvl.intValue.coerceIn(0, 3)]) { c.cycle("cornerLvl", c.cornerLvl, 4) },
            SRow("Animasyonlar", "Arka plan ve geçiş hareketleri (kapatınca düşük donanımda akıcı)", onOff(c.anim.value)) { c.flip("anim", c.anim) },
            SRow("Animasyon hızı", "Odak, kart geçişleri ve hareketli afişler", listOf("Hızlı", "Normal", "Yavaş", "Kapalı")[c.animSpeed.intValue.coerceIn(0, 3)]) { c.cycle("animSpeed", c.animSpeed, 4) },
            SRow("Canlı hava sahnesi", "Yağmur, kar, sis, güneş ve yıldızlı gece; seçili şehrin gerçek havasına göre", onOff(c.wxScene.value)) { c.flip("wxScene", c.wxScene) },
            SRow("Odak ışığı", "Odaktaki uygulamanın rengi arka planı aydınlatır", onOff(c.focusGlow.value)) { c.flip("focusGlow", c.focusGlow) },
            SRow("Tema belleği", "Her tema kendi simge, odak ve dock ayarını hatırlar", onOff(c.themeMem.value)) { c.flip("themeMem", c.themeMem) },
            SRow("Uygulama adları", "Simgelerin altındaki yazılar", listOf("Hep göster", "Yalnızca odakta", "Gizle")[c.labelMode.intValue.coerceIn(0, 2)]) { c.cycle("labelMode", c.labelMode, 3) }
        )
        "Okunurluk ve erişim" -> listOf(
            SRow("Yazı boyutu", "Tüm arayüz yazıları (uzaktan okunurluk için)", listOf("Küçük", "Normal", "Büyük", "Çok büyük")[c.fontLvl.intValue.coerceIn(0, 3)]) { c.cycle("fontLvl", c.fontLvl, 4) },
            SRow("Büyük yazı", "Tüm yazıları %20 büyütür", onOff(c.bigText.value)) { c.flip("bigText", c.bigText) },
            SRow("Arayüz ölçeği", "720p / 4K TV'lerde her şeyi küçültür veya büyütür • " + ctx.resources.displayMetrics.let { it.widthPixels.toString() + "×" + it.heightPixels + ", " + it.densityDpi + " dpi" }, listOf("%85", "%100", "%115", "%130")[c.uiScale.intValue.coerceIn(0, 3)]) { c.cycle("uiScale", c.uiScale, 4) },
            SRow("TV güvenli alanı", "Eski TV'lerde kenarlardan kırpılmayı önler", safeN[c.safe.intValue.coerceIn(0, 3)]) { c.cycle("safe", c.safe, 4) },
            SRow("Odak çerçevesi", "Kumandayla seçili öğenin çerçevesi", listOf("Standart", "Kalın", "Parlak", "Beyaz (yüksek karşıtlık)")[c.focusRing.intValue.coerceIn(0, 3)]) { c.cycle("focusRing", c.focusRing, 4) },
            SRow("Odak büyümesi", "Seçili öğenin büyüme miktarı", growN[c.focusGrow.intValue.coerceIn(0, 2)]) { c.cycle("focusGrow", c.focusGrow, 3) },
            SRow("Tuş ipuçları", "Ekranın köşesinde kumanda ipucu gösterir", onOff(c.keyHints.value)) { c.flip("keyHints", c.keyHints) },
            SRow("Gece karartma", "Launcher arayüzünü karartır (diğer uygulamaları etkilemez)", listOf("Kapalı", "Hafif", "Orta", "Güçlü")[c.dimLvl.intValue.coerceIn(0, 3)]) { c.cycle("dimLvl", c.dimLvl, 4) },
            SRow("Otomatik gece", "23:00-07:00 arası en az orta karartma uygular", onOff(c.autoNight.value)) { c.flip("autoNight", c.autoNight) }
        )
        "Saat ve selam" -> listOf(
            SRow("24 saat biçimi", "Kapalıyken 12 saat", onOff(c.clock24.value)) { c.flip("clock24", c.clock24) },
            SRow("Saniyeli saat", "Ana ekran saatinde saniyeyi de gösterir", onOff(c.clockSec.value)) { c.flip("clockSec", c.clockSec) },
            SRow("Tarihi göster", "Saatin altında gün ve tarih", onOff(c.showDate.value)) { c.flip("showDate", c.showDate) },
            SRow("Karşılama adı", "Ana ekran selamında adın görünür", if (c.userName.value.isBlank()) "Ayarlanmadı" else c.userName.value) { nameEdit = true },
            SRow("Döviz kuru (VİTRİN PRO)", "Üst çubukta USD / EUR; açınca open.er-api.com'dan kur çekilir (kişisel veri gitmez)", onOff(c.showFx.value)) { c.flip("showFx", c.showFx) },
            SRow("Gram altın (VİTRİN PRO)", "Üst çubukta gram altın (TL); açınca ücretsiz xaus.com'dan fiyat çekilir (kişisel veri gitmez). Gösterge niteliğindedir, alım-satım fiyatı değildir", onOff(c.showGold.value)) { c.flip("showGold", c.showGold) },
            SRow("Saat boyutu", "Ana ekran saatinin büyüklüğü", listOf("Küçük", "Normal", "Büyük")[c.clockSize.intValue.coerceIn(0, 2)]) { c.cycle("clockSize", c.clockSize, 3) },
            SRow("Tarih biçimi", "Saatin altındaki tarih", listOf("Uzun", "Kısa", "Sayısal")[c.dateFmt.intValue.coerceIn(0, 2)]) { c.cycle("dateFmt", c.dateFmt, 3) }
        )
        "Veri ve gizlilik" -> {
            fun danger(key: String, title: String, desc: String, count: Int, act: () -> Unit) =
                SRow(title, if (armed == key) "Emin misin? Onaylamak için tekrar bas, vazgeçmek için başka satıra geç." else desc,
                    if (armed == key) "Onayla" else if (count == 0) "Boş" else count.toString()) {
                    val (next, go) = confirmStep(armed, key); armed = next; if (go && count > 0) act()
                }
            listOf(
                SRow("Verilerin nerede", "Tüm tercihler, geçmiş ve favoriler yalnızca bu cihazda saklanır; HayalOS bunları dışarı göndermez", "Cihazda") {},
                danger("hist", "Kullanım geçmişini temizle", "Son kullanılanlar ve en çok kullanılanlar sıfırlanır", store.last.size, { store.clearHistory() }),
                danger("fav", "Favorileri temizle", "Tüm favori işaretleri kaldırılır", store.favorites.size, { store.clearFavorites() }),
                danger("hid", "Gizli uygulamaları göster", "Gizlediğin tüm uygulamalar yeniden görünür", store.hidden.size, { store.showAllHidden() }),
                danger("names", "Özel adları sıfırla", "Yeniden adlandırılan uygulamalar özgün adına döner", store.names.size, { store.clearNames() }),
                danger("fold", "Klasörleri sil", "Klasörler silinir; uygulamalar silinmez", store.folders.size, { store.clearFolders() }),
                SRow("Son hata kaydı", "Çökme dökümü yalnızca bu cihazda", if (Crash.last(ctx) != null) "Var" else "Yok") { ui.go("crash") }
            )
        }
        "Ana ekran" -> listOf(
            SRow("Widget Studio", "Widget'ları aç/kapat, şehir seç", "Aç") { ui.go("widgets") },
            SRow("Orbit görünümü", "Dairesel uygulama gezintisi", "Aç") { ui.go("orbit") },
            SRow("SİNEMA: sol menü", "SİNEMA stilinde sol gezinme menüsü", onOff(c.cinemaSide.value)) { c.flip("cinemaSide", c.cinemaSide) },
            SRow("Kapak geçişi (SİNEMA, VİTRİN PRO, ORBIT)", "Büyük öneri alanının otomatik geçiş süresi", listOf("Kapalı", "5 sn", "8 sn", "15 sn")[c.heroSec.intValue.coerceIn(0, 3)]) { c.cycle("heroSec", c.heroSec, 4) },
            SRow("SİNEMA: uygulama kartı boyutu", "Öne çıkan uygulamalar şeridi", listOf("Küçük", "Orta", "Büyük")[c.appCardSz.intValue.coerceIn(0, 2)]) { c.cycle("appCardSz", c.appCardSz, 3) }
        )
        "Uygulamalar" -> {
            val hiddenApps = all.filter { it.pkg in store.hidden }
            listOf(
                SRow("Sıralama", "Uygulama listelerinin sırası", sortN[c.sort.intValue.coerceIn(0, 2)]) { c.cycle("sort", c.sort, 3) },
                SRow("Favoriler önde", "Favoriler listelerin başında", onOff(c.favFirst.value)) { c.flip("favFirst", c.favFirst) },
                SRow("Kullanım geçmişini sıfırla", "Yalnızca HayalOS'un kendi kayıtları", "Sıfırla") { store.clearUsage() },
                SRow("Favorileri temizle", store.favorites.size.toString() + " favori", "Temizle") { store.clearFavorites() },
                SRow("Özel adları sıfırla", store.names.size.toString() + " özel ad", "Sıfırla") { store.names.keys.toList().forEach { store.rename(it, "") } }
            ) + hiddenApps.map { a -> SRow(a.label, "Gizli uygulama", "Göster") { store.toggleHidden(a.pkg) } }
        }
        "Dock" -> listOf(
            SRow("Dock'u otomatik düzenle", "Dock listesini temizler; favoriler ve sık kullanılanlar gösterilir", "Sıfırla") { store.clearDock() },
            SRow("Dock'taki uygulama", store.dock.size.toString() + " uygulama • uygulamaya uzun basarak (OK basılı tut / Menü) ekle/çıkar/taşı", if (store.dock.isEmpty()) "Otomatik" else "Özel") {},
            SRow("Sıra sayısı", "Dock'u iki sıraya böler", dockRowsN[c.dockRows.intValue.coerceIn(0, 2)]) { c.cycle("dockRows", c.dockRows, 3) },
            SRow("Dock stili", "Temanın dock biçimini değiştirir", dockStyleN[c.dockStyleO.intValue.coerceIn(0, 5)]) { c.cycle("dockStyleO", c.dockStyleO, 6) },
            SRow("Dock parlaması", "Renkli degrade çerçeve", onOff(c.dockGlow.value)) { c.flip("dockGlow", c.dockGlow) },
            SRow("Simge boyutu", "Dock simgeleri ve yüksekliği", sizeN[c.dockSize.intValue.coerceIn(0, 2)]) { c.cycle("dockSize", c.dockSize, 3) },
            SRow("Simge biçimi", "Dock simgelerinin çerçeve şekli", dockIconN[c.dockIcon.intValue.coerceIn(0, 3)]) { c.cycle("dockIcon", c.dockIcon, 4) },
            SRow("Dock arka planı", "Tema, şeffaf veya koyu zemin", dockBgN[c.dockBg.intValue.coerceIn(0, 2)]) { c.cycle("dockBg", c.dockBg, 3) },
            SRow("Dock etiketleri", "Simgelerin altında uygulama adı", onOff(c.dockLabels.value)) { c.flip("dockLabels", c.dockLabels) },
        )
        "Orbit" -> listOf(
            SRow("Yörüngede görünen", "Aynı anda görünen uygulama", countN[c.orbitCount.intValue.coerceIn(0, 2)]) { c.cycle("orbitCount", c.orbitCount, 3) },
            SRow("Yay eğimi", "Yörüngenin kavis derinliği", curveN[c.curve.intValue.coerceIn(0, 2)]) { c.cycle("curve", c.curve, 3) },
            SRow("Simge boyutu", "Yörüngedeki kart boyutu", sizeN[c.iconSize.intValue.coerceIn(0, 2)]) { c.cycle("iconSize", c.iconSize, 3) }
        )
        "Profiller" -> listOf(
            SRow("Etkin profil", "Her profilin ayarları, dock'u, favorileri ve teması ayrıdır", ProfileIds.title(prof.current.value)) {},
            SRow("Ana profile geç", "Çocuk/Misafir profilinden çıkmak PIN ister", if (prof.current.value == ProfileIds.MAIN) "Etkin" else "Geç") { ui.switchProfile(ProfileIds.MAIN) },
            SRow("Çocuk profiline geç", "Yalnızca izin verilen uygulamalar; ayarlar PIN ile kilitli", if (prof.current.value == ProfileIds.CHILD) "Etkin" else "Geç") { ui.switchProfile(ProfileIds.CHILD) },
            SRow("Misafir profiline geç", "Boş profil; çıkışta tüm verisi silinir", if (prof.current.value == ProfileIds.GUEST) "Etkin" else "Geç") { ui.switchProfile(ProfileIds.GUEST) },
            SRow("PIN", if (prof.hasPin) "4 haneli PIN ayarlı" else "Çocuk/Misafir profili için önce PIN belirle", if (prof.hasPin) "Değiştir" else "Belirle") {
                fun askNew() {
                    ui.askPin(PinReq("Yeni PIN (4 hane)") { p1 ->
                        ui.askPin(PinReq("PIN'i tekrar gir") { p2 -> if (p1 == p2) { prof.setPin(p1); Toast.makeText(ctx, "PIN kaydedildi", Toast.LENGTH_SHORT).show(); null } else "PIN'ler eşleşmiyor" })
                        null
                    })
                }
                if (prof.hasPin) ui.askPin(PinReq("Mevcut PIN") { old -> prof.verify(old) ?: run { askNew(); null } }) else askNew()
            },
            SRow("Çocuk süre sınırı", "Günlük toplam uygulama süresi; dolunca çocuk profilinde yeni uygulama açılmaz (açık uygulamayı durdurmaz)", if (Kids.limit == 0) "Kapalı" else Kids.limit.toString() + " dk") {
                val i = Kids.limits.indexOf(Kids.limit).let { if (it < 0) 0 else it }
                Kids.setLimit(ctx, Kids.limits[(i + 1) % Kids.limits.size])
            },
            SRow("Kullanım erişimi", "Süreyi ölçmek için Android'in 'Kullanım erişimi' izni gerekir", if (Kids.hasAccess(ctx)) "Verildi" else "İzin ver") { ui.system(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
            SRow("Bugün kullanılan", "HayalOS dışındaki uygulamalar" + (if (Kids.extra > 0) " • +" + Kids.extra + " dk eklendi" else ""), Kids.used.toString() + " dk") {},
            SRow("PIN'i kaldır", "Önce mevcut PIN sorulur", if (prof.hasPin) "Kaldır" else "PIN yok") {
                if (prof.hasPin) ui.askPin(PinReq("Mevcut PIN") { old -> prof.verify(old) ?: run { prof.clearPin(); null } })
            }
        )
        "Çocuk uygulamaları" -> listOf(
            SRow("Çocuk profili için izinli uygulamalar", childStore.allowed.size.toString() + " uygulama izinli • listeden seç", "") {}
        ) + all.map { a ->
            SRow(a.label, a.pkg, if (a.pkg in childStore.allowed) "İzinli" else "Yok") { childStore.toggleAllowed(a.pkg) }
        }
        "Performans" -> {
            val (last, avg, n) = Perf.stats(ctx)
            listOf(
                SRow("Performans profili", "Tasarruf: animasyon, açılış animasyonu ve cam kapalı; yoklama seyrek", if (c.perf.intValue == 1) "Tasarruf" else "Normal") { c.setPerf(1 - c.perf.intValue) },
                SRow("Açılış animasyonu", "Açılışta herhangi bir tuşla atlanır", onOff(c.boot.value)) { c.flip("boot", c.boot) },
                SRow("Son açılış", "İşlem başlangıcından ilk ekrana", if (last > 0) "$last ms" else "Ölçülmedi") {},
                SRow("Ortalama açılış", "$n soğuk açılışın ortalaması", if (n > 0) "$avg ms" else "—") {},
                SRow("Uygulama listesi", "Bu oturumda ${all.size} uygulama, arka planda yüklendi", if (Perf.appsMs > 0) "${Perf.appsMs} ms" else "…") {}
            )
        }
        "Yedekleme" -> listOf(
            SRow("Ayarları dışa aktar", "JSON dosyası olarak uygulama klasörüne yazar", "Dışa aktar") {
                val p = exportBackup(ctx)
                Toast.makeText(ctx, if (p != null) "Yedek yazıldı: $p" else "Yedek alınamadı", Toast.LENGTH_LONG).show()
            },
            SRow("Yedekten geri yükle", "Aynı klasördeki hayalos-backup.json dosyasını okur ve doğrular", "İçe aktar") {
                if (importBackup(ctx)) { Toast.makeText(ctx, "Yedek geri yüklendi, yeniden başlatılıyor", Toast.LENGTH_SHORT).show(); ctx.findActivity()?.recreate() }
                else Toast.makeText(ctx, "Yedek bulunamadı veya bozuk", Toast.LENGTH_LONG).show()
            }
        )
        "Kumanda" -> listOf(
            SRow("Kumanda eşleştirici", "Renkli, medya ve rakam tuşlarına eylem ata (yalnızca HayalOS öndeyken)", "Aç") { ui.go("remap") },
            SRow("Tuş test ekranı", "Kumanda tuş kodu ve scancode değerlerini gösterir", "Aç") { ui.go("keytest") },
            SRow("Uzun basma", "Uygulamada OK/ENTER/A tuşunu basılı tut veya Menü/Info tuşuna bas: seçenekler menüsü", "Sabit") {},
            SRow("Kanal tuşları", "CH+ / CH- (veya Sayfa yukarı/aşağı) ana ekranda temayı değiştirir", "Açık") {},
            SRow("Menü tuşu", "Her yerden kontrol merkezini açar; uygulamada seçenekleri açar", "Sabit") {}
        )
        "Güvenlik (ADB)" -> adbRows(ctx, ui)
        else -> listOf(
            SRow("Varsayılan ana ekran", "HayalOS'u ana ekran olarak seç", "Aç") { ui.system(Settings.ACTION_HOME_SETTINGS) },
            SRow("Bildirim erişimi", "Bildirim merkezi ve medya için izin", "Aç") { ui.system("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS") },
            SRow("Tüm Android ayarları", "Sistem ayarlarını aç", "Aç") { ui.system(Settings.ACTION_SETTINGS) },
            SRow("HayalOS ayarlarını sıfırla", "Tüm HayalOS tercihlerini varsayılana döndürür", "Sıfırla") { c.reset() },
            SRow("Son hata kaydı", "Uygulama çökerse hata dökümü burada; paylaşmak sana kalır", if (Crash.last(ctx) != null) "Var" else "Yok") { ui.go("crash") },
            SRow("Cihaz bilgisi", "Model, Android sürümü, ekran, RAM ve depolama", "Aç") { ui.go("devinfo") },
            SRow("Yerel IP adresi", "Aynı ağdaki cihazlardan (telefon, adb) bağlanmak için", localIp()) {},
            SRow("Sürüm", deviceName() + " • Android " + Build.VERSION.RELEASE, "HayalOS " + BuildConfig.VERSION_NAME) {}
        )
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Ayarlar", "Her ayar kalıcıdır ve arayüze gerçekten uygulanır", onBack)
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(170.dp).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                tabs.forEachIndexed { i, t -> GlassButton(t, Icons.Rounded.Tune, Modifier.fillMaxWidth(), selected = tab == i) { tab = i } }
            }
            Spacer(Modifier.width(16.dp))
            SettingsList(rows, Modifier.weight(1f))
        }
    }
}
