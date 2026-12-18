@file:OptIn(androidx.media3.common.util.UnstableApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.hayalos.launcher

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Rational
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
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
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * Canlı TV oynatıcısı (referans: HAYALOS Canlı TV görseli, 1344×756). Tüm ölçüler tasarım biriminde (dp) verilir ve
 * ekrana ölçeklenir. Gösterilen her veri gerçektir: kanal listesi, XMLTV rehberi, ExoPlayer'dan okunan çözünürlük,
 * kare hızı ve tahmini bant genişliği. Rehber / video bilgisi yoksa o alan boş bırakılır, uydurma değer gösterilmez.
 */

// ───────────── Renkler (görselden piksel örneklemesiyle) ─────────────
private val PanelFill = Color(0xCC243242)
private val PanelEdgeTop = Color(0x66FFFFFF)
private val PanelEdgeBottom = Color(0x26FFFFFF)
private val BandShade = Color(0x59000000)
private val BarFill = Color(0x8C26364C)
private val BarEdge = Color(0x40FFFFFF)
private val Cyan = Color(0xFF5ABCE9)
private val CardFill = Color(0xE6313B47)
private val CardFillSel = Color(0xE62E4D62)
private val CardEdge = Color(0xFF485462)
private val CardName = Color(0xFFF4FAFF)
private val CardSub = Color(0xFFA7C1D2)
private val CtrlTint = Color(0xFFB4BAC6)
private val CtrlText = Color(0xFFFBFFFF)
private val TabFill = Color(0x662A3A52)
private val TabEdge = Color(0xFF425870)
private val TabInk = Color(0xFFAFC4DE)
private val PillFill = Color(0xFF202D3E)
private val PillSel = Color(0x40FFFFFF)
private val PurpleNow = Color(0xFFB794F6)
private val Muted = Color(0xFFA7B4C6)
private val SideFill = Color(0xEE16202E)

private class ChipLook(val fill: Color, val edge: Color, val icon: Color, val vec: ImageVector)

private fun chipLook(key: String, label: String): ChipLook = when (key) {
    CAT_FAV_TV -> ChipLook(Color(0xFF3D4144), Color(0xFF5F645E), Color(0xFFFBB94B), Icons.Rounded.Star)
    CAT_FAV_RADIO -> ChipLook(Color(0xFF404143), Color(0xFF5F6563), Color(0xFFF9C24B), Icons.Rounded.Radio)
    else -> when (groupTone(label)) {
        1 -> ChipLook(Color(0xFF24404C), Color(0xFF41616E), Color(0xFF82E6DA), Icons.Rounded.Public)
        2 -> ChipLook(Color(0xFF363240), Color(0xFF594C5D), Color(0xFFEB6971), Icons.Rounded.Newspaper)
        3 -> ChipLook(Color(0xFF1F3A58), Color(0xFF3E5678), Color(0xFF4B8BE5), Icons.Rounded.SportsSoccer)
        4 -> ChipLook(Color(0xFF313558), Color(0xFF4C5177), Color(0xFFA28FF8), Icons.Rounded.Movie)
        5 -> ChipLook(Color(0xFF423956), Color(0xFF5E5574), Color(0xFFDC88BA), Icons.Rounded.Tv)
        6 -> ChipLook(Color(0xFF23434E), Color(0xFF44606E), Color(0xFF49D1BB), Icons.Rounded.Eco)
        7 -> ChipLook(Color(0xFF40362A), Color(0xFF6A5A44), Color(0xFFF2A65A), Icons.Rounded.MusicNote)
        8 -> ChipLook(Color(0xFF2F4A3A), Color(0xFF4C6E58), Color(0xFF7FE08A), Icons.Rounded.ChildCare)
        else -> ChipLook(Color(0xFF2A3646), Color(0xFF465668), Color(0xFFB7C4D6), Icons.Rounded.Label)
    }
}

private enum class Panel { NONE, CHANNELS, TOOLS, LIBRARY, INFO }

private fun liveActivity(c0: android.content.Context): androidx.activity.ComponentActivity? {
    var c: android.content.Context? = c0
    while (c is android.content.ContextWrapper) { if (c is androidx.activity.ComponentActivity) return c; c = c.baseContext }
    return null
}

/** Uyku zamanlayıcısı seçenekleri (dakika; 0 kapalı). */
val sleepOptions = listOf(0, 15, 30, 60, 90)

// ───────────── ExoPlayer yardımcıları ─────────────
private fun cycleAudio(p: ExoPlayer): String {
    val gs = p.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO && it.isSupported }
    if (gs.size < 2) return "Tek ses kanalı var"
    val n = gs[(gs.indexOfFirst { it.isSelected } + 1) % gs.size]
    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setOverrideForType(TrackSelectionOverride(n.mediaTrackGroup, 0)).build()
    val f = n.getTrackFormat(0)
    return "Ses: " + (f.label ?: f.language ?: ("kanal " + (gs.indexOf(n) + 1)))
}

private fun audioName(p: ExoPlayer): String {
    val g = p.currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected } ?: return "—"
    val f = g.getTrackFormat(0)
    return f.label ?: f.language ?: "Varsayılan"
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

private fun textOn(p: ExoPlayer): Boolean = C.TRACK_TYPE_TEXT !in p.trackSelectionParameters.disabledTrackTypes
private fun textName(p: ExoPlayer): String {
    if (!textOn(p)) return "Kapalı"
    val g = p.currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_TEXT && it.isSelected } ?: return "Kapalı"
    return g.getTrackFormat(0).language ?: "Açık"
}

/** Çözünürlük seçimi: Otomatik → en yüksek → … → en düşük → Otomatik. Yalnızca birden çok video kalitesi varsa çalışır. */
private fun cycleQuality(p: ExoPlayer): String {
    val g = p.currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.isSupported } ?: return "Video bilgisi yok"
    val idx = (0 until g.length).filter { g.isTrackSupported(it) }.sortedByDescending { g.getTrackFormat(it).height }
    if (idx.size < 2) return "Bu yayında tek kalite var"
    val cur = p.trackSelectionParameters.overrides[g.mediaTrackGroup]?.trackIndices?.firstOrNull()
    val pos = if (cur == null) -1 else idx.indexOf(cur)
    val b = p.trackSelectionParameters.buildUpon()
    return if (pos + 1 >= idx.size) { b.clearOverridesOfType(C.TRACK_TYPE_VIDEO); p.trackSelectionParameters = b.build(); "Kalite: otomatik" }
    else { val t = idx[pos + 1]; b.setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, t)); p.trackSelectionParameters = b.build(); "Kalite: " + g.getTrackFormat(t).height + "p" }
}

