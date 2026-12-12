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

private fun Context.findActivity(): androidx.activity.ComponentActivity? {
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
    if (p != null) { IptvPlayer(list.ifEmpty { vis }, p) { playing = null }; return }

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

private enum class Ov { NONE, CHANNELS, OPTIONS }

private fun cycleAudio(p: ExoPlayer): String {
    val gs = p.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO && it.isSupported }
    if (gs.size < 2) return "Tek ses kanalı var"
    val n = gs[(gs.indexOfFirst { it.isSelected } + 1) % gs.size]
    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setOverrideForType(TrackSelectionOverride(n.mediaTrackGroup, 0)).build()
    val f = n.getTrackFormat(0)
    return "Ses: " + (f.label ?: f.language ?: ("kanal " + (gs.indexOf(n) + 1)))
}

private fun cycleText(p: ExoPlayer): String {
    val gs = p.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.isSupported }
    if (gs.isEmpty()) return "Altyazı yok"
    val b = p.trackSelectionParameters.buildUpon()
    val disabled = C.TRACK_TYPE_TEXT in p.trackSelectionParameters.disabledTrackTypes
    val sel = gs.indexOfFirst { it.isSelected }
    return when {
        disabled -> { b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setOverrideForType(TrackSelectionOverride(gs[0].mediaTrackGroup, 0)); p.trackSelectionParameters = b.build(); "Altyazı: " + (gs[0].getTrackFormat(0).language ?: "1") }
        sel >= gs.lastIndex -> { b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true); p.trackSelectionParameters = b.build(); "Altyazı kapalı" }
        else -> { b.setOverrideForType(TrackSelectionOverride(gs[sel + 1].mediaTrackGroup, 0)); p.trackSelectionParameters = b.build(); "Altyazı: " + (gs[sel + 1].getTrackFormat(0).language ?: (sel + 2).toString()) }
    }
}

/** Uyku zamanlayıcısı seçenekleri (dakika; 0 kapalı). */
val sleepOptions = listOf(0, 15, 30, 60, 90)

