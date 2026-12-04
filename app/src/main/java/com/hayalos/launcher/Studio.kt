package com.hayalos.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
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

    /** Çerçeve fotoğraflarından günün fotoğrafını duvar kâğıdı yapar. Fotoğraf yoksa false döner. */
    fun applyDaily(ctx: Context, prof: String, epochDay: Long): Boolean {
        val files = Frame.dir(ctx).listFiles()?.filter { it.name.endsWith(".jpg") }?.sortedBy { it.name } ?: return false
        val i = dailyIndex(files.size, epochDay)
        if (i < 0) return false
        return save(ctx, prof) { files[i].inputStream() }
    }
    fun has(ctx: Context, prof: String) = file(ctx, prof).exists()
}

@Composable
fun WallpaperPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = ui.cfg
    val prof = wpKey(c, ui.prof.current.value, Themes[c.theme.intValue.coerceIn(0, Themes.size - 1)].id)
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
        SRow("Bulanıklaştırma", if (Build.VERSION.SDK_INT >= 31) "4 seviye" else "Android 12 ve üstü gerekir; bu cihazda uygulanmaz", listOf("Kapalı", "Hafif", "Orta", "Güçlü")[c.wpBlurLvl.intValue.coerceIn(0, 3)]) { c.cycle("wpBlurLvl", c.wpBlurLvl, 4) },
        SRow("Ölçekleme", "Ekranı doldur (kırp) veya tamamını göster", if (c.wpFit.value) "Sığdır" else "Doldur") { c.flip("wpFit", c.wpFit) },
        SRow("Günlük duvar kâğıdı", if (Frame.count(ctx) == 0) "Önce Fotoğraf çerçevesine fotoğraf ekle" else "Her gün çerçevedeki fotoğraflardan biri sırayla uygulanır", onOff(c.wpDaily.value)) {
            if (Frame.count(ctx) == 0) Toast.makeText(ctx, "Çerçevede fotoğraf yok", Toast.LENGTH_SHORT).show()
            else { c.flip("wpDaily", c.wpDaily); c.wpDailyDay = -1L; if (c.wpDaily.value) Wp.applyDaily(ctx, prof, System.currentTimeMillis() / 86_400_000L).also { c.wpDailyDay = System.currentTimeMillis() / 86_400_000L } }
        },
        SRow("Tema bazlı duvar kâğıdı", "Her tema için ayrı görsel saklanır", onOff(c.wpPerTheme.value)) { c.flip("wpPerTheme", c.wpPerTheme) },
        SRow("Varsayılan arka plana dön", "Kayıtlı görseli siler", "Sıfırla") { Wp.clear(ctx, prof); Toast.makeText(ctx, "Tema arka planına dönüldü", Toast.LENGTH_SHORT).show() }
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Duvar kâğıdı merkezi", "Profil: " + ProfileIds.title(ui.prof.current.value) + " • görsel yalnızca cihazda kalır", onBack)
        SettingsList(rows, Modifier.weight(1f))
    }
}

@Composable
private fun <T> remember2(k1: Any?, k2: Any?, f: () -> T): T = androidx.compose.runtime.remember(k1, k2) { f() }

// ───────────────────────── Icon Studio ─────────────────────────
fun wpKey(c: Cfg, prof: String, themeId: String) = if (c.wpPerTheme.value) prof + "_" + themeId else prof
fun iconKind(c: Cfg): Int? = when (c.iconStyle.intValue) { 1 -> 1; 2 -> 0; 3 -> 3; 4 -> 2; else -> null }
fun iconScale(c: Cfg) = floatArrayOf(0.88f, 1f, 1.18f)[c.iconScale.intValue.coerceIn(0, 2)]

