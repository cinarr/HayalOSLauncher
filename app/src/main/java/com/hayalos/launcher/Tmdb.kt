package com.hayalos.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** TMDB'den gelen bir film/dizi: bulunduğu yayın platformu (kurulu uygulama) ile birlikte. */
data class TmItem(val id: Int, val type: String, val title: String, val poster: String, val year: String, val rating: String, val genre: String, val provider: String, val pkg: String)

/** Ad karşılaştırması için: küçük harf, "+" ve "plus" atılır, yalnızca harf/rakam kalır. */
fun normProvider(s: String): String = s.lowercase().replace("+", "").replace(" plus", "").replace(Regex("[^a-z0-9ğüşıöç]"), "")

/** Uygulama adına karşılık gelen TMDB yayın platformu kimliği; yoksa null. Kısa adlar (≤3) yalnızca tam eşleşirse. */
fun matchProvider(label: String, providers: Map<String, Int>): Int? {
    val a = normProvider(label); if (a.length < 3) return null
    var best: Pair<Int, Int>? = null
    for ((name, id) in providers) {
        val b = normProvider(name); if (b.length < 3) continue
        val ok = a == b || (b.length >= 4 && a.length >= 4 && (a.contains(b) || b.contains(a)))
        if (ok) { val score = minOf(a.length, b.length); if (best == null || score > best.first) best = score to id }
    }
    return best?.second
}

/** discover yanıtını ayrıştırır; afişsiz ya da adsız kayıtlar atlanır. */
fun parseTmdb(json: String, type: String, genres: Map<Int, String>, provider: String, pkg: String): List<TmItem> = try {
    val arr = JSONObject(json).getJSONArray("results")
    (0 until arr.length()).mapNotNull { i ->
        val o = arr.getJSONObject(i)
        val title = o.optString(if (type == "movie") "title" else "name"); val poster = o.optString("poster_path")
        if (title.isBlank() || !poster.startsWith("/")) null else {
            val date = o.optString(if (type == "movie") "release_date" else "first_air_date")
            val r = o.optDouble("vote_average", 0.0)
            val g = o.optJSONArray("genre_ids")?.let { a -> if (a.length() > 0) genres[a.optInt(0)] else null }.orEmpty()
            TmItem(o.optInt("id"), type, title, "https://image.tmdb.org/t/p/w342" + poster, date.take(4), if (r > 0) String.format(java.util.Locale.US, "%.1f", r) else "", g, provider, pkg)
        }
    }
} catch (_: Exception) { emptyList() }

/** Film/dizi türü adları: {id: ad}. */
fun parseGenres(json: String): Map<Int, String> = try {
    val a = JSONObject(json).getJSONArray("genres"); (0 until a.length()).associate { a.getJSONObject(it).getInt("id") to a.getJSONObject(it).getString("name") }
} catch (_: Exception) { emptyMap() }

/**
 * Yayın platformuna göre afişli film/dizi listesi (TMDB). Kullanıcının kendi ücretsiz API anahtarıyla çalışır; anahtar yoksa hiçbir istek gitmez.
 * Bu ürün TMDB API'sini kullanır ancak TMDB tarafından onaylanmamış ya da sertifikalandırılmamıştır.
 */
object Tmdb {
    var movies by mutableStateOf<List<TmItem>>(emptyList())
    var series by mutableStateOf<List<TmItem>>(emptyList())
    var error by mutableStateOf("")
    private var sig = ""
    private var at = 0L
    @Volatile private var busy = false

    private fun get(url: String): String {
        val c = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 6000; readTimeout = 10000 }
        if (c.responseCode == 401) throw IllegalStateException("401")
        return c.inputStream.use { it.readBytes().decodeToString() }
    }

    fun refresh(key: String, apps: List<TvApp>, now: Long) {
        val k = key.trim()
        if (k.isEmpty()) { if (movies.isNotEmpty() || series.isNotEmpty() || error.isNotEmpty()) { movies = emptyList(); series = emptyList(); error = ""; sig = "" }; return }
        val s = k + "|" + apps.joinToString(",") { it.pkg }
        if (busy || (s == sig && now - at < 6 * 3_600_000L)) return
        busy = true
        Thread {
            try {
                val base = "https://api.themoviedb.org/3/"
                val q = "api_key=" + java.net.URLEncoder.encode(k, "UTF-8")
                val provs = JSONObject(get(base + "watch/providers/movie?watch_region=TR&language=tr-TR&" + q)).getJSONArray("results")
                val pmap = (0 until provs.length()).associate { provs.getJSONObject(it).getString("provider_name") to provs.getJSONObject(it).getInt("provider_id") }
                val gm = parseGenres(get(base + "genre/movie/list?language=tr-TR&" + q)); val gt = parseGenres(get(base + "genre/tv/list?language=tr-TR&" + q))
                val m = ArrayList<TmItem>(); val t = ArrayList<TmItem>()
                for (a in apps) {
                    val id = matchProvider(a.label, pmap) ?: continue
                    val common = "&language=tr-TR&watch_region=TR&with_watch_providers=$id&sort_by=popularity.desc&" + q
                    m += parseTmdb(get(base + "discover/movie?with_watch_monetization_types=flatrate$common"), "movie", gm, a.label, a.pkg).take(20)
                    t += parseTmdb(get(base + "discover/tv?with_watch_monetization_types=flatrate$common"), "tv", gt, a.label, a.pkg).take(20)
                }
                movies = m; series = t; error = if (pmap.isEmpty() || (m.isEmpty() && t.isEmpty())) "Eşleşen platform ya da içerik bulunamadı" else ""
                sig = s; at = now
            } catch (e: Exception) {
                error = if (e.message == "401") "TMDB API anahtarı geçersiz" else "TMDB'ye ulaşılamadı"
            } finally { busy = false }
        }.start()
    }
}