@Composable
private fun IptvPlayer(list: List<Channel>, start: Channel, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val h = LocalTheme.current.hues
    var cur by remember { mutableStateOf(start) }
    var err by remember { mutableStateOf("") }
    var buffering by remember { mutableStateOf(true) }
    var info by remember { mutableStateOf(true) }
    var ov by remember { mutableStateOf(Ov.NONE) }
    var note by remember { mutableStateOf("") }
    var resize by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var digits by remember { mutableStateOf("") }
    var retry by remember { mutableIntStateOf(0) }
    var errTick by remember { mutableIntStateOf(0) }
    var sleepMin by remember { mutableIntStateOf(0) }
    var prev by remember { mutableStateOf<Channel?>(null) }
    var lastCur by remember { mutableStateOf<Channel?>(null) }
    val now = rememberNow(30_000)
    val fr = remember { FocusRequester() }

    val exo = remember {
        val http = DefaultHttpDataSource.Factory().setUserAgent("HayalOS-IPTV").setAllowCrossProtocolRedirects(true).setConnectTimeoutMs(10_000).setReadTimeoutMs(15_000)
        ExoPlayer.Builder(ctx).setMediaSourceFactory(DefaultMediaSourceFactory(ctx).setDataSourceFactory(http))
            .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(8_000, 30_000, 1_500, 3_000).build()).build().also {
                it.trackSelectionParameters = it.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
            }
    }
    DisposableEffect(exo) {
        val l = object : Player.Listener {
            override fun onPlaybackStateChanged(s: Int) { buffering = s == Player.STATE_BUFFERING; if (s == Player.STATE_READY) { err = ""; errTick = 0 } }
            override fun onPlayerError(e: PlaybackException) { errTick++; err = if (errTick <= 3) "Bağlantı koptu, yeniden deneniyor ($errTick/3)…" else "Yayın açılamadı (" + (e.errorCodeName.removePrefix("ERROR_CODE_").lowercase().replace('_', ' ')) + ")"; buffering = false }
        }
        exo.addListener(l)
        val lc = ctx.findActivity()?.lifecycle
        val obs = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_STOP) exo.pause() else if (ev == Lifecycle.Event.ON_START && err.isEmpty()) exo.play() }
        lc?.addObserver(obs)
        onDispose { lc?.removeObserver(obs); exo.removeListener(l); exo.release() }
    }
    LaunchedEffect(cur, retry) {
        err = ""; buffering = true; info = true
        exo.setMediaItem(MediaItem.fromUri(cur.url)); exo.prepare(); exo.playWhenReady = true
        Iptv.played(ctx, cur.url)
    }
    LaunchedEffect(cur) { errTick = 0; val l = lastCur; if (l != null && l.url != cur.url) prev = l; lastCur = cur }
    LaunchedEffect(errTick) { if (errTick in 1..3) { delay(1500L * errTick); retry++ } }
    LaunchedEffect(sleepMin) { if (sleepMin > 0) { delay(sleepMin * 60_000L); Toast.makeText(ctx, "Uyku zamanlayıcısı: oynatıcı kapatıldı", Toast.LENGTH_LONG).show(); onExit() } }
    LaunchedEffect(info, cur, ov) { if (info && ov == Ov.NONE) { delay(4500); info = false } }
    LaunchedEffect(note) { if (note.isNotEmpty()) { delay(2200); note = "" } }
    LaunchedEffect(ov) { if (ov == Ov.NONE) { delay(80); try { fr.requestFocus() } catch (_: Exception) {} } }
    LaunchedEffect(digits) {
        if (digits.isNotEmpty()) {
            delay(1600)
            val i = (digits.toIntOrNull() ?: 0) - 1
            if (i in list.indices) cur = list[i] else note = "Kanal " + digits + " yok"
            digits = ""
        }
    }
    fun zap(d: Int) { val i = list.indexOfFirst { it.url == cur.url }; if (list.isNotEmpty()) cur = list[((if (i < 0) 0 else i) + d + list.size) % list.size] }
    BackHandler(true) { if (ov != Ov.NONE) ov = Ov.NONE else onExit() }

    Box(
        Modifier.fillMaxSize().background(Color.Black).focusRequester(fr).focusable().onKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onKeyEvent ov == Ov.NONE
            if (ov != Ov.NONE) return@onKeyEvent false
            val kc = e.key.nativeKeyCode
            when {
                kc == KeyEvent.KEYCODE_DPAD_UP || kc == KeyEvent.KEYCODE_CHANNEL_UP -> { zap(-1); true }
                kc == KeyEvent.KEYCODE_DPAD_DOWN || kc == KeyEvent.KEYCODE_CHANNEL_DOWN -> { zap(1); true }
                kc == KeyEvent.KEYCODE_DPAD_CENTER || kc == KeyEvent.KEYCODE_ENTER || kc == KeyEvent.KEYCODE_NUMPAD_ENTER -> { ov = Ov.CHANNELS; true }
                kc == KeyEvent.KEYCODE_DPAD_LEFT || kc == KeyEvent.KEYCODE_MENU -> { ov = Ov.OPTIONS; true }
                kc == KeyEvent.KEYCODE_LAST_CHANNEL -> { prev?.let { cur = it }; true }
                kc == KeyEvent.KEYCODE_DPAD_RIGHT || kc == KeyEvent.KEYCODE_INFO -> { info = true; true }
                kc in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 && digits.length < 4 -> { digits += (kc - KeyEvent.KEYCODE_0).toString(); true }
                else -> false
            }
        }
    ) {
        AndroidView(
            factory = { c -> PlayerView(c).apply { useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER); keepScreenOn = true; isFocusable = false; player = exo } },
            update = { it.resizeMode = resize }, modifier = Modifier.fillMaxSize()
        )
        if (buffering && err.isEmpty()) CircularProgressIndicator(Modifier.align(Alignment.Center).size(44.dp), color = h.a)
        if (err.isNotEmpty()) Column(Modifier.align(Alignment.Center).clip(RoundedCornerShape(16.dp)).background(Color(0xCC000000)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(err, color = Color.White, fontSize = 14.sp)
            Text(cur.name, color = Color(0xAAFFFFFF), fontSize = 11.sp)
            Text("OK: kanal listesi • ↑/↓: başka kanal • Geri: çık", color = Color(0xAAFFFFFF), fontSize = 10.sp)
        }
        if (digits.isNotEmpty()) Text(digits, color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopEnd).padding(30.dp))
        if (note.isNotEmpty()) Text(note, color = Color.White, fontSize = 13.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xAA000000)).padding(horizontal = 14.dp, vertical = 6.dp))
        if (info && ov == Ov.NONE) {
            val (n, nx) = nowNext(Iptv.epg[cur.tvgId], now)
            val idx = list.indexOfFirst { it.url == cur.url } + 1
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000)))).padding(horizontal = 36.dp, vertical = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                ChLogo(cur, 54.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text((if (idx > 0) "$idx  " else "") + cur.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    if (n != null) {
                        Text("Şimdi: " + n.title, color = Color.White, fontSize = 13.sp, maxLines = 1)
                        LinearProgressIndicator(progress = { ((now - n.start).toFloat() / (n.stop - n.start)).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(0.5f).padding(vertical = 3.dp).height(3.dp), color = h.a, trackColor = Color(0x44FFFFFF))
                        if (nx != null) Text("Sıradaki: " + nx.title, color = Color(0xCCFFFFFF), fontSize = 11.sp, maxLines = 1)
                    } else Text(cur.group + " • rehber bilgisi yok", color = Color(0xCCFFFFFF), fontSize = 11.sp)
                }
                Text("OK liste • ← seçenekler • 0-9 kanal no", color = Color(0x99FFFFFF), fontSize = 10.sp)
            }
        }
        when (ov) {
            Ov.CHANNELS -> {
                val st = rememberLazyListState()
                val curIdx = list.indexOfFirst { it.url == cur.url }.coerceAtLeast(0)
                val fr2 = remember { FocusRequester() }
                LaunchedEffect(Unit) { st.scrollToItem(curIdx); delay(120); try { fr2.requestFocus() } catch (_: Exception) {} }
                LazyColumn(Modifier.align(Alignment.CenterEnd).width(340.dp).fillMaxHeight().background(Color(0xE6101828)).padding(12.dp), state = st, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(list.take(2000), key = { _, c -> c.url }) { i, ch ->
                        FocusBox(Modifier.fillMaxWidth().then(if (i == curIdx) Modifier.focusRequester(fr2) else Modifier), RoundedCornerShape(10.dp), selected = ch.url == cur.url, onClick = { cur = ch; ov = Ov.NONE }) { f ->
                            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text((i + 1).toString(), color = Ink.muted, fontSize = 10.sp, modifier = Modifier.width(30.dp))
                                ChLogo(ch, 28.dp); Spacer(Modifier.width(8.dp))
                                Text(ch.name, color = if (f || ch.url == cur.url) h.a else Ink.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Ov.OPTIONS -> {
                val fr3 = remember { FocusRequester() }
                LaunchedEffect(Unit) { delay(120); try { fr3.requestFocus() } catch (_: Exception) {} }
                Column(Modifier.align(Alignment.CenterStart).width(280.dp).fillMaxHeight().background(Color(0xE6101828)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(cur.name, color = Ink.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    GlassButton("Ses dili", Icons.Rounded.Language, Modifier.fillMaxWidth().focusRequester(fr3)) { note = cycleAudio(exo) }
                    GlassButton("Altyazı", Icons.Rounded.Subtitles, Modifier.fillMaxWidth()) { note = cycleText(exo) }
                    GlassButton("Görüntü oranı", Icons.Rounded.AspectRatio, Modifier.fillMaxWidth()) {
                        resize = when (resize) { AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
                        note = "Görüntü: " + when (resize) { AspectRatioFrameLayout.RESIZE_MODE_FIT -> "sığdır"; AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "yakınlaştır"; else -> "doldur" }
                    }
                    GlassButton(if (cur.url in Iptv.favs) "Favoriden çıkar" else "Favoriye ekle", Icons.Rounded.Star, Modifier.fillMaxWidth()) { Iptv.toggleFav(ctx, cur.url); note = if (cur.url in Iptv.favs) "Favorilere eklendi" else "Favoriden çıkarıldı" }
                    GlassButton("Önceki kanal" + (prev?.let { ": " + it.name.take(14) } ?: ""), Icons.Rounded.Refresh, Modifier.fillMaxWidth()) { prev?.let { cur = it; ov = Ov.NONE } ?: run { note = "Önceki kanal yok" } }
                    GlassButton("Uyku zamanlayıcısı: " + (if (sleepMin == 0) "kapalı" else "$sleepMin dk"), Icons.Rounded.Schedule, Modifier.fillMaxWidth()) {
                        sleepMin = sleepOptions[(sleepOptions.indexOf(sleepMin) + 1) % sleepOptions.size]; note = if (sleepMin == 0) "Uyku zamanlayıcısı kapalı" else "$sleepMin dakika sonra oynatıcı kapanır"
                    }
                    GlassButton("Yeniden yükle", Icons.Rounded.Refresh, Modifier.fillMaxWidth()) { errTick = 0; retry++; ov = Ov.NONE }
                    GlassButton("Kanal listesi", Icons.Rounded.Apps, Modifier.fillMaxWidth()) { ov = Ov.CHANNELS }
                    GlassButton("Oynatıcıdan çık", Icons.Rounded.Close, Modifier.fillMaxWidth()) { onExit() }
                }
            }
            Ov.NONE -> {}
        }
    }
}
