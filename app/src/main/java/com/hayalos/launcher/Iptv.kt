package com.hayalos.launcher

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.zip.GZIPInputStream

data class Channel(val name: String, val url: String, val logo: String, val group: String, val tvgId: String)
data class Programme(val start: Long, val stop: Long, val title: String, val desc: String)

private val ATTR = Regex("""([A-Za-z][\w-]*)="([^"]*)"""")

/** M3U / M3U8 çalma listesini ayrıştırır. Yalnızca http(s) adresleri alınır. */
fun parseM3u(text: String): List<Channel> {
    val out = ArrayList<Channel>()
    var name = ""; var logo = ""; var group = ""; var id = ""; var extGroup = ""
    for (raw in text.lineSequence()) {
        val l = raw.trim().removePrefix("﻿")
        when {
            l.startsWith("#EXTINF", true) -> {
                val attrs = ATTR.findAll(l).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                logo = attrs["tvg-logo"] ?: ""; group = attrs["group-title"] ?: extGroup; id = attrs["tvg-id"] ?: ""
                val comma = l.lastIndexOf(',')
                name = (if (comma >= 0) l.substring(comma + 1).trim() else "").ifBlank { attrs["tvg-name"] ?: "" }
            }
            l.startsWith("#EXTGRP:", true) -> extGroup = l.substringAfter(':').trim()
            l.isEmpty() || l.startsWith("#") -> {}
            else -> {
                if ((l.startsWith("http://", true) || l.startsWith("https://", true)) && name.isNotBlank())
                    out.add(Channel(name, l, logo, group.ifBlank { "Diğer" }, id))
                name = ""; logo = ""; group = ""; id = ""
            }
        }
    }
    return out
}

/** XMLTV zamanı: "20261204123000 +0300" → epoch ms; çözülemezse -1. */
fun xmltvTime(s: String): Long = try {
    val t = s.trim()
    val fmt = if (t.contains(' ')) "yyyyMMddHHmmss Z" else "yyyyMMddHHmmss"
    SimpleDateFormat(fmt, Locale.US).parse(if (t.length >= 14) t else t.padEnd(14, '0'))?.time ?: -1L
} catch (_: Exception) { -1L }

/** XMLTV rehberini akış olarak okur; yalnızca istenen kanalların [from, to] aralığındaki programlarını tutar. */
fun parseXmltv(ins: InputStream, ids: Set<String>, from: Long, to: Long): Map<String, List<Programme>> {
    val out = HashMap<String, MutableList<Programme>>()
    val p = android.util.Xml.newPullParser()
    p.setInput(ins, null)
    var ch = ""; var st = 0L; var en = 0L; var title = ""; var desc = ""; var inProg = false
    var ev = p.eventType
    while (ev != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
        when (ev) {
            org.xmlpull.v1.XmlPullParser.START_TAG -> when (p.name) {
                "programme" -> { inProg = true; ch = p.getAttributeValue(null, "channel") ?: ""; st = xmltvTime(p.getAttributeValue(null, "start") ?: ""); en = xmltvTime(p.getAttributeValue(null, "stop") ?: ""); title = ""; desc = "" }
                "title" -> if (inProg && title.isEmpty()) title = p.nextText().trim()
                "desc" -> if (inProg && desc.isEmpty()) desc = p.nextText().trim()
            }
            org.xmlpull.v1.XmlPullParser.END_TAG -> if (p.name == "programme") {
                inProg = false
                if (ch in ids && st > 0 && en > st && en > from && st < to && title.isNotBlank()) out.getOrPut(ch) { ArrayList() }.add(Programme(st, en, title, desc.take(300)))
            }
        }
        ev = p.next()
    }
    return out.mapValues { e -> e.value.sortedBy { it.start } }
}

/** Şu an ve sıradaki program. */
fun nowNext(list: List<Programme>?, now: Long): Pair<Programme?, Programme?> {
    if (list.isNullOrEmpty()) return null to null
    val cur = list.firstOrNull { now >= it.start && now < it.stop }
    val next = list.firstOrNull { it.start >= (cur?.stop ?: now) }
    return cur to next
}

/** Kanal listesini seçili gruba ve aramaya göre süzer. Grup: "*fav", "*recent", "*all" ya da grup adı. */
fun filterChannels(all: List<Channel>, group: String, favs: Set<String>, recents: List<String>, q: String): List<Channel> {
    val base = when (group) {
        "*fav" -> all.filter { it.url in favs }
        "*recent" -> recents.mapNotNull { u -> all.firstOrNull { it.url == u } }
        "*all" -> all
        else -> all.filter { it.group == group }
    }
    return if (q.isBlank()) base else base.filter { it.name.contains(q, ignoreCase = true) }
}

/** Kayıtlı çalma listesi. */
data class SavedList(val name: String, val url: String, val epg: String)

/** Xtream Codes girişi "sunucu kullanıcı şifre" (boşluk ya da satır sonuyla ayrılmış) → üçlü; eksikse null. */
fun parseXtreamInput(text: String): Triple<String, String, String>? {
    val t = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return if (t.size == 3) Triple(t[0], t[1], t[2]) else null
}

/** Xtream Codes bilgilerinden M3U ve XMLTV adresleri; eksik bilgi varsa null. http(s):// yoksa http:// eklenir. */
fun xtreamUrls(server: String, user: String, pass: String): Pair<String, String>? {
    val s = server.trim().trimEnd('/')
    if (s.isBlank() || user.isBlank() || pass.isBlank()) return null
    val base = if (s.startsWith("http://", true) || s.startsWith("https://", true)) s else "http://$s"
    val u = java.net.URLEncoder.encode(user.trim(), "UTF-8"); val p = java.net.URLEncoder.encode(pass.trim(), "UTF-8")
    return "$base/get.php?username=$u&password=$p&type=m3u_plus&output=ts" to "$base/xmltv.php?username=$u&password=$p"
}

/** Listeye verilecek ad: adresin sunucu adı. */
fun listName(url: String): String = try { URL(url).host.removePrefix("www.").ifBlank { "Liste" } } catch (_: Exception) { "Liste" }

fun encodeLists(l: List<SavedList>): String = l.joinToString("\n") { it.name.replace('\t', ' ').replace('\n', ' ') + "\t" + it.url + "\t" + it.epg }
fun decodeLists(s: String): List<SavedList> = s.split('\n').mapNotNull { ln -> val p = ln.split('\t'); if (p.size >= 2 && p[1].isNotBlank()) SavedList(p[0], p[1], p.getOrElse(2) { "" }) else null }

/** Yeni listeyi başa ekler, aynı adresi tekrarlamaz, en çok 12 tutar. */
fun addSaved(old: List<SavedList>, n: SavedList): List<SavedList> = (listOf(n) + old.filter { it.url != n.url }).take(12)

/** Yetişkin içerik grubu mu (ad üzerinden). */
fun isAdultGroup(g: String): Boolean = Regex("xxx|adult|\\+18|18\\+|erotic|yeti[sş]kin|porn", RegexOption.IGNORE_CASE).containsMatchIn(g)

/** Canlı TV kaynağı: çalma listesi + isteğe bağlı XMLTV rehberi. Tüm veri cihazda tutulur; adresler yalnızca kullanıcının girdiği sunuculara gider. */
object Iptv {
    var channels by mutableStateOf<List<Channel>>(emptyList())
    var loading by mutableStateOf(false)
    var status by mutableStateOf("")
    val epg = mutableStateMapOf<String, List<Programme>>()
    var url by mutableStateOf("")
    var epgUrl by mutableStateOf("")
    /** Ana ekrandan açılan kanalın adresi; IptvPage açılınca oynatır ve temizler. */
    var pendingPlay: String? = null
    val favs = mutableStateListOf<String>()
    val recents = mutableStateListOf<String>()
    private var loaded = false
    val saved = mutableStateListOf<SavedList>()
    var hideAdult by mutableStateOf(false)
    /** +18 gruplar gizli seçiliyse onlar çıkarılmış kanal listesi. */
    val visible: List<Channel> get() = if (hideAdult) channels.filter { !isAdultGroup(it.group) } else channels

    private fun g(ctx: Context) = ctx.getSharedPreferences("hayalos_global", Context.MODE_PRIVATE)
    private fun cacheM3u(ctx: Context) = File(ctx.cacheDir, "iptv/playlist.m3u")
    private fun cacheEpg(ctx: Context) = File(ctx.cacheDir, "iptv/epg.xml")

    fun init(ctx: Context) {
        if (loaded) return
        loaded = true
        val p = g(ctx)
        url = p.getString("iptvUrl", "") ?: ""; epgUrl = p.getString("iptvEpg", "") ?: ""
        saved.clear(); saved.addAll(decodeLists(p.getString("iptvLists", "") ?: ""))
        hideAdult = p.getBoolean("iptvAdult", false)
        favs.clear(); favs.addAll((p.getString("iptvFav", "") ?: "").split('\n').filter { it.isNotBlank() })
        recents.clear(); recents.addAll((p.getString("iptvRecent", "") ?: "").split('\n').filter { it.isNotBlank() })
    }

    fun setSource(ctx: Context, playlist: String, epgAddr: String) {
        url = playlist.trim(); epgUrl = epgAddr.trim()
        if (url.startsWith("http", true)) { val l = addSaved(saved.toList(), SavedList(listName(url), url, epgUrl)); saved.clear(); saved.addAll(l) }
        g(ctx).edit().putString("iptvUrl", url).putString("iptvEpg", epgUrl).putString("iptvLists", encodeLists(saved)).apply()
    }

    fun removeSaved(ctx: Context, u: String) { saved.removeAll { it.url == u }; g(ctx).edit().putString("iptvLists", encodeLists(saved)).apply() }
    fun setHideAdult(ctx: Context, b: Boolean) { hideAdult = b; g(ctx).edit().putBoolean("iptvAdult", b).apply() }

    fun toggleFav(ctx: Context, u: String) {
        if (u in favs) favs.remove(u) else favs.add(u)
        g(ctx).edit().putString("iptvFav", favs.joinToString("\n")).apply()
    }

    fun played(ctx: Context, u: String) {
        recents.remove(u); recents.add(0, u); while (recents.size > 15) recents.removeAt(recents.size - 1)
        g(ctx).edit().putString("iptvRecent", recents.joinToString("\n")).apply()
    }

    private fun download(src: String, dest: File, limit: Long): String? {
        var conn: HttpURLConnection? = null
        return try {
            if (!(src.startsWith("http://", true) || src.startsWith("https://", true))) return "Adres http:// veya https:// ile başlamalı"
            conn = (URL(src).openConnection() as HttpURLConnection).apply { connectTimeout = 12000; readTimeout = 25000; setRequestProperty("User-Agent", "HayalOS-IPTV") }
            if (conn.responseCode != 200) return "Sunucu yanıtı: " + conn.responseCode
            dest.parentFile?.mkdirs()
            var n = 0L
            conn.inputStream.use { i -> dest.outputStream().use { o ->
                val b = ByteArray(64 * 1024)
                while (true) { val r = i.read(b); if (r < 0) break; n += r; if (n > limit) return "Dosya çok büyük"; o.write(b, 0, r) }
            } }
            null
        } catch (e: Exception) { "Bağlantı kurulamadı" } finally { conn?.disconnect() }
    }

    /** Yerel M3U dosyasını (dosya seçiciden) önbelleğe alır ve kaynak olarak işaretler. */
    suspend fun importFile(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val f = cacheM3u(ctx); f.parentFile?.mkdirs()
            ctx.contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } } ?: return@withContext false
            setSource(ctx, "dosya:" + (uri.lastPathSegment ?: "yerel"), epgUrl); true
        } catch (_: Exception) { false }
    }

    suspend fun load(ctx: Context, force: Boolean = false) {
        init(ctx)
        if (loading || (!force && channels.isNotEmpty())) return
        loading = true; status = "Yükleniyor…"
        val res = withContext(Dispatchers.IO) {
            var err: String? = null
            val f = cacheM3u(ctx)
            if (url.startsWith("http", true)) err = download(url, f, 60L * 1024 * 1024)
            if (!f.exists()) return@withContext emptyList<Channel>() to (err ?: "Henüz çalma listesi eklenmedi")
            val list = try { parseM3u(f.readText()) } catch (_: Exception) { emptyList() }
            list to (if (list.isEmpty()) (err ?: "Listede oynatılabilir http(s) kanal bulunamadı") else (err?.let { "Çevrimdışı kopya kullanılıyor ($it)" } ?: ""))
        }
        channels = res.first; status = res.second; loading = false
        if (channels.isNotEmpty() && epgUrl.isNotBlank()) loadEpg(ctx)
    }

    suspend fun loadEpg(ctx: Context) {
        val ids = channels.map { it.tvgId }.filter { it.isNotBlank() }.toSet()
        if (ids.isEmpty() || epgUrl.isBlank()) return
        val m = withContext(Dispatchers.IO) {
            try {
                val f = cacheEpg(ctx)
                if (download(epgUrl, f, 120L * 1024 * 1024) != null && !f.exists()) return@withContext null
                val head = ByteArray(2); f.inputStream().use { it.read(head) }
                val gz = head[0] == 0x1f.toByte() && head[1] == 0x8b.toByte()
                val now = System.currentTimeMillis()
                f.inputStream().buffered().use { raw -> (if (gz) GZIPInputStream(raw) else raw).use { parseXmltv(it, ids, now - 3 * 3600_000L, now + 24 * 3600_000L) } }
            } catch (_: Exception) { null }
        }
        if (m != null) { epg.clear(); epg.putAll(m) }
    }

    private val logos = object : android.util.LruCache<String, ImageBitmap>(300) {}
    /** Kanal logosunu (http veya https) küçük boyutta yükler. */
    fun logo(src: String): ImageBitmap? {
        if (src.isBlank()) return null
        logos.get(src)?.let { return it }
        return try {
            val c = (URL(src).openConnection() as HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 8000 }
            val bytes = c.inputStream.use { it.readBytes() }
            val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
            var s = 1; while (o.outWidth / (s * 2) >= 160) s *= 2
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, android.graphics.BitmapFactory.Options().apply { inSampleSize = s })?.asImageBitmap()?.also { logos.put(src, it) }
        } catch (_: Exception) { null }
    }
}