private fun qualityName(p: ExoPlayer): String {
    val g = p.currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.isSupported } ?: return "—"
    val o = p.trackSelectionParameters.overrides[g.mediaTrackGroup]?.trackIndices?.firstOrNull() ?: return "Otomatik"
    return g.getTrackFormat(o).height.toString() + "p"
}

// ───────────── Küçük bileşenler ─────────────
@Composable
private fun Tx(text: String, sp: Float, color: Color, weight: FontWeight = FontWeight.Normal, modifier: Modifier = Modifier, spacing: Float = 0f, align: TextAlign? = null, maxLines: Int = 1) {
    Text(
        text, color = color, fontSize = sp.sp, fontWeight = weight, letterSpacing = spacing.sp, lineHeight = (sp * 1.2f).sp, maxLines = maxLines,
        overflow = TextOverflow.Ellipsis, textAlign = align, modifier = modifier,
        style = TextStyle(lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both))
    )
}

@Composable
private fun rememberLogo(src: String): ImageBitmap? {
    var b by remember(src) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(src) { b = withContext(Dispatchers.IO) { Iptv.logo(src) } }
    return b
}

/** Kanal işareti: logo yoksa baş harf. Arka plan çizmez (görseldeki gibi logo doğrudan cam üstünde durur). */
@Composable
private fun ChMark(c: Channel, w: Dp, h: Dp, textSp: Float = 16f) {
    val bm = rememberLogo(c.logo)
    Box(Modifier.size(w, h), contentAlignment = Alignment.Center) {
        if (bm != null) Image(bm, c.name, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        else Box(Modifier.size(minOf(w, h)).clip(CircleShape).background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) {
            Tx(c.name.take(1).uppercase(), textSp, Color(0xFFC9D6E8), FontWeight.Bold)
        }
    }
}

private fun Modifier.vertical() = layout { m, _ ->
    val p = m.measure(Constraints(maxWidth = Constraints.Infinity))
    layout(p.height, p.width) { p.place(-(p.width / 2 - p.height / 2), -(p.height / 2 - p.width / 2)) }
}

@Composable
private fun OsdBtn(icon: ImageVector, size: Dp = 38.dp, iconSize: Dp = 22.dp, tint: Color = CtrlTint, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FocusBox(modifier.size(size), RoundedCornerShape(12.dp), onClick = onClick, plain = true) { f ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(icon, null, tint = if (f) Color.White else tint, modifier = Modifier.size(iconSize)) }
    }
}

@Composable
private fun Badge(text: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    FocusBox(modifier.size(38.dp), RoundedCornerShape(12.dp), onClick = onClick, plain = true) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(Modifier.width(21.dp).height(16.5f.dp).clip(RoundedCornerShape(4.dp)).background(if (on) h.a else Color(0xFFA5AEB7)), contentAlignment = Alignment.Center) {
                Tx(text, 10f, Color(0xFF0B151E), FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun PanelRow(icon: ImageVector, title: String, value: String = "", modifier: Modifier = Modifier, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    FocusBox(modifier.fillMaxWidth(), RoundedCornerShape(12.dp), onClick = onClick) { f ->
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (f) h.a else Ink.muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Tx(title, 13f, Ink.text, FontWeight.SemiBold, Modifier.weight(1f))
            if (value.isNotEmpty()) { Spacer(Modifier.width(8.dp)); Tx(value, 12f, Muted, FontWeight.Medium, Modifier.widthIn(max = 120.dp)) }
        }
    }
}

@Composable
private fun ChannelRow(num: Int, ch: Channel, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val h = LocalTheme.current.hues
    FocusBox(modifier.fillMaxWidth(), RoundedCornerShape(10.dp), selected = on, onClick = onClick) { f ->
        Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (num > 0) Tx(num.toString(), 10f, Ink.muted, modifier = Modifier.width(30.dp))
            ChMark(ch, 28.dp, 28.dp, 12f); Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Tx(ch.name, 12.5f, if (f || on) h.a else Ink.text, FontWeight.Medium)
                Tx(ch.group, 10f, Ink.muted)
            }
        }
    }
}

