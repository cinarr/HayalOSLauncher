package com.hayalos.launcher

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.text.format.Formatter
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.Locale

enum class Kind(val label: String) { VIDEO("Sinema"), GAME("Oyun"), MUSIC("Müzik"), TOOLS("Araç") }

data class TvApp(val label: String, val pkg: String, val icon: ImageBitmap, val kind: Kind, val system: Boolean = false, val installed: Long = 0L)

data class Stats(
    val ramPct: Int = 0, val ramText: String = "…",
    val storagePct: Int = 0, val storageText: String = "…",
    val net: String = "…", val netOn: Boolean = false
)

/** Kalıcı kullanıcı ayarları. Her ayar gerçekten arayüzü etkiler. */
class Cfg(private val p: SharedPreferences) {
    val palette = mutableIntStateOf(p.getInt("palette", 0))
    val bg = mutableIntStateOf(p.getInt("bg", 0))
    val orbitCount = mutableIntStateOf(p.getInt("orbitCount", 1))
    val curve = mutableIntStateOf(p.getInt("curve", 1))
    val iconSize = mutableIntStateOf(p.getInt("iconSize", 1))
    val sort = mutableIntStateOf(p.getInt("sort", 0))
    val sceneColors = mutableStateOf(p.getBoolean("sceneColors", true))
    val anim = mutableStateOf(p.getBoolean("anim", true))
    val boot = mutableStateOf(p.getBoolean("boot", true))
    val clock24 = mutableStateOf(p.getBoolean("clock24", true))
    val tmdbKey = mutableStateOf(p.getString("tmdbKey", "") ?: "")
    fun saveTmdbKey(v: String) { val k = v.trim().take(64); tmdbKey.value = k; p.edit().putString("tmdbKey", k).apply() }
    val onlineRec = mutableStateOf(p.getBoolean("onlineRec", false))
    val tvResume = mutableStateOf(p.getBoolean("tvResume", false))
    val showFx = mutableStateOf(p.getBoolean("showFx", false))
    val showGold = mutableStateOf(p.getBoolean("showGold", false))
    val orbitMood = mutableIntStateOf(p.getInt("orbitMood", 0))
    val orbitEn = mutableStateOf(p.getBoolean("orbitEn", true))
    val landLock = mutableStateOf(p.getBoolean("landLock", false))
    val keepOn = mutableStateOf(p.getBoolean("keepOn", false))
    val clockSize = mutableIntStateOf(p.getInt("clockSize", 1))
    val dateFmt = mutableIntStateOf(p.getInt("dateFmt", 0))
    val labelMode = mutableIntStateOf(p.getInt("labelMode", 0))
    val animSpeed = mutableIntStateOf(p.getInt("animSpeed", 1))
    val focusRing = mutableIntStateOf(p.getInt("focusRing", 0))
    val clockSec = mutableStateOf(p.getBoolean("clockSec", false))
    val userName = mutableStateOf(p.getString("userName", "") ?: "")
    fun saveName(v: String) { val n = cleanName(v); userName.value = n; p.edit().putString("userName", n).apply() }
    val showDate = mutableStateOf(p.getBoolean("showDate", true))
    val showStats = mutableStateOf(p.getBoolean("showStats", true))
    val favFirst = mutableStateOf(p.getBoolean("favFirst", true))
    init {
        // v6.0: tema = ana ekran stili (5) × renk teması (5). Eski tek dizin, yeni birleşime çevrilir.
        if (!p.contains("themeMig3")) {
            val old = when {
                p.contains("themeMig2") -> listOf("gtv", "tizen", "webos", "tvos", "firetv", "cosmic", "aurora", "ocean")
                p.contains("themeMig") -> listOf("gtv", "tizen", "webos", "tvos", "firetv", "cosmic", "obsidian", "cyber", "aurora", "ocean", "crimson")
                else -> listOf("cosmic", "obsidian", "cyber", "quantum", "nebula", "aurora", "sunset", "ocean", "crimson", "sakura", "tvos", "graphite")
            }
            val map = mapOf("gtv" to (0 to 0), "tizen" to (1 to 0), "webos" to (2 to 0), "tvos" to (3 to 0), "firetv" to (4 to 0), "cosmic" to (1 to 0), "aurora" to (0 to 1),
                "ocean" to (2 to 2), "obsidian" to (3 to 3), "cyber" to (2 to 0), "crimson" to (4 to 4), "quantum" to (3 to 0), "nebula" to (0 to 0), "sunset" to (4 to 4),
                "sakura" to (2 to 4), "graphite" to (1 to 3))
            val (l, c) = map[old.getOrNull(p.getInt("theme", 0)) ?: "cosmic"] ?: (0 to 0)
            p.edit().putInt("theme", l * 5 + c).putBoolean("themeMig3", true).apply()
        }
        // v8.11: renk teması 5 → 8; kayıtlı tema dizini yeni düzene taşınır.
        if (!p.contains("themeMig4")) {
            p.edit().putInt("theme", migrateThemeIndex(p.getInt("theme", 0), 5, PALETTE_COUNT)).putBoolean("themeMig4", true).apply()
        }
        // v8.30: ana ekran varsayılanı VİTRİN PRO (referans arayüz). Bir kez uygulanır, renk teması korunur; Ayarlar → Görünüm'den istenen stile dönülebilir.
        if (!p.contains("themeMig5")) {
            p.edit().putInt("theme", hubThemeIndex(p.getInt("theme", 0))).putBoolean("themeMig5", true).apply()
        }
        // v8.33: ana ekran varsayılanı ORBIT (ikinci referans arayüz). Bir kez uygulanır, renk teması korunur; VİTRİN PRO ve diğer stiller Ayarlar → Görünüm'den seçilir.
        if (!p.contains("themeMig6")) {
            p.edit().putInt("theme", layoutThemeIndex("orbit", p.getInt("theme", 0))).putBoolean("themeMig6", true).apply()
        }
    }

