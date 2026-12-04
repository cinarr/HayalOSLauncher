package com.hayalos.launcher

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun typeLabel(t: Int) = when (t) {
    TvType.MOVIE -> "Film"; TvType.SERIES, TvType.SEASON -> "Dizi"; TvType.EPISODE -> "Bölüm"
    TvType.CLIP -> "Klip"; TvType.EVENT -> "Etkinlik"; TvType.CHANNEL -> "Kanal"; else -> ""
}

/** Bilinen video/içerik sağlayıcıları (uygulama adından eşleşir; yalnızca yüklü olanlar gösterilir). */
private val PROVIDER_RE = Regex("netflix|youtube|disney|prime video|amazon|inat|nuvio|stremio|exxen|blu ?tv|\\btod\\b|gain|bein|tabii|trt|hbo|\\bmax\\b|apple tv|puhu|mubi|twitch|plex|jellyfin|kodi|mx player|vlc", RegexOption.IGNORE_CASE)
internal fun isProvider(label: String) = PROVIDER_RE.containsMatchIn(label)

/** Raf başlığı: kanal adı varsa o, yoksa "Sıradaki" ya da uygulama adı. */
internal fun shelfTitle(it: TvItem, appLabel: String): String {
    val base = when { it.watchNext -> "Sıradaki"; it.channel.isNotBlank() -> it.channel; else -> "Öneriler" }
    return if (appLabel.isBlank() || base.contains(appLabel, true)) base else "$appLabel • $base"
}

@Composable
internal fun PosterCard(item: TvItem, app: TvApp?, modifier: Modifier = Modifier.fillMaxWidth().aspectRatio(0.72f)) {
    val ctx = LocalContext.current
    val h = LocalTheme.current.hues
    var bmp by remember(item.poster) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(item.poster) { bmp = withContext(Dispatchers.IO) { TvContent.poster(ctx, item.poster) } }
    FocusBox(modifier, RoundedCornerShape(14.dp), onClick = {
        if (!TvContent.open(ctx, item)) Toast.makeText(ctx, "İçerik açılamadı", Toast.LENGTH_SHORT).show()
    }) { f ->
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(h.b.copy(alpha = 0.5f), h.a.copy(alpha = 0.2f))))) {
            bmp?.let { Image(it, item.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xDD000000))))
            if (app != null) Image(app.icon, app.label, Modifier.align(Alignment.TopStart).padding(6.dp).size(18.dp).clip(RoundedCornerShape(5.dp)))
            if (item.rating >= 0) Text("★ " + "%.1f".format(item.rating), color = Color(0xFFFFD25A), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x99000000)).padding(horizontal = 5.dp, vertical = 1.dp))
            Column(Modifier.align(Alignment.BottomStart).padding(8.dp)) {
                val meta = listOf(typeLabel(item.type), item.release.take(4)).filter { it.isNotBlank() }.joinToString(" • ")
                if (meta.isNotBlank()) Text(meta, color = h.a, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                Text(item.title, color = Color.White, fontSize = if (f) 12.sp else 11.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (item.resumable) LinearProgressIndicator(progress = { item.progress }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(3.dp), color = h.a, trackColor = Color(0x44FFFFFF))
            }
        }
    }
}

/** Android TV uygulamalarının paylaştığı film, dizi ve kanal önerilerinin tamamı; süzgeç ve uygulama seçimiyle. */
@Composable
fun ContentHubPage(ui: UiCtx, onBack: () -> Unit) {
    val all = rememberTvItems()
    var filter by remember { mutableStateOf(ContentFilter.ALL) }
    var pkg by remember { mutableStateOf<String?>(null) }
    var shelves by remember { mutableStateOf(true) }
    val appBy = remember(ui.apps) { ui.apps.associateBy { it.pkg } }
    val shown = remember(all, filter, pkg) { filterContent(all ?: emptyList(), filter, pkg) }
    val providers = remember(ui.apps) { ui.apps.filter { isProvider(it.label) }.sortedBy { it.label.lowercase() } }
    val ctxH = LocalContext.current
    val pkgs = remember(all) { (all ?: emptyList()).groupingBy { it.pkg }.eachCount().entries.sortedByDescending { it.value } }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageHeader("İçerik merkezi", if (all == null) "Yükleniyor…" else all.size.toString() + " içerik • Android TV önerileri", onBack)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ContentFilter.values().toList()) { f ->
                val n = filterContent(all ?: emptyList(), f, pkg).size
                GlassButton(f.title + if (all != null) " ($n)" else "", Icons.Rounded.Movie, selected = f == filter) { filter = f }
            }
        }
        if (pkgs.size > 1) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { GlassButton("Tüm uygulamalar", Icons.Rounded.Apps, selected = pkg == null) { pkg = null } }
            items(pkgs) { e ->
                val a = appBy[e.key]
                GlassButton((a?.label ?: e.key.substringAfterLast('.')) + " (" + e.value + ")", Icons.Rounded.Apps, selected = pkg == e.key) { pkg = e.key }
            }
        }
        if (providers.isNotEmpty()) {
            Text("Yüklü içerik sağlayıcıları", color = Ink.muted, fontSize = 10.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(providers) { a ->
                    val n = (all ?: emptyList()).count { it.pkg == a.pkg }
                    GlassButton(a.label + if (all == null) "" else if (n > 0) " • $n içerik" else " • öneri paylaşmıyor, aç", Icons.Rounded.PlayArrow) {
                        if (n > 0) { pkg = a.pkg; filter = ContentFilter.ALL } else ui.open(a)
                    }
                }
            }
        }
        GlassButton(if (shelves) "Görünüm: Raflar" else "Görünüm: Izgara", Icons.Rounded.Dashboard) { shelves = !shelves }
        when {
            all == null -> Text("Öneriler yükleniyor…", color = Ink.muted, fontSize = 12.sp)
            shown.isEmpty() -> Text(
                if (all.isEmpty()) (if (TvContent.denied) "Android bu uygulamaya içerik önerilerini okuma izni vermedi. Sistem, öneri verisini yalnızca varsayılan ana ekrana açabilir; HayalOS'u varsayılan ana ekran yapınca tekrar dene."
                    else "Uygulamalar şu an öneri paylaşmıyor. Akış uygulamalarında içerik izledikçe burada görünür.")
                else when (filter) {
                    ContentFilter.TOP -> "Uygulamalar puan bilgisi paylaşmıyor; bu süzgeçte gösterilecek içerik yok."
                    ContentFilter.NEW -> "Uygulamalar çıkış tarihi paylaşmıyor; bu süzgeçte gösterilecek içerik yok."
                    else -> "Bu süzgeçte içerik yok."
                }, color = Ink.muted, fontSize = 12.sp
            )
            shelves -> {
                val groups = remember(shown) { shown.groupBy { shelfTitle(it, appBy[it.pkg]?.label ?: "") + "\u0000" + it.pkg }.entries.toList() }
                androidx.compose.foundation.lazy.LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(groups) { g ->
                        Text(g.key.substringBefore('\u0000'), color = Ink.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        LazyRow(Modifier.fillMaxWidth().height(160.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(g.value) { PosterCard(it, appBy[it.pkg], Modifier.width(112.dp).fillMaxHeight()) }
                        }
                    }
                }
            }
            else -> LazyVerticalGrid(columns = GridCells.Adaptive(118.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(4.dp)) {
                items(shown.distinctBy { it.pkg + it.title }) { PosterCard(it, appBy[it.pkg]) }
            }
        }
    }
}