@Composable
private fun SidePanel(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.width(340.dp).clip(RoundedCornerShape(20.dp)).background(SideFill).border(1.dp, BarEdge, RoundedCornerShape(20.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Tx(title, 15f, Ink.text, FontWeight.Bold)
        content()
    }
}

// ───────────── Oynatıcı ─────────────
@Composable
fun LiveTvPlayer(all: List<Channel>, start: Channel, startGroup: String, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val h = LocalTheme.current.hues
    val act = remember { liveActivity(ctx) }
    var cur by remember { mutableStateOf(start) }
    var cat by remember { mutableStateOf(initialCat(startGroup, start)) }
    var mode by remember { mutableStateOf(if (initialCat(startGroup, start) == CAT_FAV_RADIO) ChKind.RADIO else kindOf(start)) }
    var err by remember { mutableStateOf("") }
    var buffering by remember { mutableStateOf(true) }
    var osd by remember { mutableIntStateOf(2) }
    var panel by remember { mutableStateOf(Panel.NONE) }
    var keyTick by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }
    var resize by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var digits by remember { mutableStateOf("") }
    var retry by remember { mutableIntStateOf(0) }
    var errTick by remember { mutableIntStateOf(0) }
    var sleepMin by remember { mutableIntStateOf(0) }
    var prev by remember { mutableStateOf<Channel?>(null) }
    var lastCur by remember { mutableStateOf<Channel?>(null) }
    var speed by remember { mutableFloatStateOf(1f) }
    var volume by remember { mutableFloatStateOf(ctx.getSharedPreferences("hayalos_global", 0).getFloat("iptvVol", 1f).coerceIn(0f, 1f)) }
    var muted by remember { mutableStateOf(false) }
    var volEdit by remember { mutableStateOf(false) }
    var inPip by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var trackTick by remember { mutableIntStateOf(0) }
    // 1 sn'de bir okunan gerçek oynatıcı bilgisi
    var rate by remember { mutableLongStateOf(0L) }
    var vW by remember { mutableIntStateOf(0) }
    var vH by remember { mutableIntStateOf(0) }
    var vPar by remember { mutableFloatStateOf(1f) }
    var fps by remember { mutableFloatStateOf(0f) }
    var live by remember { mutableStateOf(true) }
    var seekable by remember { mutableStateOf(false) }
    val now = rememberNow(15_000)
    val fr = remember { FocusRequester() }
    val frCard = remember { FocusRequester() }
    val frChip = remember { FocusRequester() }
    val rowState = rememberLazyListState()

    val favs = Iptv.favs.toList()
    val list = remember(all, mode, cat, favs) { playerList(all, mode, cat, favs.toSet()) }
    val chips = remember(all, mode) { playerChips(all, mode) }
    val selIdx = remember(list, cur) { list.indexOfFirst { it.url == cur.url }.let { if (it < 0) 0 else it } }
    val pipOk = remember { Build.VERSION.SDK_INT >= 26 && ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) }
    val castIntent = remember { Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    val castOk = remember { try { castIntent.resolveActivity(ctx.packageManager) != null } catch (_: Exception) { false } }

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
            override fun onIsPlayingChanged(p: Boolean) { isPlaying = p }
            override fun onTracksChanged(t: androidx.media3.common.Tracks) { trackTick++ }
            override fun onPlayerError(e: PlaybackException) { errTick++; err = if (errTick <= 3) "Bağlantı koptu, yeniden deneniyor ($errTick/3)…" else "Yayın açılamadı (" + (e.errorCodeName.removePrefix("ERROR_CODE_").lowercase().replace('_', ' ')) + ")"; buffering = false }
        }
        exo.addListener(l)
        val lc = act?.lifecycle
        val obs = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_STOP) exo.pause() else if (ev == Lifecycle.Event.ON_START && err.isEmpty()) exo.play() }
        lc?.addObserver(obs)
        onDispose { lc?.removeObserver(obs); exo.removeListener(l); exo.release() }
    }
    DisposableEffect(act) {
        val l = androidx.core.util.Consumer<androidx.core.app.PictureInPictureModeChangedInfo> { inPip = it.isInPictureInPictureMode }
        act?.addOnPictureInPictureModeChangedListener(l)
        onDispose { act?.removeOnPictureInPictureModeChangedListener(l) }
    }
    LaunchedEffect(exo) {
        val meter = DefaultBandwidthMeter.getSingletonInstance(ctx)
        while (true) {
            val vs = exo.videoSize
            vW = vs.width; vH = vs.height; vPar = if (vs.pixelWidthHeightRatio > 0f) vs.pixelWidthHeightRatio else 1f
            fps = exo.videoFormat?.frameRate?.takeIf { it > 0f } ?: 0f
            rate = if (exo.playbackState == Player.STATE_READY) meter.bitrateEstimate else 0L
            live = exo.isCurrentMediaItemLive || exo.duration == C.TIME_UNSET
            seekable = exo.isCurrentMediaItemSeekable
            delay(1000)
        }
    }
    LaunchedEffect(volume, muted) { exo.volume = if (muted) 0f else volume }
    LaunchedEffect(cur, retry) {
        err = ""; buffering = true
        exo.setMediaItem(MediaItem.fromUri(cur.url)); exo.prepare(); exo.playWhenReady = true
        Iptv.played(ctx, cur.url)
    }
    LaunchedEffect(cur) {
        errTick = 0; speed = 1f; exo.setPlaybackSpeed(1f)
        val l = lastCur; if (l != null && l.url != cur.url) prev = l; lastCur = cur
        if (list.none { it.url == cur.url }) { mode = kindOf(cur); cat = CAT_ALL }
    }
    LaunchedEffect(errTick) { if (errTick in 1..3) { delay(1500L * errTick); retry++ } }
    LaunchedEffect(sleepMin) { if (sleepMin > 0) { delay(sleepMin * 60_000L); Toast.makeText(ctx, "Uyku zamanlayıcısı: oynatıcı kapatıldı", Toast.LENGTH_LONG).show(); onExit() } }
    LaunchedEffect(osd, panel, keyTick, volEdit) {
        if (panel == Panel.NONE && !volEdit) { if (osd == 2) { delay(9000); osd = 0 } else if (osd == 1) { delay(4500); osd = 0 } }
    }
    LaunchedEffect(note) { if (note.isNotEmpty()) { delay(2200); note = "" } }
    LaunchedEffect(osd, panel) {
        if (panel == Panel.NONE) {
            delay(90)
            if (osd == 2) {
                val i = list.indexOfFirst { it.url == cur.url }
                try { rowState.scrollToItem(if (i < 0) 0 else i) } catch (_: Exception) {}
                delay(60)
                try { frCard.requestFocus() } catch (_: Exception) { try { frChip.requestFocus() } catch (_: Exception) {} }
            } else try { fr.requestFocus() } catch (_: Exception) {}
        }
    }
    LaunchedEffect(mode, cat) { try { rowState.scrollToItem(0) } catch (_: Exception) {} }
    LaunchedEffect(digits) {
        if (digits.isNotEmpty()) {
            delay(1600)
            val i = (digits.toIntOrNull() ?: 0) - 1
            if (i in all.indices) cur = all[i] else note = "Kanal " + digits + " yok"
            digits = ""; if (osd == 0) osd = 1
        }
    }
    fun zap(d: Int) {
        if (list.isEmpty()) return
        val i = list.indexOfFirst { it.url == cur.url }
        cur = if (i < 0) (if (d > 0) list.first() else list.last()) else list[(i + d + list.size) % list.size]
    }
    fun setVol(v: Float) { volume = v.coerceIn(0f, 1f); muted = false; ctx.getSharedPreferences("hayalos_global", 0).edit().putFloat("iptvVol", volume).apply() }
    fun seekBy(ms: Long) { if (exo.isCurrentMediaItemSeekable) exo.seekTo((exo.currentPosition + ms).coerceAtLeast(0)) else note = "Bu canlı yayında ileri/geri sarma yok" }
    fun togglePlay() { if (exo.playbackState == Player.STATE_IDLE) { errTick = 0; retry++ } else if (exo.playWhenReady) exo.pause() else exo.play() }
    fun pickMode(k: ChKind) { mode = k; cat = CAT_ALL }
    fun pickCat(c: CatChip) { cat = c.key; if (c.key == CAT_FAV_TV) mode = ChKind.TV else if (c.key == CAT_FAV_RADIO) mode = ChKind.RADIO }
    fun enterPip() {
        try { if (act != null) { osd = 0; panel = Panel.NONE; act.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) } else note = "Pencere içinde pencere açılamadı" }
        catch (_: Exception) { note = "Pencere içinde pencere açılamadı" }
    }
    BackHandler(true) {
        when {
            volEdit -> volEdit = false
            panel != Panel.NONE -> panel = Panel.NONE
            osd != 0 -> osd = 0
            else -> onExit()
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures(onTap = { if (panel != Panel.NONE) panel = Panel.NONE else osd = if (osd == 2) 0 else 2 }) }
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                keyTick++
                val kc = e.key.nativeKeyCode
                when {
                    volEdit -> when (kc) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> { setVol(stepVolume(volume, -1) ); true }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> { setVol(stepVolume(volume, 1)); true }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> { volEdit = false; true }
                        else -> false
                    }
                    kc in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 && digits.length < 4 -> { digits += (kc - KeyEvent.KEYCODE_0).toString(); true }
                    kc == KeyEvent.KEYCODE_CHANNEL_UP -> { zap(-1); if (osd == 0) osd = 1; true }
                    kc == KeyEvent.KEYCODE_CHANNEL_DOWN -> { zap(1); if (osd == 0) osd = 1; true }
                    kc == KeyEvent.KEYCODE_MEDIA_NEXT -> { zap(1); if (osd == 0) osd = 1; true }
                    kc == KeyEvent.KEYCODE_MEDIA_PREVIOUS -> { zap(-1); if (osd == 0) osd = 1; true }
                    kc == KeyEvent.KEYCODE_LAST_CHANNEL -> { prev?.let { cur = it }; true }
                    kc == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { togglePlay(); true }
                    kc == KeyEvent.KEYCODE_MEDIA_PLAY -> { exo.play(); true }
                    kc == KeyEvent.KEYCODE_MEDIA_PAUSE -> { exo.pause(); true }
                    kc == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { seekBy(10_000); true }
                    kc == KeyEvent.KEYCODE_MEDIA_REWIND -> { seekBy(-10_000); true }
                    else -> false
                }
            }
            .focusRequester(fr).focusable().onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onKeyEvent osd < 2 && panel == Panel.NONE
                if (osd == 2 || panel != Panel.NONE) return@onKeyEvent false
                when (e.key.nativeKeyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> { zap(-1); osd = 1; true }
                    KeyEvent.KEYCODE_DPAD_DOWN -> { zap(1); osd = 1; true }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_DPAD_LEFT -> { osd = 2; true }
                    KeyEvent.KEYCODE_MENU -> { osd = 2; panel = Panel.TOOLS; true }
                    KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_INFO -> { osd = 1; true }
                    else -> false
                }
            }
    ) {
        val d = LocalDensity.current
        val k = liveScale(maxWidth.value, maxHeight.value)
        AndroidView(
            factory = { c -> PlayerView(c).apply { useController = false; setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER); keepScreenOn = true; isFocusable = false; player = exo } },
            update = { it.resizeMode = resize }, modifier = Modifier.fillMaxSize()
        )
        CompositionLocalProvider(LocalDensity provides Density(d.density * k, d.fontScale)) {
            val is24 = remember { android.text.format.DateFormat.is24HourFormat(ctx) }
            val clock = remember(now) { SimpleDateFormat(if (is24) "HH:mm" else "h:mm", Locale.getDefault()).format(Date(now)) }
            val hhmm = remember { SimpleDateFormat(if (is24) "HH:mm" else "h:mm", Locale.getDefault()) }
            val prog = Iptv.epg[cur.tvgId]
            val (nowP, _) = nowNext(prog, now)
            val ups = upcoming(prog, now, 3)
            val curNum = channelNumber(all, cur)
            if (!inPip) Box(Modifier.fillMaxSize()) {
                // Merkez: yükleniyor / hata / radyo / tuşlanan numara / not
                if (buffering && err.isEmpty()) CircularProgressIndicator(Modifier.align(Alignment.Center).size(44.dp), color = h.a)
                if (isRadio(cur) && vH == 0 && err.isEmpty() && !buffering) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChMark(cur, 130.dp, 130.dp, 48f); Tx(cur.name, 18f, Color.White, FontWeight.Bold)
                }
                if (err.isNotEmpty()) Column(Modifier.align(Alignment.Center).clip(RoundedCornerShape(16.dp)).background(Color(0xCC000000)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tx(err, 14f, Color.White); Tx(cur.name, 11f, Color(0xAAFFFFFF)); Tx("OK: menü • ↑/↓: başka kanal • Geri: çık", 10f, Color(0xAAFFFFFF))
                }
                if (digits.isNotEmpty()) Tx(digits, 40f, Color.White, FontWeight.Bold, Modifier.align(Alignment.TopEnd).padding(top = 96.dp, end = 30.dp))
                if (note.isNotEmpty()) Tx(note, 13f, Color.White, FontWeight.Medium, Modifier.align(Alignment.TopCenter).padding(top = 100.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xB3000000)).padding(horizontal = 14.dp, vertical = 7.dp))

                // ── Üst katman: logo, yayın akışı çubuğu, CANLI / saat / istatistik ──
                AnimatedVisibility(osd >= 1, Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxWidth().height(110.dp).background(Brush.verticalGradient(listOf(Color(0x59000000), Color.Transparent))))
                        // Sol üst marka
                        Row(Modifier.padding(start = 37.dp, top = 36.dp), verticalAlignment = Alignment.CenterVertically) {
                            Canvas(Modifier.size(27.dp, 30.dp).offset(y = (-1.5f).dp)) {
                                val p = Path().apply { moveTo(size.width * 0.12f, size.height * 0.1f); lineTo(size.width * 0.92f, size.height * 0.5f); lineTo(size.width * 0.12f, size.height * 0.9f); close() }
                                val br = Brush.linearGradient(listOf(Color(0xFFC07CFF), Color(0xFF9A4DFB)), Offset(0f, 0f), Offset(size.width, size.height))
                                drawPath(p, br, style = Fill)
                                drawPath(p, br, style = Stroke(width = size.width * 0.2f, join = StrokeJoin.Round, cap = StrokeCap.Round))
                            }
                            Spacer(Modifier.width(19.dp))
                            Column {
                                Tx("HAYALOS", 29f, Color.White, FontWeight.Bold, Modifier.height(28.dp), spacing = 0.4f)
                                Spacer(Modifier.height(2.dp))
                                Tx("TV • FİLM • DİZİ", 13f, Color(0xFFC5D7EF), FontWeight.Medium, Modifier.height(15.dp), spacing = 2.5f)
                            }
                        }
                        // Üst orta: yayın akışı
                        val barW = if (nowP != null || ups.isNotEmpty()) 856.dp else 400.dp
                        Box(Modifier.align(Alignment.TopCenter).padding(top = 29.dp).width(barW).height(59.dp).clip(RoundedCornerShape(18.dp)).background(BarFill).border(1.dp, Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x26FFFFFF))), RoundedCornerShape(18.dp))) {
                            Box(Modifier.offset(x = 12.dp, y = 11.dp)) { ChMark(cur, 36.dp, 36.dp, 16f) }
                            Column(Modifier.offset(x = 57.dp, y = 14.dp)) {
                                Tx(cur.name, 14.5f, Color.White, FontWeight.SemiBold, Modifier.width(76.dp).height(16.dp))
                                Spacer(Modifier.height(2.dp))
                                Tx("YAYIN AKIŞI", 10.5f, Muted, FontWeight.Normal, Modifier.height(12.dp), spacing = 0.4f)
                            }
                            if (nowP != null || ups.isNotEmpty()) {
                                Box(Modifier.offset(x = 136.dp, y = 12.dp).width(1.dp).height(35.dp).background(Color(0x33FFFFFF)))
                                Column(Modifier.offset(x = 154.dp, y = 10.dp).width(126.dp)) {
                                    Tx("ŞİMDİ:", 12f, PurpleNow, FontWeight.Bold, Modifier.height(14.dp), spacing = 0.3f)
                                    Tx(nowP?.title ?: "Program bilgisi yok", 14f, Color.White, FontWeight.SemiBold, Modifier.height(18.dp))
                                    Spacer(Modifier.height(2.dp))
                                    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x59FFFFFF))) {
                                        if (nowP != null) Box(Modifier.fillMaxWidth(progressOf(nowP, now)).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF8E58E1), Color(0xFF4FC3E8)))))
                                    }
                                }
                                Box(Modifier.offset(x = 297.dp, y = 12.dp).width(1.dp).height(35.dp).background(Color(0x33FFFFFF)))
                                val xs = listOf(316.dp, 494.dp, 674.dp)
                                ups.forEachIndexed { i, pr ->
                                    Column(Modifier.offset(x = xs[i], y = 14.dp).width(146.dp)) {
                                        Tx(hhmm.format(Date(pr.start)), 12f, Muted, FontWeight.Normal, Modifier.height(14.dp))
                                        Tx(pr.title, 13.5f, Color.White, FontWeight.Medium, Modifier.height(17.dp))
                                    }
                                    if (i < ups.lastIndex) Column(Modifier.offset(x = xs[i] + 154.dp, y = 22.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) { repeat(3) { Box(Modifier.size(3.dp).clip(CircleShape).background(Color(0x66FFFFFF))) } }
                                }
                            } else {
                                Tx("Rehber bilgisi yok", 12f, Muted, FontWeight.Normal, Modifier.offset(x = 154.dp, y = 22.dp))
                            }
                        }
                        // Sağ üst: CANLI, saat, istatistik
                        Column(Modifier.align(Alignment.TopEnd).padding(top = 35.dp, end = 28.dp), horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (live) Row(Modifier.height(21.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xB35A1F2B)).border(1.dp, Color(0x66FF6B7B), RoundedCornerShape(6.dp)).padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFFF4D5E))); Spacer(Modifier.width(5.dp)); Tx("CANLI", 11f, Color(0xFFF0707F), FontWeight.Bold, spacing = 0.8f)
                                } else Row(Modifier.height(21.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x802A3A52)).border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(6.dp)).padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Tx("KAYIT", 11f, Color(0xFFC5D2E4), FontWeight.Bold, spacing = 0.8f)
                                }
                                Spacer(Modifier.width(11.dp))
                                Tx(clock, 23f, Color.White, FontWeight.SemiBold, spacing = 0.2f)
                            }
                            val st = statsLine(rate, vH, fps)
                            if (st.isNotEmpty()) { Spacer(Modifier.height(3.dp)); Tx(st, 12f, Color(0xFFADBBC8), FontWeight.Normal, spacing = 0.3f) }
                        }
                    }
                }

                // ── Sağ kenar sekmeleri ──
                AnimatedVisibility(osd == 2, Modifier.align(Alignment.TopEnd), enter = fadeIn(), exit = fadeOut()) {
                    Column(Modifier.padding(top = 228.dp, end = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SideTab("ARAÇLAR", Icons.Rounded.Tune) { panel = if (panel == Panel.TOOLS) Panel.NONE else Panel.TOOLS }
                        SideTab("KÜTÜPHANE", Icons.Rounded.VideoLibrary) { panel = if (panel == Panel.LIBRARY) Panel.NONE else Panel.LIBRARY }
                    }
                }

                // ── Açılır paneller ──
                if (osd == 2) when (panel) {
                    Panel.TOOLS -> {
                        val fr0 = remember { FocusRequester() }
                        LaunchedEffect(Unit) { delay(120); try { fr0.requestFocus() } catch (_: Exception) {} }
                        val tt = trackTick
                        SidePanel("Araçlar", Modifier.align(Alignment.TopEnd).padding(top = 100.dp, end = 82.dp)) {
                            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                PanelRow(Icons.Rounded.Language, "Ses dili", remember(tt, note) { audioName(exo) }, Modifier.focusRequester(fr0)) { note = cycleAudio(exo); trackTick++ }
                                PanelRow(Icons.Rounded.Subtitles, "Altyazı", remember(tt, note) { textName(exo) }) { note = cycleText(exo); trackTick++ }
                                PanelRow(Icons.Rounded.HighQuality, "Kalite", remember(tt, note) { qualityName(exo) }) { note = cycleQuality(exo); trackTick++ }
                                PanelRow(Icons.Rounded.AspectRatio, "Görüntü", when (resize) { AspectRatioFrameLayout.RESIZE_MODE_FIT -> "Sığdır"; AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Yakınlaştır"; else -> "Doldur" }) {
                                    resize = when (resize) { AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
                                }
                                PanelRow(Icons.Rounded.Speed, "Oynatma hızı", speedLabel(speed)) { speed = nextSpeed(speed); exo.setPlaybackSpeed(speed) }
                                PanelRow(Icons.Rounded.Schedule, "Uyku zamanlayıcısı", if (sleepMin == 0) "Kapalı" else "$sleepMin dk") {
                                    sleepMin = sleepOptions[(sleepOptions.indexOf(sleepMin) + 1) % sleepOptions.size]; note = if (sleepMin == 0) "Uyku zamanlayıcısı kapalı" else "$sleepMin dakika sonra oynatıcı kapanır"
                                }
                                PanelRow(Icons.Rounded.SwapHoriz, "Önceki kanal", prev?.name?.take(14) ?: "—") { prev?.let { cur = it; panel = Panel.NONE } ?: run { note = "Önceki kanal yok" } }
                                PanelRow(Icons.Rounded.Refresh, "Yayını yeniden yükle") { errTick = 0; retry++; panel = Panel.NONE }
                                if (Iptv.epgUrl.isNotBlank()) PanelRow(Icons.Rounded.EventNote, "Rehberi yenile") { scope.launch { Iptv.loadEpg(ctx); note = "Rehber güncellendi" }; note = "Rehber yenileniyor…" }
                                PanelRow(Icons.Rounded.Close, "Oynatıcıdan çık") { onExit() }
                            }
                        }
                    }
                    Panel.LIBRARY -> {
                        val fr0 = remember { FocusRequester() }
                        LaunchedEffect(Unit) { delay(120); try { fr0.requestFocus() } catch (_: Exception) {} }
                        val favL = all.filter { it.url in favs }
                        val recL = Iptv.recents.toList().mapNotNull { u -> all.firstOrNull { it.url == u } }
                        SidePanel("Kütüphane", Modifier.align(Alignment.TopEnd).padding(top = 100.dp, end = 82.dp)) {
                            LazyColumn(Modifier.heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                item { Tx("Favoriler (" + favL.size + ")", 11f, PurpleNow, FontWeight.Bold, Modifier.padding(top = 2.dp, bottom = 2.dp), spacing = 0.5f) }
                                if (favL.isEmpty()) item { Tx("Favori yok: bir kanala uzun basarak ekle.", 11f, Muted, maxLines = 2) }
                                itemsIndexed(favL.take(60), key = { _, c -> "f" + c.url }) { i, c -> ChannelRow(0, c, c.url == cur.url, if (i == 0) Modifier.focusRequester(fr0) else Modifier) { cur = c; panel = Panel.NONE } }
                                item { Tx("Son izlenenler (" + recL.size + ")", 11f, PurpleNow, FontWeight.Bold, Modifier.padding(top = 8.dp, bottom = 2.dp), spacing = 0.5f) }
                                if (recL.isEmpty()) item { Tx("Henüz kanal izlenmedi.", 11f, Muted) }
                                itemsIndexed(recL, key = { _, c -> "r" + c.url }) { i, c -> ChannelRow(0, c, c.url == cur.url, if (i == 0 && favL.isEmpty()) Modifier.focusRequester(fr0) else Modifier) { cur = c; panel = Panel.NONE } }
                                item { Tx("Listelerim (" + Iptv.saved.size + ")", 11f, PurpleNow, FontWeight.Bold, Modifier.padding(top = 8.dp, bottom = 2.dp), spacing = 0.5f) }
                                if (Iptv.saved.isEmpty()) item { Tx("Kayıtlı liste yok.", 11f, Muted) }
                                itemsIndexed(Iptv.saved.toList(), key = { _, s -> "l" + s.url }) { i, s ->
                                    PanelRow(Icons.Rounded.Dns, s.name, if (s.url == Iptv.url) "açık" else "", if (i == 0 && favL.isEmpty() && recL.isEmpty()) Modifier.focusRequester(fr0) else Modifier) {
                                        Iptv.setSource(ctx, s.url, s.epg); scope.launch { Iptv.load(ctx, true) }; note = "Liste yükleniyor: " + s.name; panel = Panel.NONE
                                    }
                                }
                            }
                        }
                    }
                    Panel.CHANNELS -> {
                        val st = rememberLazyListState()
                        val curIdx = all.indexOfFirst { it.url == cur.url }.coerceAtLeast(0)
                        val fr0 = remember { FocusRequester() }
                        LaunchedEffect(Unit) { st.scrollToItem(curIdx); delay(120); try { fr0.requestFocus() } catch (_: Exception) {} }
                        SidePanel("Kanal listesi (" + all.size + ")", Modifier.align(Alignment.TopEnd).padding(top = 100.dp, end = 82.dp)) {
                            LazyColumn(Modifier.heightIn(max = 400.dp), state = st, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                itemsIndexed(all.take(2000), key = { _, c -> c.url }) { i, c -> ChannelRow(i + 1, c, c.url == cur.url, if (i == curIdx) Modifier.focusRequester(fr0) else Modifier) { cur = c; panel = Panel.NONE } }
                            }
                        }
                    }
                    Panel.INFO -> {
                        val fr0 = remember { FocusRequester() }
                        LaunchedEffect(Unit) { delay(120); try { fr0.requestFocus() } catch (_: Exception) {} }
                        val vf = exo.videoFormat; val af = exo.audioFormat
                        val host = try { java.net.URI(cur.url).host ?: "" } catch (_: Exception) { "" }
                        val rows = listOf(
                            "Kanal" to ("$curNum · " + cur.name), "Grup" to cur.group, "Sunucu" to host,
                            "Çözünürlük" to (if (vH > 0) "${vW}×${vH}" else ""), "Görüntü oranı" to aspectLabel(vW, vH, vPar),
                            "Kare hızı" to (if (fps > 0f) "%.0f FPS".format(Locale.US, fps) else ""),
                            "Video" to listOfNotNull(vf?.sampleMimeType?.substringAfter('/')?.uppercase(), vf?.bitrate?.takeIf { it > 0 }?.let { rateLabel(it.toLong()) }).joinToString(" · "),
                            "Ses" to listOfNotNull(af?.sampleMimeType?.substringAfter('/')?.uppercase(), af?.channelCount?.takeIf { it > 0 }?.let { "$it kanal" }).joinToString(" · "),
                            "Tahmini bant" to rateLabel(rate), "Yayın türü" to (if (live) "Canlı" else "Kayıtlı")
                        ).filter { it.second.isNotBlank() }
                        SidePanel("Yayın bilgisi", Modifier.align(Alignment.TopEnd).padding(top = 100.dp, end = 82.dp)) {
                            rows.forEach { (a, b) -> Row(Modifier.fillMaxWidth()) { Tx(a, 12f, Muted, modifier = Modifier.width(110.dp)); Tx(b, 12.5f, Ink.text, FontWeight.Medium, Modifier.weight(1f)) } }
                            PanelRow(Icons.Rounded.Close, "Kapat", modifier = Modifier.focusRequester(fr0)) { panel = Panel.NONE }
                        }
                    }
                    Panel.NONE -> {}
                }

                // ── Alt: bölüm sekmeleri + cam panel ──
                AnimatedVisibility(osd == 2, Modifier.align(Alignment.BottomCenter), enter = fadeIn() + slideInVertically { it / 4 }, exit = fadeOut() + slideOutVertically { it / 4 }) {
                    Box(Modifier.padding(bottom = 14.dp).width(1286.dp).height(231.dp)) {
                        // TV | DİZİ | FİLM | RADYO
                        Row(
                            Modifier.align(Alignment.TopCenter).offset(y = 0.dp).height(38.dp).clip(RoundedCornerShape(14.dp)).background(PillFill.copy(alpha = 0.82f)).border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(14.dp)).padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChKind.values().forEach { m ->
                                val icon = when (m) { ChKind.TV -> Icons.Rounded.Tv; ChKind.SERIES -> Icons.Rounded.Movie; ChKind.MOVIE -> Icons.Rounded.Theaters; ChKind.RADIO -> Icons.Rounded.Radio }
                                val sel = mode == m
                                FocusBox(Modifier.height(30.dp), RoundedCornerShape(9.dp), onClick = { pickMode(m) }, plain = true) { f ->
                                    Row(Modifier.then(if (sel) Modifier.background(PillSel).border(1.dp, Color(0x59FFFFFF), RoundedCornerShape(9.dp)) else Modifier).fillMaxHeight().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(icon, null, tint = if (sel || f) Color.White else Color(0xB3FFFFFF), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Tx(m.title, 15f, if (sel || f) Color.White else Color(0xB3FFFFFF), FontWeight.SemiBold, spacing = 0.1f)
                                    }
                                }
                            }
                        }
                        // Cam panel
                        Column(
                            Modifier.align(Alignment.BottomCenter).width(1286.dp).height(184.dp).clip(RoundedCornerShape(22.dp)).background(PanelFill)
                                .border(1.dp, Brush.verticalGradient(listOf(PanelEdgeTop, PanelEdgeBottom)), RoundedCornerShape(22.dp))
                        ) {
                            Spacer(Modifier.height(9.dp))
                            LazyRow(Modifier.fillMaxWidth().height(37.dp), contentPadding = PaddingValues(horizontal = 9.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(chips, key = { _, c -> c.key }) { i, c ->
                                    val sel = cat == c.key
                                    val lk = chipLook(c.key, c.label)
                                    FocusBox(Modifier.height(37.dp).then(if (i == 0) Modifier.focusRequester(frChip) else Modifier), RoundedCornerShape(10.dp), onClick = { pickCat(c) }, plain = true) { f ->
                                        Row(
                                            Modifier.fillMaxHeight().background(if (sel) Color(0xFF2B94C4) else lk.fill).border(1.dp, if (sel) Cyan else lk.edge, RoundedCornerShape(10.dp)).padding(start = 15.dp, end = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(if (c.key == CAT_ALL) Icons.Rounded.GridView else lk.vec, null, tint = if (sel) Color.White else if (c.key == CAT_ALL) Color(0xFFDDE8F5) else lk.icon, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Tx(c.label, 16f, if (sel) Color(0xFFEAFFFF) else Color.White, FontWeight.Medium, Modifier.widthIn(max = 150.dp))
                                            if (c.count >= 0) { Spacer(Modifier.width(7.dp)); Tx(c.count.toString(), 16f, if (sel) Color(0xFFA2EDFF) else Color(0xFF8FA1B7), FontWeight.Normal) }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(9.dp))
                            if (list.isEmpty()) Box(Modifier.fillMaxWidth().height(74.dp), contentAlignment = Alignment.CenterStart) {
                                Tx(
                                    when (cat) { CAT_FAV_TV, CAT_FAV_RADIO -> "Favori yok: bir kanala uzun basarak favoriye ekle."; else -> if (mode == ChKind.TV) "Bu listede kanal yok." else "Bu listede " + mode.title + " içeriği bulunamadı (grup / adres adlarından anlaşılır)." },
                                    13f, Muted, modifier = Modifier.padding(start = 20.dp)
                                )
                            } else LazyRow(Modifier.fillMaxWidth().height(74.dp), state = rowState, contentPadding = PaddingValues(horizontal = 9.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                itemsIndexed(list.take(3000), key = { _, c -> c.url }) { i, c ->
                                    val sel = c.url == cur.url
                                    FocusBox(
                                        Modifier.width(84.dp).fillMaxHeight().then(if (i == selIdx) Modifier.focusRequester(frCard) else Modifier), RoundedCornerShape(10.dp),
                                        onLongClick = { Iptv.toggleFav(ctx, c.url); note = if (c.url in Iptv.favs) "Favorilere eklendi" else "Favoriden çıkarıldı" },
                                        onClick = { cur = c }, plain = true
                                    ) { _ ->
                                        Box(Modifier.fillMaxSize().background(if (sel) CardFillSel else CardFill).border(if (sel) 1.5f.dp else 1.dp, if (sel) Cyan else CardEdge, RoundedCornerShape(10.dp))) {
                                            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                                                Spacer(Modifier.height(8.dp))
                                                ChMark(c, 66.dp, 30.dp, 14f)
                                                Spacer(Modifier.height(3.dp))
                                                Tx(c.name, 12.5f, CardName, FontWeight.SemiBold, Modifier.padding(horizontal = 4.dp).height(14.dp), align = TextAlign.Center)
                                                Tx(cardSub(channelNumber(all, c), c), 11f, CardSub, FontWeight.Normal, Modifier.height(12.dp), align = TextAlign.Center)
                                            }
                                            if (c.url in favs) Icon(Icons.Rounded.Star, null, tint = Color(0xFFFBB94B), modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(11.dp))
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(9.dp))
                            // Kontrol çubuğu
                            Box(Modifier.fillMaxWidth().height(46.dp).background(BandShade)) {
                                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1FFFFFFF)))
                                // Sol: oynat/duraklat, önceki, -10, +10, sonraki | ses
                                Row(Modifier.align(Alignment.CenterStart).padding(start = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                    OsdBtn(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow) { togglePlay() }
                                    OsdBtn(Icons.Rounded.SkipPrevious) { zap(-1) }
                                    OsdBtn(Icons.Rounded.Replay10) { seekBy(-10_000) }
                                    OsdBtn(Icons.Rounded.Forward10) { seekBy(10_000) }
                                    OsdBtn(Icons.Rounded.SkipNext) { zap(1) }
                                    Spacer(Modifier.width(7.dp))
                                    Box(Modifier.width(1.dp).height(30.dp).background(Color(0x2EFFFFFF)))
                                    Spacer(Modifier.width(8.dp))
                                    OsdBtn(if (muted || volume == 0f) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp) { muted = !muted }
                                    VolumeBar(volume, muted, volEdit, { volEdit = true }, { setVol(it) })
                                }
                                // Orta: en-boy oranı, favori, PiP, CC, ses dili, hız, kalite
                                Row(Modifier.align(Alignment.CenterStart).offset(x = 455.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    val asp = aspectLabel(vW, vH, vPar)
                                    FocusBox(Modifier.height(38.dp), RoundedCornerShape(12.dp), onClick = {
                                        resize = when (resize) { AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
                                        note = "Görüntü: " + when (resize) { AspectRatioFrameLayout.RESIZE_MODE_FIT -> "sığdır"; AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "yakınlaştır"; else -> "doldur" }
                                    }, plain = true) { f ->
                                        Row(Modifier.fillMaxHeight().padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.AspectRatio, null, tint = if (f) Color.White else CtrlTint, modifier = Modifier.size(22.dp))
                                            if (asp.isNotEmpty()) { Spacer(Modifier.width(8.dp)); Tx(asp, 16f, CtrlText, FontWeight.Medium) }
                                        }
                                    }
                                    OsdBtn(if (cur.url in favs) Icons.Rounded.Star else Icons.Rounded.StarBorder, tint = if (cur.url in favs) Color(0xFFFBB94B) else CtrlTint) { Iptv.toggleFav(ctx, cur.url); note = if (cur.url in Iptv.favs) "Favorilere eklendi" else "Favoriden çıkarıldı" }
                                    if (pipOk) OsdBtn(Icons.Rounded.PictureInPictureAlt) { enterPip() }
                                    val tOn = remember(trackTick, note) { textOn(exo) }
                                    Badge("CC", tOn) { note = cycleText(exo); trackTick++ }
                                    OsdBtn(Icons.Rounded.VolumeUp) { note = cycleAudio(exo); trackTick++ }
                                    FocusBox(Modifier.height(38.dp), RoundedCornerShape(12.dp), onClick = { speed = nextSpeed(speed); exo.setPlaybackSpeed(speed) }, plain = true) { f ->
                                        Row(Modifier.fillMaxHeight().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Tx("Hız", 14f, if (f) Color.White else Color(0xFFB4BEC7), FontWeight.Normal); Spacer(Modifier.width(11.dp)); Tx(speedLabel(speed), 15f, CtrlText, FontWeight.Bold)
                                        }
                                    }
                                    val q = qualityBadge(vH)
                                    if (q.isNotEmpty()) Badge(q, false) { note = cycleQuality(exo); trackTick++ }
                                }
                                // Sağ: bilgi, liste, ebeveyn kilidi, yayını aktar, ayarlar
                                Row(Modifier.align(Alignment.CenterEnd).padding(end = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.5f.dp)) {
                                    OsdBtn(Icons.Outlined.Info) { panel = Panel.INFO }
                                    OsdBtn(Icons.Rounded.FormatListBulleted) { panel = Panel.CHANNELS }
                                    OsdBtn(if (Iptv.hideAdult) Icons.Rounded.Lock else Icons.Rounded.LockOpen) { Iptv.setHideAdult(ctx, !Iptv.hideAdult); note = if (Iptv.hideAdult) "Ebeveyn kilidi: +18 gruplar gizli" else "Ebeveyn kilidi: +18 gruplar görünür" }
                                    if (castOk) OsdBtn(Icons.Rounded.Airplay) { try { ctx.startActivity(castIntent) } catch (_: Exception) { note = "Bu cihazda yayın aktarma ayarı yok" } }
                                    OsdBtn(Icons.Rounded.Settings) { onExit() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SideTab(label: String, icon: ImageVector, onClick: () -> Unit) {
    FocusBox(Modifier.width(43.dp), RoundedCornerShape(14.dp), onClick = onClick, plain = true) { f ->
        Column(Modifier.fillMaxWidth().background(TabFill).border(1.dp, TabEdge, RoundedCornerShape(14.dp)).padding(top = 12.dp, bottom = 13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = if (f) Color.White else TabInk, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(11.dp))
            Tx(label, 12f, if (f) Color.White else TabInk, FontWeight.Medium, Modifier.vertical().rotate(-90f), spacing = 1.0f)
        }
    }
}

/** Ses çubuğu: OK ile düzenleme açılır, ←/→ 10'ar adım; dokunmayla sürüklenir. Oynatıcı sesini (uygulama içi) ayarlar. */
@Composable
private fun VolumeBar(v: Float, muted: Boolean, editing: Boolean, onEdit: () -> Unit, onSet: (Float) -> Unit) {
    FocusBox(Modifier.width(86.dp).height(38.dp), RoundedCornerShape(12.dp), onClick = onEdit, plain = true) { f ->
        Box(
            Modifier.fillMaxSize().padding(start = 4.dp, end = 7.dp)
                .pointerInput(Unit) { detectTapGestures { o -> onSet(o.x / size.width) } }
                .pointerInput(Unit) { detectHorizontalDragGestures { c, _ -> onSet(c.position.x / size.width) } },
            contentAlignment = Alignment.CenterStart
        ) {
            val shown = if (muted) 0f else v
            Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF444349)))
            Box(Modifier.fillMaxWidth(shown).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (editing) Color.White else Color(0xFF979AA1)))
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                Box(Modifier.offset(x = (maxWidth - 12.dp) * shown).size(12.dp).clip(CircleShape).background(if (f || editing) Color.White else Color(0xFFFCFCFC)))
            }
        }
    }
}