    val theme = mutableIntStateOf(p.getInt("theme", 0))
    val city = mutableIntStateOf(p.getInt("city", 0))
    val glass = mutableIntStateOf(p.getInt("glass", 1))
    val focusGrow = mutableIntStateOf(p.getInt("focusGrow", 1))
    val bigText = mutableStateOf(p.getBoolean("bigText", false))
    val fontLvl = mutableIntStateOf(p.getInt("fontLvl", 1))
    val dimLvl = mutableIntStateOf(p.getInt("dimLvl", 0))
    val uiScale = mutableIntStateOf(p.getInt("uiScale", 1))
    val keyHints = mutableStateOf(p.getBoolean("keyHints", false))
    val autoNight = mutableStateOf(p.getBoolean("autoNight", false))
    val cornerLvl = mutableIntStateOf(p.getInt("cornerLvl", 1))
    val heroSec = mutableIntStateOf(p.getInt("heroSec", 2))
    val cinemaSide = mutableStateOf(p.getBoolean("cinemaSide", true))
    val appCardSz = mutableIntStateOf(p.getInt("appCardSz", 1))
    val wClock = mutableStateOf(p.getBoolean("wClock", true))
    val wWeather = mutableStateOf(p.getBoolean("wWeather", true))
    val wPrayer = mutableStateOf(p.getBoolean("wPrayer", true))
    val wSystem = mutableStateOf(p.getBoolean("wSystem", true))
    val wMedia = mutableStateOf(p.getBoolean("wMedia", true))
    val wRecent = mutableStateOf(p.getBoolean("wRecent", true))
    val wFav = mutableStateOf(p.getBoolean("wFav", true))
    val wQuick = mutableStateOf(p.getBoolean("wQuick", true))
    val wDock = mutableStateOf(p.getBoolean("wDock", true))
    val wAnalog = mutableStateOf(p.getBoolean("wAnalog", true))
    val wCalendar = mutableStateOf(p.getBoolean("wCalendar", true))
    val wWorld = mutableStateOf(p.getBoolean("wWorld", true))
    val wNote = mutableStateOf(p.getBoolean("wNote", true))
    val wTimer = mutableStateOf(p.getBoolean("wTimer", true))
    val wNews = mutableStateOf(p.getBoolean("wNews", true))
    val wFx = mutableStateOf(p.getBoolean("wFx", true))
    val wContinue = mutableStateOf(p.getBoolean("wContinue", true))
    val wContent = mutableStateOf(p.getBoolean("wContent", true))
    val newsSrc = mutableIntStateOf(p.getInt("newsSrc", 0))        // NewsSources indeksi
    val safe = mutableIntStateOf(p.getInt("safe", 0))              // TV güvenli alanı: 0 kapalı, 1 küçük, 2 TV, 3 geniş
    val dockStyleO = mutableIntStateOf(p.getInt("dockStyleO", 0))  // 0 tema, 1 cam hap, 2 yüzen, 3 minimal, 4 klasik, 5 keskin
    val dockGlow = mutableStateOf(p.getBoolean("dockGlow", false))
    val iconStyle = mutableIntStateOf(p.getInt("iconStyle", 0))
    val iconFx = mutableIntStateOf(p.getInt("iconFx", 0))
    val iconBg = mutableIntStateOf(p.getInt("iconBg", 0))
    val iconScale = mutableIntStateOf(p.getInt("iconScale", 1))
    val wpOn = mutableStateOf(p.getBoolean("wpOn", true))
    val wpDim = mutableIntStateOf(p.getInt("wpDim", 1))
    val wpBlur = mutableStateOf(p.getBoolean("wpBlur", false))
    val wpFit = mutableStateOf(p.getBoolean("wpFit", false))
    val audioProfile = mutableIntStateOf(p.getInt("audioProfile", -1))
    val userVol = mutableIntStateOf(p.getInt("userVol", -1))
    val bootSound = mutableStateOf(p.getBoolean("bootSound", false))
    val wFrame = mutableStateOf(p.getBoolean("wFrame", true))
    val frameSec = mutableIntStateOf(p.getInt("frameSec", 1))
    val customRss = mutableStateOf(p.getString("customRss", "") ?: "")
    val wVideo = mutableStateOf(p.getBoolean("wVideo", false))
    val wSports = mutableStateOf(p.getBoolean("wSports", true))
    val sportsLeague = mutableIntStateOf(p.getInt("sportsLeague", 0))
    val wpPerTheme = mutableStateOf(p.getBoolean("wpPerTheme", false))
    val autoUpdate = mutableStateOf(p.getBoolean("autoUpdate", true))
    val wpDaily = mutableStateOf(p.getBoolean("wpDaily", false))
    var wpDailyDay: Long
        get() = p.getLong("wpDailyDay", -1L)
        set(v) { p.edit().putLong("wpDailyDay", v).apply() }
    var updSeen: String
        get() = p.getString("updSeen", "") ?: ""
        set(v) { p.edit().putString("updSeen", v).apply() }
    val focusGlow = mutableStateOf(p.getBoolean("focusGlow", true))
    val wxScene = mutableStateOf(p.getBoolean("wxScene", false))
    val themeMem = mutableStateOf(p.getBoolean("themeMem", true))
    val wpBlurLvl = mutableIntStateOf(p.getInt("wpBlurLvl", if (p.getBoolean("wpBlur", false)) 2 else 0))
    val frameStyle = mutableIntStateOf(p.getInt("frameStyle", 0))
    val frameMat = mutableIntStateOf(p.getInt("frameMat", 0))
    val note = mutableStateOf(p.getString("note", "") ?: "")
    // Dock
    val dockRows = mutableIntStateOf(p.getInt("dockRows", 0))      // 0 = tek sıra, 1 = çift sıra
    val dockSize = mutableIntStateOf(p.getInt("dockSize", 1))      // 0 küçük, 1 orta, 2 büyük
    val dockIcon = mutableIntStateOf(p.getInt("dockIcon", 0))      // 0 tema, 1 daire, 2 yuvarlak kare, 3 kare
    val dockBg = mutableIntStateOf(p.getInt("dockBg", 0))          // 0 tema, 1 şeffaf, 2 koyu
    val dockLabels = mutableStateOf(p.getBoolean("dockLabels", false))
    // Performans: 0 normal, 1 tasarruf
    val perf = mutableIntStateOf(p.getInt("perf", 0))

