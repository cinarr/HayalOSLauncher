package com.hayalos.launcher

import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ───────────────────────── Haber (RSS) ─────────────────────────
data class NewsItem(val title: String, val link: String, val source: String, val time: String)

/** Hazır HTTPS RSS kaynakları. */
val NewsSources: List<Pair<String, String>> = listOf(
    "BBC Türkçe" to "https://feeds.bbci.co.uk/turkce/rss.xml",
    "DW Türkçe" to "https://rss.dw.com/xml/rss-tur-all",
    "TRT Haber" to "https://www.trthaber.com/manset.rss",
    "NTV" to "https://www.ntv.com.tr/son-dakika.rss",
    "BBC Spor (futbol)" to "https://feeds.bbci.co.uk/sport/football/rss.xml"
)

private fun httpsGet(url: String, ua: String = "HayalOS/5 (Android TV)"): String? {
    if (!url.startsWith("https://")) return null
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000; readTimeout = 8000
            setRequestProperty("User-Agent", ua); setRequestProperty("Accept", "application/rss+xml, application/xml, application/json, */*")
        }
        if (conn.responseCode != 200) null else conn.inputStream.bufferedReader().use { it.readText() }
    } catch (_: Exception) { null } finally { conn?.disconnect() }
}

/** RSS 2.0 akışını okur; yalnızca başlık, bağlantı ve tarih alınır. Hata olursa null döner. */
fun fetchRss(name: String, url: String, limit: Int = 12): List<NewsItem>? {
    val body = httpsGet(url) ?: return null
    return try {
        val p = XmlPullParserFactory.newInstance().newPullParser()
        p.setInput(body.reader())
        val out = ArrayList<NewsItem>()
        var inItem = false; var title = ""; var link = ""; var date = ""
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT && out.size < limit) {
            when (ev) {
                XmlPullParser.START_TAG -> when (p.name.lowercase()) {
                    "item", "entry" -> { inItem = true; title = ""; link = ""; date = "" }
                    "title" -> if (inItem) title = p.nextText().trim()
                    "link" -> if (inItem) {
                        val href = p.getAttributeValue(null, "href")
                        link = if (!href.isNullOrBlank()) href else p.nextText().trim()
                    }
                    "pubdate", "published", "updated" -> if (inItem) date = p.nextText().trim()
                }
                XmlPullParser.END_TAG -> if (p.name.lowercase() == "item" || p.name.lowercase() == "entry") {
                    inItem = false
                    if (title.isNotBlank() && link.startsWith("http")) out += NewsItem(title, link, name, relTime(date))
                }
            }
            ev = p.next()
        }
        if (out.isEmpty()) null else out
    } catch (_: Exception) { null }
}

private fun relTime(d: String): String {
    if (d.isBlank()) return ""
    val fmts = listOf("EEE, dd MMM yyyy HH:mm:ss Z", "EEE, dd MMM yyyy HH:mm:ss zzz", "yyyy-MM-dd'T'HH:mm:ssXXX")
    for (f in fmts) {
        try {
            val t = SimpleDateFormat(f, Locale.US).parse(d)?.time ?: continue
            return agoText(t)
        } catch (_: Exception) {}
    }
    return ""
}

fun agoText(t: Long): String {
    val m = (System.currentTimeMillis() - t) / 60_000
    return when {
        m < 1 -> "az önce"
        m < 60 -> "$m dk önce"
        m < 1440 -> "${m / 60} sa önce"
        else -> "${m / 1440} gün önce"
    }
}

// ───────────────────────── Döviz ─────────────────────────
data class FxRate(val code: String, val rate: Double, val prev: Double?, val date: String)

private fun fxOne(code: String): FxRate? {
    val latest = httpsGet("https://api.frankfurter.app/latest?from=$code&to=TRY") ?: return null
    return try {
        val j = JSONObject(latest)
        val date = j.getString("date")
        val rate = j.getJSONObject("rates").getDouble("TRY")
        val cal = Calendar.getInstance().apply {
            time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: return null
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val pd = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        val prev = httpsGet("https://api.frankfurter.app/$pd?from=$code&to=TRY")
            ?.let { try { JSONObject(it).getJSONObject("rates").getDouble("TRY") } catch (_: Exception) { null } }
        FxRate(code, rate, prev, date)
    } catch (_: Exception) { null }
}

/** Avrupa Merkez Bankası referans kurları (Frankfurter). En az bir kur alınamazsa null. */
fun fetchFx(): List<FxRate>? {
    val l = listOf("USD", "EUR", "GBP").mapNotNull { fxOne(it) }
    return if (l.isEmpty()) null else l
}

// ───────────────────────── Maç sonuçları (TheSportsDB, canlı değil) ─────────────────────────
data class MatchItem(val home: String, val away: String, val hs: String, val aws: String, val date: String)

val SportsLeagues: List<Pair<String, Int>> = listOf("Süper Lig" to 4339, "Premier Lig" to 4328, "La Liga" to 4335, "Şampiyonlar Ligi" to 4480)

/** TheSportsDB'nin herkese açık ücretsiz anahtarıyla son oynanan maçlar. Canlı skor değildir; ücretsiz planda gecikmeli olabilir. */
fun fetchMatches(leagueId: Int): List<MatchItem>? {
    val body = httpsGet("https://www.thesportsdb.com/api/v1/json/123/eventspastleague.php?id=$leagueId") ?: return null
    return try {
        val arr = JSONObject(body).optJSONArray("events") ?: return null
        val out = ArrayList<MatchItem>()
        for (i in 0 until arr.length()) {
            val e = arr.getJSONObject(i)
            val hs = e.optString("intHomeScore", ""); val aws = e.optString("intAwayScore", "")
            if (hs.isBlank() || hs == "null" || aws.isBlank() || aws == "null") continue
            out += MatchItem(e.optString("strHomeTeam"), e.optString("strAwayTeam"), hs, aws, e.optString("dateEvent"))
        }
        if (out.isEmpty()) null else out.takeLast(8).reversed()
    } catch (_: Exception) { null }
}
