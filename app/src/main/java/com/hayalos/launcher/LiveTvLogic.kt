package com.hayalos.launcher

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * Canlı TV oynatıcısının saf (Compose / ExoPlayer içermeyen) mantığı: bölüm sekmeleri, kategori çipleri,
 * rehber (EPG) satırı, istatistik metinleri. Hepsi gerçek kanal / program / oynatıcı verisinden üretilir; birim testlenir.
 */

/** Alt paneldeki bölüm sekmeleri: TV | DİZİ | FİLM | RADYO. */
enum class ChKind(val title: String) { TV("TV"), SERIES("DİZİ"), MOVIE("FİLM"), RADIO("RADYO") }

private val RADIO_RX = Regex("radyo|radio|\\bfm\\b", RegexOption.IGNORE_CASE)
private val SERIES_GRP_RX = Regex("dizi|series|serie", RegexOption.IGNORE_CASE)
private val MOVIE_GRP_RX = Regex("film|movie|cinema|sinema|\\bvod\\b", RegexOption.IGNORE_CASE)
private val EPISODE_RX = Regex("\\bs\\d{1,2}\\s?e\\d{1,3}\\b", RegexOption.IGNORE_CASE)
private val FILE_RX = Regex("\\.(mp4|mkv|avi|mov|m4v)(\\?|$)", RegexOption.IGNORE_CASE)

private fun urlPath(u: String): String = u.substringBefore('?').lowercase()

/** Yalnızca ses yayını (radyo) mu: grup ya da ad "radyo / radio / FM" içerir. */
fun isRadio(c: Channel): Boolean = RADIO_RX.containsMatchIn(c.group) || RADIO_RX.containsMatchIn(c.name)

/** Xtream tarzı /movie/ ve /series/ adresleri ya da video dosyası uzantısı: canlı değil, kayıtlı içerik. */
fun isVodUrl(c: Channel): Boolean {
    val p = urlPath(c.url)
    return p.contains("/movie/") || p.contains("/series/") || FILE_RX.containsMatchIn(c.url)
}

/**
 * Kanal bu sekmede görünür mü?
 * TV: radyo ve kayıtlı içerik hariç her şey (Film / Dizi gruplu canlı kanallar dahil, görseldeki gibi).
 * DİZİ / FİLM: adresi, grubu ya da adı o türü gösterenler. RADYO: ses yayınları.
 */
fun inMode(c: Channel, mode: ChKind): Boolean = when (mode) {
    ChKind.RADIO -> isRadio(c)
    ChKind.TV -> !isRadio(c) && !isVodUrl(c)
    ChKind.SERIES -> !isRadio(c) && (urlPath(c.url).contains("/series/") || SERIES_GRP_RX.containsMatchIn(c.group) || EPISODE_RX.containsMatchIn(c.name))
    ChKind.MOVIE -> !isRadio(c) && (urlPath(c.url).contains("/movie/") || MOVIE_GRP_RX.containsMatchIn(c.group))
}

/** Kanal ilk olarak hangi sekmede açılmalı. */
fun kindOf(c: Channel): ChKind = when {
    isRadio(c) -> ChKind.RADIO
    inMode(c, ChKind.SERIES) && isVodUrl(c) -> ChKind.SERIES
    inMode(c, ChKind.MOVIE) && isVodUrl(c) -> ChKind.MOVIE
    else -> ChKind.TV
}

const val CAT_ALL = "*all"
const val CAT_FAV_TV = "*favtv"
const val CAT_FAV_RADIO = "*favradio"

/** Kategori çipi: count -1 ise sayı gösterilmez (Favori TV / Favori Radyo). */
data class CatChip(val key: String, val label: String, val count: Int)

/** Çip satırı: Tümü, Favori TV, Favori Radyo, ardından seçili sekmedeki gerçek gruplar (çok olandan aza). */
fun playerChips(all: List<Channel>, mode: ChKind): List<CatChip> {
    val m = all.filter { inMode(it, mode) }
    val groups = m.groupingBy { it.group.trim().ifBlank { "Diğer" } }.eachCount().toList()
        .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.lowercase() })
    return listOf(CatChip(CAT_ALL, "Tümü", m.size), CatChip(CAT_FAV_TV, "Favori TV", -1), CatChip(CAT_FAV_RADIO, "Favori Radyo", -1)) +
        groups.map { CatChip(it.first, it.first, it.second) }
}

/** Seçili sekme + çipe göre kanal listesi. */
fun playerList(all: List<Channel>, mode: ChKind, cat: String, favs: Set<String>): List<Channel> = when (cat) {
    CAT_FAV_TV -> all.filter { it.url in favs && !isRadio(it) }
    CAT_FAV_RADIO -> all.filter { it.url in favs && isRadio(it) }
    CAT_ALL -> all.filter { inMode(it, mode) }
    else -> all.filter { inMode(it, mode) && it.group.trim().ifBlank { "Diğer" } == cat }
}