    fun saveRss(t: String) { customRss.value = t; p.edit().putString("customRss", t).apply() }
    /** LeTa "senaryo" mantığı: her tema kendi simge biçimini, arka planını, boyutunu, odak hareketini ve dock stilini hatırlar. */
    fun saveThemeMem(id: String) {
        p.edit().putInt("tm_${id}_iconStyle", iconStyle.intValue).putInt("tm_${id}_iconBg", iconBg.intValue).putInt("tm_${id}_iconScale", iconScale.intValue)
            .putInt("tm_${id}_focusGrow", focusGrow.intValue).putInt("tm_${id}_glass", glass.intValue).putInt("tm_${id}_dockStyleO", dockStyleO.intValue).apply()
    }
    fun loadThemeMem(id: String) {
        if (!p.contains("tm_${id}_iconStyle")) return
        iconStyle.intValue = p.getInt("tm_${id}_iconStyle", iconStyle.intValue); iconBg.intValue = p.getInt("tm_${id}_iconBg", iconBg.intValue)
        iconScale.intValue = p.getInt("tm_${id}_iconScale", iconScale.intValue); focusGrow.intValue = p.getInt("tm_${id}_focusGrow", focusGrow.intValue)
        glass.intValue = p.getInt("tm_${id}_glass", glass.intValue); dockStyleO.intValue = p.getInt("tm_${id}_dockStyleO", dockStyleO.intValue)
    }
    fun saveNote(t: String) { note.value = t; p.edit().putString("note", t).apply() }
    fun setInt(key: String, s: MutableIntState, v: Int) { s.intValue = v; p.edit().putInt(key, v).apply() }
    fun setBool(key: String, s: MutableState<Boolean>, v: Boolean) { s.value = v; p.edit().putBoolean(key, v).apply() }

