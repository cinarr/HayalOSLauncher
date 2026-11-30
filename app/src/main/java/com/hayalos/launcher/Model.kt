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

data class TvApp(val label: String, val pkg: String, val icon: ImageBitmap, val kind: Kind)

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
    val showDate = mutableStateOf(p.getBoolean("showDate", true))
    val showStats = mutableStateOf(p.getBoolean("showStats", true))
    val favFirst = mutableStateOf(p.getBoolean("favFirst", true))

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

    init {
        p.all.forEach { (k, v) ->
            if (k.startsWith("cnt.") && v is Int) counts[k.removePrefix("cnt.")] = v
            if (k.startsWith("last.") && v is Long) last[k.removePrefix("last.")] = v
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
                        kindOf(ri.activityInfo.applicationInfo)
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
