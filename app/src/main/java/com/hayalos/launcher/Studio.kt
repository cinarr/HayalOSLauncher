package com.hayalos.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File

/** Profil başına duvar kâğıdı: görsel uygulamanın kendi klasörüne kopyalanır, orijinal dosya değişmez. */
object Wp {
    var launch: (() -> Unit)? = null
    var version by mutableIntStateOf(0)

    fun file(ctx: Context, prof: String) = File(ctx.filesDir, "wallpaper_$prof.jpg")
    private fun inbox(ctx: Context) = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "wallpaper.jpg")
    fun inboxPath(ctx: Context) = inbox(ctx).absolutePath

    private fun save(ctx: Context, prof: String, open: () -> java.io.InputStream?): Boolean = try {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0) false else {
            var s = 1
            while (o.outWidth / (s * 2) >= 1920) s *= 2
            val bmp = open()?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }
            if (bmp == null) false else {
                file(ctx, prof).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                version++; true
            }
        }
    } catch (_: Exception) { false }

    fun importUri(ctx: Context, prof: String, uri: Uri) = save(ctx, prof) { ctx.contentResolver.openInputStream(uri) }
    fun importInbox(ctx: Context, prof: String): Boolean = inbox(ctx).let { f -> f.exists() && save(ctx, prof) { f.inputStream() } }
    fun clear(ctx: Context, prof: String) { file(ctx, prof).delete(); version++ }
    fun has(ctx: Context, prof: String) = file(ctx, prof).exists()
}

@Composable
fun WallpaperPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = ui.cfg
    val prof = ui.prof.current.value
    val ver = Wp.version
    val has = remember2(ver, prof) { Wp.has(ctx, prof) }
    val dimN = listOf("Hafif", "Orta", "Koyu", "Çok koyu")
    val rows = listOf(
        SRow("Galeriden / dosyadan seç", "Android dosya seçicisini açar (bazı TV'lerde seçici yoktur)", "Seç") {
            val l = Wp.launch
            if (l == null) Toast.makeText(ctx, "Seçici hazır değil", Toast.LENGTH_SHORT).show()
            else try { l() } catch (_: Exception) { Toast.makeText(ctx, "Bu cihazda dosya seçici yok. 'Klasörden al' seçeneğini kullan.", Toast.LENGTH_LONG).show() }
        },
        SRow("Klasörden al", "Görseli USB/ADB ile şu yola 'wallpaper.jpg' adıyla koy: " + Wp.inboxPath(ctx), "Al") {
            Toast.makeText(ctx, if (Wp.importInbox(ctx, prof)) "Duvar kâğıdı uygulandı" else "wallpaper.jpg bulunamadı veya görsel okunamadı", Toast.LENGTH_LONG).show()
        },
        SRow("Duvar kâğıdı", if (has) "Bu profile özel görsel kayıtlı" else "Kayıtlı görsel yok • tema arka planı kullanılır", onOff(c.wpOn.value)) { c.flip("wpOn", c.wpOn) },
        SRow("Karartma", "Yazıların okunması için görselin üstüne koyu katman", dimN[c.wpDim.intValue.coerceIn(0, 3)]) { c.cycle("wpDim", c.wpDim, 4) },
        SRow("Bulanıklaştırma", if (Build.VERSION.SDK_INT >= 31) "Görseli bulanıklaştırır" else "Android 12 ve üstü gerekir; bu cihazda uygulanmaz", onOff(c.wpBlur.value)) { c.flip("wpBlur", c.wpBlur) },
        SRow("Ölçekleme", "Ekranı doldur (kırp) veya tamamını göster", if (c.wpFit.value) "Sığdır" else "Doldur") { c.flip("wpFit", c.wpFit) },
        SRow("Varsayılan arka plana dön", "Kayıtlı görseli siler", "Sıfırla") { Wp.clear(ctx, prof); Toast.makeText(ctx, "Tema arka planına dönüldü", Toast.LENGTH_SHORT).show() }
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Duvar kâğıdı merkezi", "Profil: " + ProfileIds.title(prof) + " • görsel yalnızca cihazda kalır", onBack)
        SettingsList(rows, Modifier.weight(1f))
    }
}

@Composable
private fun <T> remember2(k1: Any?, k2: Any?, f: () -> T): T = androidx.compose.runtime.remember(k1, k2) { f() }

// ───────────────────────── Icon Studio ─────────────────────────
fun iconKind(c: Cfg): Int? = when (c.iconStyle.intValue) { 1 -> 1; 2 -> 0; 3 -> 3; 4 -> 2; else -> null }
fun iconScale(c: Cfg) = floatArrayOf(0.88f, 1f, 1.18f)[c.iconScale.intValue.coerceIn(0, 2)]

@Composable
fun IconStudioPage(ui: UiCtx, onBack: () -> Unit) {
    val c = ui.cfg
    val styleN = listOf("Tema", "Daire", "Yuvarlak kare", "Kare", "Keskin")
    val bgN = listOf("Yok", "Cam", "Vurgu rengi"); val sizeN = listOf("Küçük", "Orta", "Büyük")
    val rows = listOf(
        SRow("Simge biçimi", "Tüm uygulama simgeleri (dock ayrıca Dock ayarlarında)", styleN[c.iconStyle.intValue.coerceIn(0, 4)]) { c.cycle("iconStyle", c.iconStyle, 5) },
        SRow("Simge arka planı", "Simgenin arkasında çerçeve zemini", bgN[c.iconBg.intValue.coerceIn(0, 2)]) { c.cycle("iconBg", c.iconBg, 3) },
        SRow("Simge boyutu", "Tüm kartlardaki simgeler", sizeN[c.iconScale.intValue.coerceIn(0, 2)]) { c.cycle("iconScale", c.iconScale, 3) },
        SRow("Dock simge biçimi", "Dock için ayrı biçim (Dock sekmesiyle aynı ayar)", listOf("Tema", "Daire", "Yuvarlak kare", "Kare")[c.dockIcon.intValue.coerceIn(0, 3)]) { c.cycle("dockIcon", c.dockIcon, 4) },
        SRow("Varsayılan simgelere dön", "Biçim, arka plan ve boyutu sıfırlar", "Sıfırla") { c.setInt("iconStyle", c.iconStyle, 0); c.setInt("iconBg", c.iconBg, 0); c.setInt("iconScale", c.iconScale, 1) }
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Icon Studio", "Değişiklikler anında uygulanır • uygulama başına özel simge ve simge paketi yok", onBack)
        Panel(Modifier.fillMaxWidth().height(96.dp), "Önizleme") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(ui.apps.take(10), key = { it.pkg }) { AppTile(it, ui, 44.dp) } }
        }
        Spacer(Modifier.height(8.dp))
        SettingsList(rows, Modifier.weight(1f))
    }
}
