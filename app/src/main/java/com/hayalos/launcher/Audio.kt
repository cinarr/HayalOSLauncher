package com.hayalos.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

// ───────────────────────── Ses kontrol merkezi ─────────────────────────
/** Profiller yalnızca medya ses seviyesini ayarlar. Android'in sistem genelinde diyalog/EQ API'si olmadığından bunlar sunulmaz. */
val AudioProfiles = listOf("Standart" to 50, "Sinema" to 75, "Gece" to 25, "Müzik" to 60)

fun setVolumePct(ctx: Context, pct: Int): Boolean = try {
    val a = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val max = a.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    a.setStreamVolume(AudioManager.STREAM_MUSIC, (max * pct.coerceIn(0, 100) / 100f).toInt().coerceIn(0, max), AudioManager.FLAG_SHOW_UI)
    true
} catch (_: Exception) { false }

fun playBootSound(ctx: Context) {
    try { RingtoneManager.getRingtone(ctx, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.play() } catch (_: Exception) {}
}

@Composable
fun AudioPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = ui.cfg
    val vol = ui.live.volumePct
    val userLabel = if (c.userVol.intValue >= 0) "%" + c.userVol.intValue else "kayıtlı değil"
    val rows = buildList {
        add(SRow("Ses seviyesi", "Şu an %$vol" + (if (ui.live.muted) " (sessiz)" else "") + " • OK ile %10 artır, sona gelince başa döner", "%$vol") {
            setVolumePct(ctx, if (vol >= 100) 0 else (vol / 10 + 1) * 10)
        })
        AudioProfiles.forEachIndexed { i, (n, p) ->
            add(SRow("$n profili", "Medya sesini %$p yapar", if (c.audioProfile.intValue == i) "Etkin" else "Uygula") {
                if (setVolumePct(ctx, p)) c.setInt("audioProfile", c.audioProfile, i) else Toast.makeText(ctx, "Ses ayarlanamadı", Toast.LENGTH_SHORT).show()
            })
        }
        add(SRow("Kullanıcı profili", "Şu anki ses seviyesini kaydeder • kayıtlı: $userLabel", "Kaydet") { c.setInt("userVol", c.userVol, vol) })
        add(SRow("Kullanıcı profilini uygula", "Kaydettiğin ses seviyesine döner", if (c.userVol.intValue >= 0) "Uygula" else "—") {
            if (c.userVol.intValue >= 0) setVolumePct(ctx, c.userVol.intValue)
        })
        add(SRow("Açılış sesi", "HayalOS açılırken sistem bildirim sesi çalar", onOff(c.bootSound.value)) { c.flip("bootSound", c.bootSound) })
        add(SRow("Açılış sesini dinle", "Bildirim sesi seviyesinde çalar", "Çal") { playBootSound(ctx) })
        add(SRow("Diyalog güçlendirme / ekolayzır", "Android sistem genelinde bu işlem için API sunmaz; televizyonun kendi ses menüsünü kullan", "Desteklenmez") {})
        add(SRow("Sistem ses ayarları", "Android'in ses ve çıkış ayarları", "Aç") { ui.system(Settings.ACTION_SOUND_SETTINGS) })
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Ses kontrol merkezi", "Medya ses profilleri • yalnızca Android'in desteklediği işlemler", onBack)
        SettingsList(rows, Modifier.weight(1f))
    }
}

// ───────────────────────── Fotoğraf çerçevesi ─────────────────────────
object Frame {
    var launch: (() -> Unit)? = null
    var version by mutableIntStateOf(0)
    fun dir(ctx: Context) = File(ctx.filesDir, "frame").apply { mkdirs() }
    fun count(ctx: Context) = dir(ctx).listFiles()?.size ?: 0