    private fun themeIdx(id: String) = Themes.indexOfFirst { it.layout == id }.coerceAtLeast(0)
    fun nextPalette() { val n = PALETTE_COUNT; val t = theme.intValue; setInt("theme", theme, (t / n) * n + (t % n + 1) % n) }
    fun nextLayout() { val n = PALETTE_COUNT; val t = theme.intValue; setInt("theme", theme, ((t / n + 1) % LayoutStyles.size) * n + t % n) }

    /** Akıllı sahne: tema, animasyon ve widget görünürlüğünü birlikte ayarlar. */
    fun applyPreset(id: String) {
        val all = listOf("wClock" to wClock, "wWeather" to wWeather, "wPrayer" to wPrayer, "wSystem" to wSystem, "wMedia" to wMedia,
            "wRecent" to wRecent, "wFav" to wFav, "wQuick" to wQuick, "wDock" to wDock, "wAnalog" to wAnalog,
            "wCalendar" to wCalendar, "wWorld" to wWorld, "wNote" to wNote, "wTimer" to wTimer,
            "wNews" to wNews, "wFx" to wFx, "wContinue" to wContinue, "wContent" to wContent, "wSports" to wSports)
        all.forEach { (k, s) -> setBool(k, s, true) }
        fun hide(vararg keys: String) { all.filter { it.first in keys }.forEach { (k, s) -> setBool(k, s, false) } }
        when (id) {
            "cinema" -> { setInt("theme", theme, themeOf("gtv", "obsidian")); setInt("glass", glass, 0); setBool("anim", anim, true); setInt("dimLvl", dimLvl, 1); hide("wSystem", "wQuick", "wPrayer", "wNote", "wTimer", "wWorld") }
            "game" -> { setInt("theme", theme, themeOf("firetv", "aurora")); setInt("focusGrow", focusGrow, 2); setBool("anim", anim, true); hide("wPrayer", "wNote", "wCalendar", "wWorld") }
            "night" -> { setInt("theme", theme, themeOf("tvos", "obsidian")); setBool("anim", anim, false); setInt("glass", glass, 1); setInt("dimLvl", dimLvl, 2); setBool("autoNight", autoNight, true) }
            "minimal" -> { setInt("theme", theme, themeIdx("tvos")); hide("wNews", "wFx", "wContinue", "wContent", "wSystem", "wQuick", "wMedia", "wRecent", "wNote", "wTimer", "wCalendar", "wWorld", "wAnalog") }
            "saver" -> { setBool("anim", anim, false); setBool("boot", boot, false); setInt("glass", glass, 0); setInt("focusGrow", focusGrow, 0) }
            else -> { setInt("theme", theme, themeOf("orbit", "cosmic")); setBool("anim", anim, true); setBool("boot", boot, true); setInt("glass", glass, 1); setInt("focusGrow", focusGrow, 1); setInt("dimLvl", dimLvl, 0); setBool("autoNight", autoNight, false) }
        }
    }

    private fun themeOf(layout: String, palette: String) = Themes.indexOfFirst { it.layout == layout && it.bg == palette }.let { if (it < 0) 0 else it }

