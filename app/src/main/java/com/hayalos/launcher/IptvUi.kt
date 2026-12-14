@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.hayalos.launcher

import android.content.Context
import android.content.ContextWrapper
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun Context.findActivity(): androidx.activity.ComponentActivity? {
    var c: Context? = this
    while (c is ContextWrapper) { if (c is androidx.activity.ComponentActivity) return c; c = c.baseContext }
    return null
}

@Composable
private fun ChLogo(c: Channel, size: Dp) {
    var b by remember(c.logo) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(c.logo) { b = withContext(Dispatchers.IO) { Iptv.logo(c.logo) } }
    Box(Modifier.size(size).clip(RoundedCornerShape(8.dp)).background(Color(0x22FFFFFF)), contentAlignment = Alignment.Center) {
        val bm = b
        if (bm != null) Image(bm, c.name, Modifier.fillMaxSize().padding(3.dp), contentScale = ContentScale.Fit)
        else Text(c.name.take(1).uppercase(), color = Ink.muted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** Canlı TV: M3U listesi + XMLTV rehberi, kanal gruplama, favoriler, arama ve Media3 (ExoPlayer) ile tam ekran oynatma. */
@Composable
fun IptvPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val h = LocalTheme.current.hues
    LaunchedEffect(Unit) { Iptv.load(ctx) }
    var playing by remember { mutableStateOf<Channel?>(null) }
    var group by remember { mutableStateOf("*all") }
    var q by remember { mutableStateOf("") }
    var editSrc by remember { mutableStateOf(false) }
    var editEpg by remember { mutableStateOf(false) }
    var editXt by remember { mutableStateOf(false) }
    var showLists by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) scope.launch {
            if (Iptv.importFile(ctx, u)) Iptv.load(ctx, true) else Toast.makeText(ctx, "Dosya okunamadı", Toast.LENGTH_SHORT).show()
        }
    }
    val now = rememberNow(60_000)
    val favs = Iptv.favs.toList(); val rec = Iptv.recents.toList()
    val vis = Iptv.visible
    val list = remember(vis, group, q, favs, rec) { filterChannels(vis, group, favs.toSet(), rec, q) }
    val groups = remember(vis) { vis.groupingBy { it.group }.eachCount().toList().sortedBy { it.first.lowercase() } }

    LaunchedEffect(Iptv.channels.size) {
        val u = Iptv.pendingPlay
        if (u != null) Iptv.channels.firstOrNull { it.url == u }?.let { playing = it; Iptv.pendingPlay = null }
    }
    val p = playing
    if (p != null) { LiveTvPlayer(vis, p, group) { playing = null }; return }

    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageHeader("Canlı TV", if (Iptv.channels.isEmpty()) "IPTV oynatıcı • Media3" else Iptv.channels.size.toString() + " kanal • " + (if (Iptv.epg.isEmpty()) "rehber yok" else "rehber hazır"), onBack)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassButton("Liste adresi", Icons.Rounded.Link) { editSrc = true }
            GlassButton("Dosyadan ekle", Icons.Rounded.Folder) { try { picker.launch(arrayOf("*/*")) } catch (_: Exception) { Toast.makeText(ctx, "Bu cihazda dosya seçici yok", Toast.LENGTH_LONG).show() } }
            GlassButton("Rehber adresi", Icons.Rounded.Schedule) { editEpg = true }
            GlassButton(if (Iptv.loading) "Yükleniyor…" else "Yenile", Icons.Rounded.Refresh) { if (!Iptv.loading) scope.launch { Iptv.load(ctx, true) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassButton("Xtream girişi", Icons.Rounded.Link) { editXt = true }
            GlassButton("Listelerim (" + Iptv.saved.size + ")", Icons.Rounded.Apps) { showLists = true }
            GlassButton("+18 gruplar: " + (if (Iptv.hideAdult) "gizli" else "görünür"), Icons.Rounded.Close) { Iptv.setHideAdult(ctx, !Iptv.hideAdult) }
        }
        if (Iptv.status.isNotBlank()) Text(Iptv.status, color = Ink.muted, fontSize = 11.sp)
        if (Iptv.channels.isEmpty() && !Iptv.loading) {
            Text("HayalOS kanal listesi sağlamaz; kendi IPTV çalma listeni (M3U/M3U8) ekle. Adresi TV'de yazmak zor olduğundan Ayarlar → Telefonla düzenle sayfasından telefonla gönderebilirsin. Yalnızca erişim hakkın olan yayınları kullan.", color = Ink.muted, fontSize = 12.sp)
        } else {
            OutlinedTextField(
                value = q, onValueChange = { q = it }, singleLine = true, modifier = Modifier.fillMaxWidth(0.5f),
                placeholder = { Text("Kanal ara…") }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink.text, unfocusedTextColor = Ink.text, focusedBorderColor = h.a, unfocusedBorderColor = Ink.line, cursorColor = h.a,
                    focusedPlaceholderColor = Ink.muted, unfocusedPlaceholderColor = Ink.muted, focusedLeadingIconColor = h.a, unfocusedLeadingIconColor = Ink.muted)
            )
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyColumn(Modifier.width(190.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val fixed = listOf("*fav" to "★ Favoriler (" + favs.size + ")", "*recent" to "Son izlenen (" + rec.size + ")", "*all" to "Tümü (" + Iptv.channels.size + ")")
                    items(fixed) { (k, t) -> GroupItem(t, group == k) { group = k } }
                    items(groups) { (g, n) -> GroupItem("$g ($n)", group == g) { group = g } }
                }
                if (list.isEmpty()) Text(if (group == "*fav") "Favori yok: bir kanala uzun basarak favoriye ekle." else if (group == "*recent") "Henüz kanal izlenmedi." else "Kanal bulunamadı.", color = Ink.muted, fontSize = 12.sp)
                else LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(list.take(2000), key = { it.url }) { ch ->
                        val (cur, _) = nowNext(Iptv.epg[ch.tvgId], now)
                        FocusBox(Modifier.fillMaxWidth(), RoundedCornerShape(12.dp), onLongClick = { Iptv.toggleFav(ctx, ch.url) }, onClick = { playing = ch }) { f ->
                            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                ChLogo(ch, 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(ch.name, color = if (f) Ink.text else Ink.text.copy(alpha = 0.9f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (cur != null) {
                                        Text(cur.title, color = Ink.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        LinearProgressIndicator(progress = { ((now - cur.start).toFloat() / (cur.stop - cur.start)).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(top = 2.dp).height(2.dp), color = h.a, trackColor = Color(0x33FFFFFF))
                                    } else Text(ch.group, color = Ink.muted, fontSize = 10.sp, maxLines = 1)
                                }
                                if (ch.url in favs) Icon(Icons.Rounded.Star, null, tint = h.a, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    if (editSrc) TextEditDialog("IPTV çalma listesi adresi", "M3U / M3U8 adresi (http:// veya https://). Adres yalnızca bu cihazda saklanır ve sadece o sunucuya gönderilir.", Iptv.url.takeIf { it.startsWith("http") } ?: "",
        { v -> Iptv.setSource(ctx, v, Iptv.epgUrl); editSrc = false; scope.launch { Iptv.load(ctx, true) } }, { editSrc = false })
    if (editXt) TextEditDialog("Xtream Codes girişi", "sunucu kullanıcı şifre (boşlukla ayır). Örn: http://sunucu:8080 kullanici sifre. Bilgiler yalnızca bu cihazda saklanır ve sadece o sunucuya gönderilir.", "",
        { v ->
            val t = parseXtreamInput(v); val u = t?.let { xtreamUrls(it.first, it.second, it.third) }
            if (u == null) Toast.makeText(ctx, "Üç bilgi gerekli: sunucu kullanıcı şifre", Toast.LENGTH_LONG).show()
            else { Iptv.setSource(ctx, u.first, u.second); editXt = false; scope.launch { Iptv.load(ctx, true) } }
        }, { editXt = false })
    if (showLists) androidx.compose.ui.window.Dialog(onDismissRequest = { showLists = false }) {
        Column(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xF0101828)).padding(18.dp).widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Listelerim", color = Ink.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("OK: listeyi aç • Uzun bas: sil. Kullandığın adresler burada otomatik saklanır.", color = Ink.muted, fontSize = 10.sp)
            if (Iptv.saved.isEmpty()) Text("Henüz liste yok.", color = Ink.muted, fontSize = 12.sp)
            Iptv.saved.toList().forEach { s ->
                FocusBox(Modifier.fillMaxWidth(), RoundedCornerShape(12.dp), selected = s.url == Iptv.url, onLongClick = { Iptv.removeSaved(ctx, s.url) },
                    onClick = { Iptv.setSource(ctx, s.url, s.epg); showLists = false; scope.launch { Iptv.load(ctx, true) } }) {
                    Column(Modifier.padding(10.dp)) { Text(s.name, color = Ink.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1); Text(if (s.epg.isBlank()) "rehber yok" else "rehber var", color = Ink.muted, fontSize = 10.sp) }
                }
            }
            GlassButton("Kapat", Icons.Rounded.Close, Modifier.fillMaxWidth()) { showLists = false }
        }
    }
    if (editEpg) TextEditDialog("Program rehberi (XMLTV) adresi", "İsteğe bağlı: .xml veya .xml.gz. Kanallardaki tvg-id ile eşleşir.", Iptv.epgUrl,
        { v -> Iptv.setSource(ctx, Iptv.url, v); editEpg = false; scope.launch { Iptv.loadEpg(ctx) } }, { editEpg = false })
}

@Composable
private fun GroupItem(title: String, selected: Boolean, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    FocusBox(Modifier.fillMaxWidth(), RoundedCornerShape(10.dp), selected = selected, onClick = onClick) { f ->
        Text(title, color = if (selected || f) h.a else Ink.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
    }
}