@Composable
fun IconStudioPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = ui.cfg
    val styleN = listOf("Tema", "Daire", "Yuvarlak kare", "Kare", "Keskin")
    val bgN = listOf("Yok", "Cam", "Vurgu rengi", "Fildişi", "Koyu"); val sizeN = listOf("Küçük", "Orta", "Büyük"); val fxN = listOf("Yok", "Neon", "Metal", "Cam")
    val rows = listOf(
        SRow("Simge biçimi", "Tüm uygulama simgeleri (dock ayrıca Dock ayarlarında)", styleN[c.iconStyle.intValue.coerceIn(0, 4)]) { c.cycle("iconStyle", c.iconStyle, 5) },
        SRow("Simge arka planı", "Simgenin arkasında çerçeve zemini", bgN[c.iconBg.intValue.coerceIn(0, 4)]) { c.cycle("iconBg", c.iconBg, 5) },
        SRow("Simge efekti", "Simgenin çevresine ışıltı veya plaka efekti", fxN[c.iconFx.intValue.coerceIn(0, 3)]) { c.cycle("iconFx", c.iconFx, 4) },
        SRow("Simge boyutu", "Tüm kartlardaki simgeler", sizeN[c.iconScale.intValue.coerceIn(0, 2)]) { c.cycle("iconScale", c.iconScale, 3) },
        SRow("Dock simge biçimi", "Dock için ayrı biçim (Dock sekmesiyle aynı ayar)", listOf("Tema", "Daire", "Yuvarlak kare", "Kare")[c.dockIcon.intValue.coerceIn(0, 3)]) { c.cycle("dockIcon", c.dockIcon, 4) },
        SRow("Özel simgeler", "Uygulamaya uzun bas → Özel simge seç • ${IconOv.map.size} uygulamada özel simge var", "Tümünü kaldır") { IconOv.clearAll(ctx, ui.prof.current.value) },
        SRow("Varsayılan simgelere dön", "Biçim, efekt, arka plan ve boyutu sıfırlar", "Sıfırla") { c.setInt("iconStyle", c.iconStyle, 0); c.setInt("iconBg", c.iconBg, 0); c.setInt("iconFx", c.iconFx, 0); c.setInt("iconScale", c.iconScale, 1) }
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Icon Studio", "Değişiklikler anında uygulanır • simge paketi desteği yok", onBack)
        Panel(Modifier.fillMaxWidth().height(96.dp), "Önizleme") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(ui.apps.take(10), key = { it.pkg }) { AppTile(it, ui, 44.dp) } }
        }
        Spacer(Modifier.height(8.dp))
        SettingsList(rows, Modifier.weight(1f))
    }
}

// ───────────────────────── Özel simge (uygulama başına) ─────────────────────────
object IconOv {
    val map = androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.graphics.ImageBitmap>()
    var version by mutableIntStateOf(0)
    var pick: ((String) -> Unit)? = null
    var pending: String? = null
    private fun dir(ctx: Context) = File(ctx.filesDir, "icons").apply { mkdirs() }
    private fun name(prof: String, pkg: String) = prof + "__" + pkg + ".png"

    fun save(ctx: Context, prof: String, pkg: String, uri: Uri): Boolean = try {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0) false else {
            var s = 1
            while (o.outWidth / (s * 2) >= 256) s *= 2
            val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }
            if (bmp == null) false else {
                File(dir(ctx), name(prof, pkg)).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                version++; true
            }
        }
    } catch (_: Exception) { false }

    fun clear(ctx: Context, prof: String, pkg: String) { File(dir(ctx), name(prof, pkg)).delete(); version++ }
    fun clearAll(ctx: Context, prof: String) { dir(ctx).listFiles()?.filter { it.name.startsWith(prof + "__") }?.forEach { it.delete() }; version++ }

    fun load(ctx: Context, prof: String): Map<String, androidx.compose.ui.graphics.ImageBitmap> {
        val out = HashMap<String, androidx.compose.ui.graphics.ImageBitmap>()
        dir(ctx).listFiles()?.filter { it.name.startsWith(prof + "__") }?.forEach { f ->
            try { BitmapFactory.decodeFile(f.absolutePath)?.let { out[f.name.removePrefix(prof + "__").removeSuffix(".png")] = it.asImageBitmap() } } catch (_: Throwable) {}
        }
        return out
    }
}

// ───────────────────────── Metin girişi ve özel RSS ─────────────────────────
object Dlg { var rss: (() -> Unit)? = null }

fun newsSources(c: Cfg): List<Pair<String, String>> =
    if (c.customRss.value.startsWith("https://")) NewsSources + ("Özel adres" to c.customRss.value) else NewsSources

@Composable
fun TextEditDialog(title: String, hint: String, initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    val h = LocalTheme.current.hues
    var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(initial) }
    val fr = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.delay(120); try { fr.requestFocus() } catch (_: Exception) {} }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.width(460.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(androidx.compose.ui.graphics.Color(0xF2101828)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.Text(title, color = Ink.text, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            androidx.compose.material3.Text(hint, color = Ink.muted, fontSize = 10.sp)
            androidx.compose.material3.OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth().focusRequester(fr),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedTextColor = Ink.text, unfocusedTextColor = Ink.text, focusedBorderColor = h.a, unfocusedBorderColor = Ink.line, cursorColor = h.a)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Kaydet", Icons.Rounded.Edit) { onSave(text.trim()); onDismiss() }
                GlassButton("Temizle", Icons.Rounded.Close) { onSave(""); onDismiss() }
            }
        }
    }
}

/** Günlük duvar kâğıdı için fotoğraf sırası; fotoğraf yoksa -1. */
fun dailyIndex(count: Int, epochDay: Long): Int = if (count <= 0) -1 else Math.floorMod(epochDay, count.toLong()).toInt()