    /** Performans profili: tasarrufta animasyon, boot ve cam efekti kapanır; yoklama aralığı uzar. */
    fun setPerf(v: Int) {
        setInt("perf", perf, v)
        if (v == 1) applyPreset("saver")
        else { setBool("anim", anim, true); setBool("boot", boot, true); setInt("glass", glass, 1); setInt("focusGrow", focusGrow, 1) }
    }

    fun cycle(key: String, s: MutableIntState, n: Int) {
        s.intValue = (s.intValue + 1) % n
        p.edit().putInt(key, s.intValue).apply()
    }

    fun flip(key: String, s: MutableState<Boolean>) {
        s.value = !s.value
        p.edit().putBoolean(key, s.value).apply()
    }

    fun reset() {
        p.edit().clear().apply()
        palette.intValue = 0; bg.intValue = 0; orbitCount.intValue = 1; curve.intValue = 1
        iconSize.intValue = 1; sort.intValue = 0
        sceneColors.value = true; anim.value = true; boot.value = true; clock24.value = true
        showDate.value = true; showStats.value = true; favFirst.value = true
        theme.intValue = 0; city.intValue = 0; glass.intValue = 1; focusGrow.intValue = 1; bigText.value = false
        fontLvl.intValue = 1; dimLvl.intValue = 0; uiScale.intValue = 1; keyHints.value = false; autoNight.value = false; cornerLvl.intValue = 1; heroSec.intValue = 2; cinemaSide.value = true; appCardSz.intValue = 1
        wClock.value = true; wWeather.value = true; wPrayer.value = true; wSystem.value = true
        wMedia.value = true; wRecent.value = true; wFav.value = true; wQuick.value = true; wDock.value = true
        wAnalog.value = true; wCalendar.value = true; wWorld.value = true; wNote.value = true; wTimer.value = true; note.value = ""
        dockRows.intValue = 0; dockSize.intValue = 1; dockIcon.intValue = 0; dockBg.intValue = 0; dockLabels.value = false; perf.intValue = 0
        wNews.value = true; wFx.value = true; wContinue.value = true; wContent.value = true; newsSrc.intValue = 0; safe.intValue = 0; dockStyleO.intValue = 0; dockGlow.value = false
        customRss.value = ""; wVideo.value = false; wSports.value = true; focusGlow.value = true; wxScene.value = false; themeMem.value = true; wpBlurLvl.intValue = 0; frameStyle.intValue = 0; frameMat.intValue = 0; autoUpdate.value = true; wpDaily.value = false; sportsLeague.intValue = 0; wpPerTheme.value = false; audioProfile.intValue = -1; userVol.intValue = -1; bootSound.value = false; wFrame.value = true; frameSec.intValue = 1
        iconStyle.intValue = 0; iconFx.intValue = 0; iconBg.intValue = 0; iconScale.intValue = 1; wpOn.value = true; wpDim.intValue = 1; wpBlur.value = false; wpFit.value = false
    }
}

/** Favoriler, gizli uygulamalar ve kullanım sayaçları. */
class Store(private val p: SharedPreferences) {
    var favorites by mutableStateOf(p.getStringSet("fav", emptySet())?.toSet() ?: emptySet())
        private set
    var hidden by mutableStateOf(p.getStringSet("hidden", emptySet())?.toSet() ?: emptySet())
        private set
    val counts = mutableStateMapOf<String, Int>()
    val last = mutableStateMapOf<String, Long>()
    val names = mutableStateMapOf<String, String>()
    var dock by mutableStateOf(p.getString("dock", "")?.split(",")?.filter { it.isNotBlank() } ?: emptyList())
        private set

    /** Çocuk profilinde izin verilen uygulamalar (yalnızca o profilin kayıt dosyasında anlamlıdır). */
    var allowed by mutableStateOf(p.getStringSet("allowed", emptySet())?.toSet() ?: emptySet())
        private set

    fun toggleAllowed(pkg: String) {
        allowed = if (pkg in allowed) allowed - pkg else allowed + pkg
        p.edit().putStringSet("allowed", allowed).apply()
    }

    fun toggleDock(pkg: String) {
        dock = if (pkg in dock) dock - pkg else dock + pkg
        p.edit().putString("dock", dock.joinToString(",")).apply()
    }

