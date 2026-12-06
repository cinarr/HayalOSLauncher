package com.hayalos.launcher

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Bayt değerini okunur biçime çevirir (1024 tabanı). */
fun humanBytes(b: Long): String = when {
    b >= 1L shl 30 -> String.format(java.util.Locale.US, "%.1f GB", b / (1L shl 30).toDouble())
    b >= 1L shl 20 -> String.format(java.util.Locale.US, "%.0f MB", b / (1L shl 20).toDouble())
    else -> "$b B"
}

/** Çalışma süresi: "3 sa 12 dk" / "2 gün 4 sa". */
fun uptimeText(ms: Long): String {
    val m = ms / 60_000; val h = m / 60; val d = h / 24
    return when { d > 0 -> "$d gün ${h % 24} sa"; h > 0 -> "$h sa ${m % 60} dk"; else -> "$m dk" }
}

/** Cihazdan okunan gerçek değerlerle bilgi satırları. */
fun deviceRows(ctx: Context): List<Pair<String, String>> {
    val dm = ctx.resources.displayMetrics
    val mi = ActivityManager.MemoryInfo()
    (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
    val st = try { StatFs(Environment.getDataDirectory().path) } catch (_: Exception) { null }
    return buildList {
        add("Cihaz" to (Build.MANUFACTURER + " " + Build.MODEL))
        add("Android" to (Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"))
        add("Yapı" to Build.DISPLAY)
        add("İşlemci mimarisi" to Build.SUPPORTED_ABIS.joinToString(", "))
        add("Ekran" to (dm.widthPixels.toString() + "×" + dm.heightPixels + " • " + dm.densityDpi + " dpi"))
        add("Bellek (RAM)" to (humanBytes(mi.totalMem) + " • boş " + humanBytes(mi.availMem)))
        if (st != null) add("Depolama" to (humanBytes(st.totalBytes) + " • boş " + humanBytes(st.availableBytes)))
        add("Çalışma süresi" to uptimeText(SystemClock.elapsedRealtime()))
        add("HayalOS" to (BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")"))
    }
}

@Composable
fun DeviceInfoPage(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val rows = deviceRows(ctx)
    val text = rows.joinToString("\n") { it.first + ": " + it.second }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageHeader("Cihaz bilgisi", "Bu cihazdan okunan gerçek değerler", onBack)
        GlassButton("Paylaş", Icons.Rounded.Share) {
            try { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Cihaz bilgisi")) }
            catch (_: Exception) { Toast.makeText(ctx, "Paylaşım uygulaması yok", Toast.LENGTH_SHORT).show() }
        }
        SettingsList(rows.map { SRow(it.first, "", it.second) {} }, Modifier.weight(1f))
    }
}