/** Kanal listesi sayfasındaki seçili grup, oynatıcıda hangi çipe karşılık gelir. */
fun initialCat(pageGroup: String, start: Channel): String = when {
    pageGroup == "*fav" -> if (isRadio(start)) CAT_FAV_RADIO else CAT_FAV_TV
    pageGroup == "*all" || pageGroup == "*recent" || pageGroup.isBlank() -> CAT_ALL
    else -> pageGroup
}

/** Kanal numarası: tüm (görünür) listedeki 1 tabanlı sıra. */
fun channelNumber(all: List<Channel>, c: Channel): Int = all.indexOfFirst { it.url == c.url } + 1

/** Kartın alt satırı: canlı yayınlarda "7 CANLI", kayıtlı içerikte "7 VOD". */
fun cardSub(num: Int, c: Channel): String = if (isVodUrl(c)) "$num VOD" else "$num CANLI"

/** Şu andan sonra başlayan en fazla n program (şu anki hariç). */
fun upcoming(list: List<Programme>?, now: Long, n: Int): List<Programme> {
    if (list.isNullOrEmpty()) return emptyList()
    val cur = list.firstOrNull { now >= it.start && now < it.stop }
    val from = cur?.stop ?: now
    return list.filter { it.start >= from }.take(n)
}

/** Programın ilerleme oranı (0..1). */
fun progressOf(p: Programme, now: Long): Float = if (p.stop <= p.start) 0f else ((now - p.start).toFloat() / (p.stop - p.start)).coerceIn(0f, 1f)

/** "733 KB/s" ya da "1.4 MB/s"; veri yoksa boş. Girdi bit/sn. */
fun rateLabel(bitsPerSec: Long): String {
    if (bitsPerSec <= 0) return ""
    val kb = bitsPerSec / 8.0 / 1000.0
    return if (kb >= 1000) String.format(Locale.US, "%.1f MB/s", kb / 1000.0) else "${kb.roundToInt()} KB/s"
}

/** Sağ üst istatistik satırı: yalnızca elde olan değerler. */
fun statsLine(bitsPerSec: Long, height: Int, fps: Float): String =
    listOfNotNull(
        rateLabel(bitsPerSec).ifBlank { null },
        if (height > 0) "${height}p" else null,
        if (fps > 0f) "${fps.roundToInt()} FPS" else null
    ).joinToString(" · ")

/** Görüntü oranı etiketi (16:9, 4:3…); boyut bilinmiyorsa boş. */
fun aspectLabel(w: Int, h: Int, pixelRatio: Float = 1f): String {
    if (w <= 0 || h <= 0) return ""
    val r = w * (if (pixelRatio > 0f) pixelRatio else 1f) / h
    val known = listOf(1f to "1:1", 4f / 3f to "4:3", 1.6f to "16:10", 16f / 9f to "16:9", 1.85f to "1.85:1", 21f / 9f to "21:9", 2.39f to "2.39:1")
    val best = known.minByOrNull { abs(it.first - r) }!!
    return if (abs(best.first - r) < 0.03f) best.second else String.format(Locale.US, "%.2f:1", r)
}

/** Kalite rozeti: 4K / HD / SD; çözünürlük bilinmiyorsa boş. */
fun qualityBadge(height: Int): String = when {
    height >= 2000 -> "4K"
    height >= 720 -> "HD"
    height > 0 -> "SD"
    else -> ""
}

val speedOptions = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
fun nextSpeed(cur: Float): Float = speedOptions[(speedOptions.indexOfFirst { abs(it - cur) < 0.01f } + 1) % speedOptions.size]
fun speedLabel(s: Float): String = if (abs(s * 10 - (s * 10).roundToInt()) < 0.01f) String.format(Locale.US, "%.1fx", s) else String.format(Locale.US, "%.2fx", s)

/** Ses seviyesi adımı (0..1, 0.1'lik). */
fun stepVolume(v: Float, dir: Int): Float = ((v * 10).roundToInt() + dir).coerceIn(0, 10) / 10f

/** Grup adından çip tonu: renk/simge seçimi (0 = nötr). */
fun groupTone(g: String): Int {
    val s = g.lowercase(Locale.forLanguageTag("tr"))
    return when {
        Regex("ulusal|national|genel").containsMatchIn(s) -> 1
        Regex("haber|news").containsMatchIn(s) -> 2
        Regex("spor|sport").containsMatchIn(s) -> 3
        Regex("film|sinema|movie|cinema").containsMatchIn(s) -> 4
        Regex("dizi|series|serie").containsMatchIn(s) -> 5
        Regex("belgesel|document|nature|doğa").containsMatchIn(s) -> 6
        Regex("müzik|muzik|music|klip").containsMatchIn(s) -> 7
        Regex("çocuk|cocuk|kids|çizgi|cartoon").containsMatchIn(s) -> 8
        else -> 0
    }
}

/** Ekran ölçeği: tasarım 1344×756 birimdir (görselle 1:1); TV, kutu ve telefona ölçeklenir. */
const val LIVE_W = 1344f
const val LIVE_H = 756f
fun liveScale(wDp: Float, hDp: Float): Float = minOf(hDp / LIVE_H, wDp / LIVE_W).coerceIn(0.3f, 5f)