    fun moveDock(pkg: String, delta: Int) {
        val i = dock.indexOf(pkg)
        val j = i + delta
        if (i < 0 || j < 0 || j >= dock.size) return
        val m = dock.toMutableList(); m[i] = m[j].also { m[j] = m[i] }
        dock = m
        p.edit().putString("dock", dock.joinToString(",")).apply()
    }

    /** Kullanıcı klasörleri: ad → uygulama paketleri (sıralı). */
    var folders by mutableStateOf(parseFolders(p.getString("folders", "") ?: ""))
        private set

    private fun saveFolders() { p.edit().putString("folders", encodeFolders(folders)).apply() }
    fun addFolder(name: String) { val n = cleanFolderName(name); if (n.isNotEmpty() && n !in folders) { folders = folders + (n to emptyList()); saveFolders() } }
    fun deleteFolder(name: String) { folders = folders - name; saveFolders() }
    fun toggleInFolder(name: String, pkg: String) {
        val cur = folders[name] ?: return
        folders = folders + (name to (if (pkg in cur) cur - pkg else cur + pkg)); saveFolders()
    }

    /** Açılış geçmişini (son kullanılan + sayaçlar) siler. */
    fun clearHistory() {
        val e = p.edit(); counts.keys.forEach { e.remove("cnt.$it") }; last.keys.forEach { e.remove("last.$it") }; e.apply()
        counts.clear(); last.clear()
    }
    fun showAllHidden() { hidden = emptySet(); p.edit().putStringSet("hidden", emptySet()).apply() }
    fun clearNames() { val e = p.edit(); names.keys.forEach { e.remove("name.$it") }; e.apply(); names.clear() }
    fun clearFolders() { folders = emptyMap(); saveFolders() }

    fun clearDock() { dock = emptyList(); p.edit().putString("dock", "").apply() }

    fun rename(pkg: String, name: String) {
        if (name.isBlank()) { names.remove(pkg); p.edit().remove("name.$pkg").apply() }
        else { names[pkg] = name.trim(); p.edit().putString("name.$pkg", name.trim()).apply() }
    }

    init {
        p.all.forEach { (k, v) ->
            if (k.startsWith("cnt.") && v is Int) counts[k.removePrefix("cnt.")] = v
            if (k.startsWith("last.") && v is Long) last[k.removePrefix("last.")] = v
            if (k.startsWith("name.") && v is String) names[k.removePrefix("name.")] = v
        }
    }

    fun toggleFav(pkg: String) {
        favorites = if (pkg in favorites) favorites - pkg else favorites + pkg
        p.edit().putStringSet("fav", favorites.toSet()).apply()
    }

    fun toggleHidden(pkg: String) {
        hidden = if (pkg in hidden) hidden - pkg else hidden + pkg
        p.edit().putStringSet("hidden", hidden.toSet()).apply()
    }

    fun recordLaunch(pkg: String) {
        val c = (counts[pkg] ?: 0) + 1
        val now = System.currentTimeMillis()
        counts[pkg] = c; last[pkg] = now
        p.edit().putInt("cnt.$pkg", c).putLong("last.$pkg", now).apply()
    }

    fun clearUsage() {
        val e = p.edit()
        counts.keys.forEach { e.remove("cnt.$it") }
        last.keys.forEach { e.remove("last.$it") }
        e.apply()
        counts.clear(); last.clear()
    }

    fun clearFavorites() {
        favorites = emptySet()
        p.edit().putStringSet("fav", emptySet()).apply()
    }
}

private val videoKeys = listOf("netflix", "youtube", "disney", "primevideo", "avod", "hbo", "twitch", "plex", "kodi", "exxen", "blutv", "gain", "tabii", "mxtech", "vlc", "video", "iptv", "hulu", "atve", "paramount", "crunchyroll", "trt", "player", "cast")
private val musicKeys = listOf("spotify", "music", "deezer", "tidal", "soundcloud", "radio", "podcast", "audio", "fizy", "karaoke")
private val gameKeys = listOf("game", "steam", "nvidia", "stadia", "xbox", "playstation", "roblox", "supercell", "minecraft", "emulator", "retro")

fun kindOf(ai: ApplicationInfo): Kind {
    when (ai.category) {
        ApplicationInfo.CATEGORY_GAME -> return Kind.GAME
        ApplicationInfo.CATEGORY_AUDIO -> return Kind.MUSIC
        ApplicationInfo.CATEGORY_VIDEO -> return Kind.VIDEO
    }
    val n = ai.packageName.lowercase(Locale.ROOT)
    return when {
        gameKeys.any { n.contains(it) } -> Kind.GAME
        musicKeys.any { n.contains(it) } -> Kind.MUSIC
        videoKeys.any { n.contains(it) } -> Kind.VIDEO
        else -> Kind.TOOLS
    }
}

