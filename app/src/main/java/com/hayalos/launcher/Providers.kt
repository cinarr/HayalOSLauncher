package com.hayalos.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val VOD_RE = Regex(
    "netflix|prime ?video|amazon|disney|hulu|exxen|blu ?tv|tabii|gain|\\btod\\b|hbo|\\bmax\\b|apple ?tv|puhu|mubi|stremio|nuvio|inat|cloud ?stream|claud|beles|youtube|plex|jellyfin|kodi|mx player|trt ?izle|tv ?heryerde|heryerde",
    RegexOption.IGNORE_CASE
)
private val LIVE_RE = Regex(
    "tv ?heryerde|heryerde|beles|inat|iptv|canl[ıi] ?tv|smarters|tivimate|televizo|ott ?nav|trt|bein|tabii|exxen|blu ?tv|puhu|kablo|\\btod\\b|youtube",
    RegexOption.IGNORE_CASE
)

/** Film/dizi sağlayıcısı olabilecek uygulama mı (ad ya da paket adına göre). */
fun isVodApp(label: String, pkg: String): Boolean = VOD_RE.containsMatchIn(label) || VOD_RE.containsMatchIn(pkg)

/** Canlı TV kanalı sunabilecek uygulama mı. */
fun isLiveApp(label: String, pkg: String): Boolean = LIVE_RE.containsMatchIn(label) || LIVE_RE.containsMatchIn(pkg)

/** Yüklü uygulamalardan film/dizi ve canlı TV sağlayıcıları (HayalOS kendisi hariç), ada göre sıralı. */
fun providerApps(apps: List<TvApp>, selfPkg: String): Pair<List<TvApp>, List<TvApp>> {
    val a = apps.filter { it.pkg != selfPkg }
    return a.filter { isVodApp(it.label, it.pkg) }.sortedBy { it.label.lowercase() } to a.filter { isLiveApp(it.label, it.pkg) }.sortedBy { it.label.lowercase() }
}

/** Çevrimiçi öneri öğesi (Cinemeta kataloğu). */
data class CmItem(val id: String, val type: String, val name: String, val poster: String, val year: String, val rating: String, val genre: String)

/** Cinemeta katalog yanıtını ayrıştırır; bozuk ya da afişsiz kayıtlar atlanır. */
fun parseCinemeta(json: String, type: String): List<CmItem> = try {
    val arr = JSONObject(json).getJSONArray("metas")
    (0 until arr.length()).mapNotNull { i ->
        val o = arr.getJSONObject(i)
        val id = o.optString("id"); val name = o.optString("name"); val poster = o.optString("poster")
        if (id.isBlank() || name.isBlank() || !poster.startsWith("https://")) null
        else CmItem(id, type, name, poster, o.optString("releaseInfo").take(4), o.optString("imdbRating"), o.optJSONArray("genres")?.optString(0).orEmpty())
    }
} catch (_: Exception) { emptyList() }

/** Çevrimiçi film/dizi önerileri: yalnızca kullanıcı açarsa, Stremio'nun herkese açık Cinemeta kataloğundan (kişisel veri gitmez). */
object Cinemeta {
    var movies by mutableStateOf<List<CmItem>>(emptyList())
    var series by mutableStateOf<List<CmItem>>(emptyList())
    private var at = 0L
    @Volatile private var busy = false
    fun refresh(now: Long) {
        if (busy || (movies.isNotEmpty() && now - at < 6 * 3_600_000L)) return
        busy = true
        Thread {
            try {
                fun get(t: String): String {
                    val c = (URL("https://v3-cinemeta.strem.io/catalog/$t/top.json").openConnection() as HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 10000 }
                    return c.inputStream.use { it.readBytes().decodeToString() }
                }
                val m = parseCinemeta(get("movie"), "movie"); val s = parseCinemeta(get("series"), "series")
                if (m.isNotEmpty()) { movies = m.take(40); series = s.take(40); at = now }
            } catch (_: Exception) {} finally { busy = false }
        }.start()
    }
}