    fun add(ctx: Context, uri: Uri): Boolean = try {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0) false else {
            var s = 1
            while (o.outWidth / (s * 2) >= 1280) s *= 2
            val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }
            if (bmp == null) false else {
                File(dir(ctx), "p" + System.currentTimeMillis() + ".jpg").outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                version++; true
            }
        }
    } catch (_: Exception) { false }

    /** Telefondan gelen fotoğrafı (JPEG/PNG baytları) çerçeveye ekler; en çok 60 fotoğraf. */
    fun addBytes(ctx: Context, data: ByteArray): Boolean = try {
        if (count(ctx) >= 60) false else {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(data, 0, data.size, o)
            if (o.outWidth <= 0) false else {
                var s = 1
                while (o.outWidth / (s * 2) >= 1280) s *= 2
                val bmp = BitmapFactory.decodeByteArray(data, 0, data.size, BitmapFactory.Options().apply { inSampleSize = s })
                if (bmp == null) false else {
                    File(dir(ctx), "p" + System.currentTimeMillis() + ".jpg").outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                    version++; true
                }
            }
        }
    } catch (_: Exception) { false }

    fun clear(ctx: Context) { dir(ctx).listFiles()?.forEach { it.delete() }; version++ }

    var videoLaunch: (() -> Unit)? = null
    fun videoFile(ctx: Context) = File(ctx.filesDir, "frame_video.mp4")
    /** Videoyu uygulamanın kendi klasörüne kopyalar (en çok 300 MB). */
    fun addVideo(ctx: Context, uri: Uri): Boolean = try {
        val tmp = File(ctx.filesDir, "frame_video.tmp")
        var total = 0L
        ctx.contentResolver.openInputStream(uri)?.use { i -> tmp.outputStream().use { o ->
            val buf = ByteArray(65536); var n = i.read(buf)
            while (n > 0) { total += n; if (total > 300L * 1048576) throw java.io.IOException("too big"); o.write(buf, 0, n); n = i.read(buf) }
        } }
        if (total > 0 && tmp.renameTo(videoFile(ctx)).also { if (!it) tmp.delete() }) { version++; true } else false
    } catch (_: Exception) { File(ctx.filesDir, "frame_video.tmp").delete(); false }
    fun clearVideo(ctx: Context) { videoFile(ctx).delete(); version++ }
}

