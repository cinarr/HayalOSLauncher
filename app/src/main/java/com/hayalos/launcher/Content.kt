package com.hayalos.launcher

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.tv.TvContract
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/** Android TV uygulamalarının sisteme verdiği "Sıradaki" ve önizleme içerikleri. */
data class TvItem(
    val title: String, val desc: String, val poster: String?, val intentUri: String?, val pkg: String, val watchNext: Boolean,
    val type: Int = -1, val rating: Double = -1.0, val release: String = "", val posMs: Long = 0L, val durMs: Long = 0L,
    val channel: String = ""
) {
    /** Kaldığın yerden devam edilebilir mi (başlanmış, bitmemiş)? */
    val resumable: Boolean get() = durMs > 0 && posMs > 0 && posMs < durMs * 0.97
    val progress: Float get() = if (durMs > 0) (posMs.toFloat() / durMs).coerceIn(0f, 1f) else 0f
}

/** Android TV program tipleri (TvContract.PreviewPrograms.TYPE_*). */
object TvType { const val MOVIE = 0; const val SERIES = 1; const val SEASON = 2; const val EPISODE = 3; const val CLIP = 4; const val EVENT = 5; const val CHANNEL = 6 }

/** Puanı 10 üzerinden normalleştirir: 0 = yıldız (5 üzerinden), 2 = yüzde; diğer biçimlerde -1. */
fun ratingOutOf10(style: Int, raw: String?): Double {
    val v = raw?.trim()?.replace(',', '.')?.toDoubleOrNull() ?: return -1.0
    return when (style) { 0 -> if (v in 0.0..5.0) v * 2 else -1.0; 2 -> if (v in 0.0..100.0) v / 10 else -1.0; else -> -1.0 }
}

enum class ContentFilter(val title: String) { ALL("Tümü"), CONTINUE("İzlemeye devam"), NEW("Yeni çıkanlar"), TOP("En yüksek puan"), MOVIES("Filmler"), SERIES("Diziler"), LIVE("Canlı ve kanal") }

/** Öneri listesini seçili süzgece ve (varsa) uygulamaya göre süzer/sıralar. */
fun filterContent(all: List<TvItem>, f: ContentFilter, pkg: String?): List<TvItem> {
    val l = if (pkg == null) all else all.filter { it.pkg == pkg }
    return when (f) {
        ContentFilter.ALL -> l
        ContentFilter.CONTINUE -> l.filter { it.resumable || it.watchNext }.sortedByDescending { it.progress }
        ContentFilter.NEW -> l.filter { it.release.isNotBlank() }.sortedByDescending { it.release }
        ContentFilter.TOP -> l.filter { it.rating >= 0 }.sortedByDescending { it.rating }
        ContentFilter.MOVIES -> l.filter { it.type == TvType.MOVIE }
        ContentFilter.SERIES -> l.filter { it.type == TvType.SERIES || it.type == TvType.SEASON || it.type == TvType.EPISODE }
        ContentFilter.LIVE -> l.filter { it.type == TvType.CHANNEL || it.type == TvType.EVENT }
    }
}

object TvContent {
    /** denied: sistem bu uygulamaya içerik okuma izni vermedi. */
    var denied = false
    private val posters = ConcurrentHashMap<String, ImageBitmap>()

    fun load(ctx: Context): List<TvItem> {
        denied = false
        val out = ArrayList<TvItem>()
        val own = ctx.packageName
        // Önizleme kanallarının adları (ör. "Popüler", "Türkçe diziler"); okunamazsa raflar uygulama adıyla gruplanır.
        val channels = HashMap<Long, String>()
        try {
            ctx.contentResolver.query(TvContract.Channels.CONTENT_URI, arrayOf(android.provider.BaseColumns._ID, TvContract.Channels.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
                while (c.moveToNext()) { val n = c.getString(1); if (!n.isNullOrBlank()) channels[c.getLong(0)] = n }
            }
        } catch (_: Exception) { }
        val sources = listOf(TvContract.WatchNextPrograms.CONTENT_URI to true, TvContract.PreviewPrograms.CONTENT_URI to false)
        for ((uri, wn) in sources) {
            try {
                val cols = ArrayList(listOf(
                    TvContract.BaseTvColumns.COLUMN_PACKAGE_NAME, TvContract.PreviewPrograms.COLUMN_TITLE, TvContract.PreviewPrograms.COLUMN_SHORT_DESCRIPTION,
                    TvContract.PreviewPrograms.COLUMN_POSTER_ART_URI, TvContract.PreviewPrograms.COLUMN_INTENT_URI, TvContract.PreviewPrograms.COLUMN_TYPE,
                    TvContract.PreviewPrograms.COLUMN_REVIEW_RATING, TvContract.PreviewPrograms.COLUMN_REVIEW_RATING_STYLE, TvContract.PreviewPrograms.COLUMN_RELEASE_DATE,
                    TvContract.PreviewPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS, TvContract.PreviewPrograms.COLUMN_DURATION_MILLIS,
                    TvContract.PreviewPrograms.COLUMN_THUMBNAIL_URI
                ))
                if (!wn) cols.add(TvContract.PreviewPrograms.COLUMN_CHANNEL_ID)
                ctx.contentResolver.query(uri, cols.toTypedArray(), null, null, null)?.use { c ->
                    while (c.moveToNext() && out.size < 600) {
                        val pkg = c.getString(0) ?: continue
                        val title = c.getString(1) ?: continue
                        if (pkg == own) continue
                        val thumb = c.getString(11)
                        out.add(TvItem(title, c.getString(2) ?: "", c.getString(3) ?: thumb, c.getString(4), pkg, wn,
                            c.getInt(5), ratingOutOf10(c.getInt(7), c.getString(6)), c.getString(8) ?: "", c.getLong(9), c.getLong(10),
                            if (wn) "" else (channels[c.getLong(12)] ?: "")))
                    }
                }
            } catch (_: SecurityException) { denied = true } catch (_: Exception) { }
        }
        // "Sıradaki" önce gelir; aynı içerik aynı rafta iki kez gösterilmez.
        return out.distinctBy { it.pkg + "|" + it.title + "|" + it.channel + "|" + it.watchNext }.sortedByDescending { it.watchNext }
    }

    /** Afişi sistemden veya yalnızca HTTPS adresinden alır; başarısızsa null. */
    fun poster(ctx: Context, uri: String?): ImageBitmap? {
        if (uri.isNullOrBlank()) return null
        posters[uri]?.let { return it }
        return try {
            val u = Uri.parse(uri)
            fun open(): java.io.InputStream? = when (u.scheme) {
                "https" -> (URL(uri).openConnection() as HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 8000 }.inputStream
                "content", "file", "android.resource" -> ctx.contentResolver.openInputStream(u)
                else -> null
            }
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            open()?.use { BitmapFactory.decodeStream(it, null, o) }
            if (o.outWidth <= 0) return null
            var s = 1
            while (o.outWidth / (s * 2) >= 640) s *= 2
            val bmp = open()?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) } ?: return null
            bmp.asImageBitmap().also { if (posters.size > 150) posters.clear(); posters[uri] = it }
        } catch (_: Exception) { null }
    }

    fun open(ctx: Context, it: TvItem): Boolean = try {
        val i = if (!it.intentUri.isNullOrBlank()) Intent.parseUri(it.intentUri, Intent.URI_INTENT_SCHEME) else ctx.packageManager.getLaunchIntentForPackage(it.pkg)
        if (i == null) false else { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); i.component?.let { } ; ctx.startActivity(i); true }
    } catch (_: Exception) { false }
}