@Suppress("DEPRECATION")
fun loadApps(ctx: Context): List<TvApp> {
    return try {
        val pm = ctx.packageManager
        val tv = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0)
        val main = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        (tv + main)
            .filter { it.activityInfo.packageName != ctx.packageName }
            .distinctBy { it.activityInfo.packageName }
            .mapNotNull { ri ->
                try {
                    TvApp(
                        ri.loadLabel(pm).toString(),
                        ri.activityInfo.packageName,
                        ri.loadIcon(pm).toBitmap(128, 128).asImageBitmap(),
                        kindOf(ri.activityInfo.applicationInfo),
                        (ri.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        try { pm.getPackageInfo(ri.activityInfo.packageName, 0).firstInstallTime } catch (_: Exception) { 0L }
                    )
                } catch (_: Exception) { null }
            }
    } catch (_: Exception) { emptyList() }
}

fun readStats(ctx: Context): Stats {
    return try {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
        val ramUsed = mi.totalMem - mi.availMem
        val ramPct = if (mi.totalMem > 0) (ramUsed * 100 / mi.totalMem).toInt() else 0
        val sf = StatFs(Environment.getDataDirectory().path)
        val total = sf.totalBytes; val free = sf.availableBytes
        val stPct = if (total > 0) ((total - free) * 100 / total).toInt() else 0
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val net = when {
            caps == null -> "Çevrimdışı"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi‑Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobil"
            else -> "Bağlı"
        }
        Stats(
            ramPct, Formatter.formatFileSize(ctx, ramUsed) + " / " + Formatter.formatFileSize(ctx, mi.totalMem),
            stPct, Formatter.formatFileSize(ctx, free) + " boş",
            net, caps != null
        )
    } catch (_: Exception) { Stats() }
}

fun launchPkg(ctx: Context, pkg: String): Boolean {
    return try {
        val pm = ctx.packageManager
        val i = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
        if (i != null) { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } else false
    } catch (_: Exception) { false }
}

fun openSys(ctx: Context, action: String) {
    try { ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (_: Exception) {
        try { ctx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
    }
}

fun appInfo(ctx: Context, pkg: String) {
    try {
        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {}
}

fun uninstall(ctx: Context, pkg: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) { appInfo(ctx, pkg) }
}

fun deviceName(): String = (Build.MANUFACTURER.replaceFirstChar { it.uppercase() } + " " + Build.MODEL).trim()

// ───────────────────────── Uygulama klasörleri ─────────────────────────
/** Karşılama adı: satır sonu/sekme temizlenir, en çok 20 karakter. */
fun cleanName(s: String): String = s.replace('\t', ' ').replace('\n', ' ').trim().take(20)

/** Selamı adla birleştirir: "Günaydın, Ahmet"; ad boşsa selam aynen kalır. */
fun greetWith(greet: String, name: String): String = if (name.isBlank()) greet else greet + ", " + name.trim()

fun cleanFolderName(s: String): String = s.replace('\t', ' ').replace('\n', ' ').trim().take(24)

fun encodeFolders(m: Map<String, List<String>>): String = m.entries.joinToString("\n") { it.key + "\t" + it.value.joinToString(",") }

fun parseFolders(s: String): Map<String, List<String>> {
    val out = LinkedHashMap<String, List<String>>()
    for (l in s.lines()) {
        if (l.isBlank()) continue
        val name = cleanFolderName(l.substringBefore('\t')); if (name.isEmpty()) continue
        out[name] = l.substringAfter('\t', "").split(',').filter { it.isNotBlank() }
    }
    return out
}

/** Gece karartması: seçili kademe (0-3) ve otomatik gece (23:00-07:00, en az %30) → karartma oranı. */
fun dimAlpha(level: Int, autoNight: Boolean, hour: Int): Float {
    val night = hour >= 23 || hour < 7
    val l = if (autoNight && night) maxOf(level, 2) else level
    return floatArrayOf(0f, 0.15f, 0.30f, 0.45f)[l.coerceIn(0, 3)]
}