@Composable
fun PhotoFramePanel(ui: UiCtx, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val ver = Frame.version
    val photos = remember { mutableStateListOf<ImageBitmap>() }
    var idx by remember { mutableIntStateOf(0) }
    LaunchedEffect(ver) {
        val loaded = withContext(Dispatchers.IO) {
            Frame.dir(ctx).listFiles()?.sortedBy { it.name }?.takeLast(12)?.mapNotNull {
                try { BitmapFactory.decodeFile(it.absolutePath, BitmapFactory.Options().apply { inSampleSize = 2 })?.asImageBitmap() } catch (_: Throwable) { null }
            } ?: emptyList()
        }
        photos.clear(); photos.addAll(loaded); idx = 0
    }
    val sec = intArrayOf(5, 8, 15)[ui.cfg.frameSec.intValue.coerceIn(0, 2)]
    LaunchedEffect(photos.size, sec) { while (photos.size > 1) { delay(sec * 1000L); idx = (idx + 1) % photos.size } }
    val vf = Frame.videoFile(ctx)
    val useVideo = ui.cfg.wVideo.value && vf.exists() && ver >= 0
    Panel(modifier, if (useVideo) "Video çerçevesi" else "Fotoğraf çerçevesi", pad = 0.dp, onClick = { ui.go("frame") }) {
        if (useVideo) androidx.compose.ui.viewinterop.AndroidView(
            factory = { c ->
                android.widget.VideoView(c).apply {
                    setVideoPath(vf.absolutePath)
                    setOnPreparedListener { mp -> mp.isLooping = true; mp.setVolume(0f, 0f); start() }
                    setOnErrorListener { _, _, _ -> true }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        else if (photos.isEmpty()) Text("Fotoğraf eklemek için OK", color = Ink.muted, fontSize = 10.sp, modifier = Modifier.padding(12.dp))
        else Crossfade(photos[idx % photos.size], animationSpec = tween(900), label = "frame") { b ->
            val fs = ui.cfg.frameStyle.intValue
            val fm = ui.cfg.frameMat.intValue
            val frameMod = if (fs > 0) Modifier.padding(5.dp)
                .border(4.dp, listOf(Color.Black, Color(0xFF111111), Color(0xFFC9A227), Color(0xFF6B4423))[fs.coerceIn(0, 3)])
                .background(Color(0xFFF5F1E8)).padding(intArrayOf(0, 4, 10)[fm.coerceIn(0, 2)].dp) else Modifier
            Image(b, null, Modifier.fillMaxSize().then(frameMod), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
fun FramePage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = ui.cfg
    val n = Frame.count(ctx).also { Frame.version }
    val secN = listOf("5 sn", "8 sn", "15 sn")
    val rows = listOf(
        SRow("Fotoğraf ekle", "Dosya seçiciden bir görsel kopyalar (son 12 görsel gösterilir)", "Ekle") {
            val l = Frame.launch
            if (l == null) Toast.makeText(ctx, "Seçici hazır değil", Toast.LENGTH_SHORT).show()
            else try { l() } catch (_: Exception) { Toast.makeText(ctx, "Bu cihazda dosya seçici yok", Toast.LENGTH_LONG).show() }
        },
        SRow("Kayıtlı fotoğraf", "Yalnızca cihazda saklanır", "$n adet") {},
        SRow("Geçiş süresi", "Fotoğraflar arası bekleme", secN[c.frameSec.intValue.coerceIn(0, 2)]) { c.cycle("frameSec", c.frameSec, 3) },
        SRow("Çerçeve stili", "Fotoğrafı tablo gibi çerçeveler", listOf("Yok", "Siyah", "Altın", "Ahşap")[c.frameStyle.intValue.coerceIn(0, 3)]) { c.cycle("frameStyle", c.frameStyle, 4) },
        SRow("Paspartu", "Fotoğrafın etrafında krem kenar", listOf("Yok", "İnce", "Geniş")[c.frameMat.intValue.coerceIn(0, 2)]) { c.cycle("frameMat", c.frameMat, 3) },
        SRow("Çerçeve widget'ı", "Ocean, Smart Hub ve Fire TV temalarında görünür", onOff(c.wFrame.value)) { c.flip("wFrame", c.wFrame) },
        SRow("Tüm fotoğrafları sil", "Kopyalanan görselleri siler; orijinaller etkilenmez", "Sil") { Frame.clear(ctx) },
        SRow("Video seç", "Bir video dosyasını kopyalar (en çok 300 MB), sessiz ve döngüde oynar", "Seç") {
            val l = Frame.videoLaunch
            if (l == null) Toast.makeText(ctx, "Seçici hazır değil", Toast.LENGTH_SHORT).show()
            else try { l() } catch (_: Exception) { Toast.makeText(ctx, "Bu cihazda dosya seçici yok", Toast.LENGTH_LONG).show() }
        },
        SRow("Video çerçevesi", if (Frame.videoFile(ctx).exists()) "Fotoğraf yerine kayıtlı videoyu oynatır (düşük donanımda yavaş olabilir)" else "Önce bir video seç", onOff(c.wVideo.value)) { c.flip("wVideo", c.wVideo) },
        SRow("Videoyu sil", "Kopyalanan videoyu siler; orijinal etkilenmez", "Sil") { Frame.clearVideo(ctx); c.setBool("wVideo", c.wVideo, false) }
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 18.dp)) {
        PageHeader("Fotoğraf çerçevesi", "Kendi fotoğraflarınla animasyonlu çerçeve", onBack)
        SettingsList(rows, Modifier.weight(1f))
    }
}