@Composable
private fun MotionCard(item: TvItem, ui: UiCtx, idx: Int) {
    val ctx = LocalContext.current
    val h = LocalTheme.current.hues
    var bmp by remember(item.poster) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(item.poster) { bmp = withContext(Dispatchers.IO) { TvContent.poster(ctx, item.poster) } }
    // Yavaş yakınlaşma/uzaklaşma: her kart farklı hızda, hepsi aynı anda kıpırdamaz
    val tr = rememberInfiniteTransition(label = "kb")
    val spd = LocalAnimSpeed.current
    val z by tr.animateFloat(1f, if (spd == 3) 1f else 1.12f, infiniteRepeatable(tween(animMs(7000 + (idx % 4) * 900, spd), easing = LinearEasing), RepeatMode.Reverse), label = "z")
    FocusBox(Modifier.width(150.dp).fillMaxSize(), RoundedCornerShape(14.dp), onClick = {
        if (!TvContent.open(ctx, item)) Toast.makeText(ctx, "İçerik açılamadı", Toast.LENGTH_SHORT).show()
    }) { f ->
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(h.b.copy(alpha = 0.55f), h.a.copy(alpha = 0.25f))))) {
            bmp?.let { Image(it, item.title, Modifier.fillMaxSize().graphicsLayer { scaleX = z; scaleY = z }, contentScale = ContentScale.Crop) }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))))
            Column(Modifier.align(Alignment.BottomStart).padding(8.dp)) {
                if (item.watchNext) Text("SIRADAKİ", color = h.a, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                Text(item.title, color = Color.White, fontSize = if (f) 12.sp else 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (item.desc.isNotBlank()) Text(item.desc, color = Color(0xCCFFFFFF), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Ana ekranda film, dizi ve kanal önerilerini hareketli kartlarla gösterir; sistem vermezse bunu açıkça söyler. */
@Composable
fun ContentRail(ui: UiCtx, modifier: Modifier = Modifier, all: List<TvItem>?, onAll: (() -> Unit)? = null, title: String = "Sıradaki öneriler") {
    val list = all?.take(16)
    Panel(modifier, title, if (onAll != null) "Tümü ›" else null, onAll) {
        when {
            list == null -> Text("Yükleniyor…", color = Ink.muted, fontSize = 9.sp)
            list.isEmpty() -> Text(
                if (TvContent.denied) "Android bu uygulamaya içerik önerilerini okuma izni vermedi. Sistem, öneri verisini yalnızca varsayılan ana ekrana açabilir; HayalOS'u varsayılan ana ekran yapınca tekrar dene."
                else "Uygulamalar şu an öneri paylaşmıyor. Streaming uygulamalarında içerik izledikçe burada görünür.",
                color = Ink.muted, fontSize = 9.sp, maxLines = 3
            )
            else -> LazyRow(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list.size) { i -> MotionCard(list[i], ui, i) }
            }
        }
    }
}

/** Öneri listesini yükler ve 10 dakikada bir tazeler; null = henüz yüklenmedi. */
@Composable
fun rememberTvItems(): List<TvItem>? {
    val ctx = LocalContext.current
    var items by remember { mutableStateOf<List<TvItem>?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            items = withContext(Dispatchers.IO) { TvContent.load(ctx) }
            kotlinx.coroutines.delay(10 * 60_000L)
        }
    }
    return items
}
