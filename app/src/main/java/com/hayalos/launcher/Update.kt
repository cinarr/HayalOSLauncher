package com.hayalos.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.provider.Settings
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Güncelleme durumu: GitHub'daki son sürüm ile yüklü sürümü karşılaştırır. Kurulumu Installer yapar. */
object Updates {
    var latest by mutableStateOf<Release?>(null)
    var checking by mutableStateOf(false)
    var error by mutableStateOf("")
    var lastCheck by mutableLongStateOf(0L)

    fun hasNew(): Boolean = latest?.let { isNewer(it.tag, BuildConfig.VERSION_NAME.substringBefore("-")) } ?: false

    suspend fun check() {
        if (checking) return
        checking = true
        val r = withContext(Dispatchers.IO) { fetchLatestRelease() }
        latest = r.first; error = r.second; lastCheck = System.currentTimeMillis()
        checking = false
    }

    /** Yeni sürüm için Android bildirimi (izin yoksa sessizce atlanır). Aynı sürüm için bir kez gönderilir. */
    fun notify(ctx: Context, r: Release) {
        try {
            if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel("updates", "Güncellemeler", NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(ctx, 0, Intent(Intent.ACTION_VIEW, Uri.parse(r.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = Notification.Builder(ctx, "updates").setSmallIcon(ctx.applicationInfo.icon)
                .setContentTitle("HayalOS " + r.tag + " yayınlandı").setContentText(noteSummary(r.body, 2)).setStyle(Notification.BigTextStyle().bigText(noteSummary(r.body, 8)))
                .setContentIntent(open).setAutoCancel(true).build()
            nm.notify(7001, n)
        } catch (_: Exception) {}
    }
}

// ───────────────────────── Sürüm notları ─────────────────────────
data class NoteSection(val title: String, val items: List<String>)

/** "### Başlık" + "- madde" biçimindeki notları bölümlere ayırır. */
fun parseNotes(md: String): List<NoteSection> {
    val out = ArrayList<NoteSection>(); var title = "Notlar"; var cur = ArrayList<String>()
    fun flush() { if (cur.isNotEmpty()) out.add(NoteSection(title, cur)); cur = ArrayList() }
    for (raw in md.lines()) {
        val l = raw.trim()
        when {
            l.startsWith("###") -> { flush(); title = l.trimStart('#').trim() }
            l.startsWith("- ") || l.startsWith("* ") -> cur.add(l.substring(2).trim())
            l.isNotEmpty() && !l.startsWith("#") -> cur.add(l)
        }
    }
    flush(); return out
}

/** CHANGELOG.md içinden tek bir sürümün bölümünü ("## 7.2.0 — tarih") döndürür. */
fun versionSection(md: String, ver: String): String {
    val sb = StringBuilder(); var on = false
    for (l in md.lines()) {
        if (l.startsWith("## ")) { if (on) break; on = l.substring(3).trim().split(' ')[0].trimStart('v') == ver; continue }
        if (on) sb.append(l).append('\n')
    }
    return sb.toString().trim()
}

fun noteSummary(body: String, max: Int): String {
    val items = parseNotes(body).flatMap { s -> s.items.map { (if (s.title.contains("düzelt", true)) "Düzeltme: " else "") + it } }
    return if (items.isEmpty()) "Sürüm notu yok" else items.take(max).joinToString("\n• ", prefix = "• ")
}

fun readChangelog(ctx: Context): String = try { ctx.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() } } catch (_: Exception) { "" }

fun baseVersion(): String = BuildConfig.VERSION_NAME.substringBefore("-")

// ───────────────────────── Uygulama içi kurulum ─────────────────────────
/** Yeni APK'yı yalnızca bu deponun GitHub sürümlerinden indirir, doğrular ve Android'in kendi kurulum onayıyla kurar. */
object Installer {
    enum class Phase { IDLE, DOWNLOADING, INSTALLING, DONE, FAILED, NEED_PERMISSION }
    var phase by mutableStateOf(Phase.IDLE)
    var progress by mutableFloatStateOf(0f)
    var message by mutableStateOf("")

    private const val ACTION = "com.hayalos.launcher.INSTALL_RESULT"
    private const val PREFIX = "https://github.com/cinarr/HayalOSLauncher/releases/download/"
    private var receiverOn = false

    private fun apk(ctx: Context) = java.io.File(ctx.cacheDir, "updates/hayalos-update.apk")

    private fun fail(msg: String) { phase = Phase.FAILED; message = msg }

    suspend fun downloadAndInstall(ctx: Context, r: Release) {
        if (phase == Phase.DOWNLOADING || phase == Phase.INSTALLING) return
        if (!r.assetUrl.startsWith(PREFIX)) { fail("Güncelleme dosyası güvenilir kaynakta değil, kurulmadı."); return }
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            phase = Phase.NEED_PERMISSION
            message = "Önce HayalOS'a \"bu kaynaktan uygulama yükleme\" izni ver, sonra tekrar dene."
            try { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (_: Exception) { message = "Bu cihazda izin ekranı açılamadı: Ayarlar → Güvenlik ve kısıtlamalar → Bilinmeyen kaynaklar bölümünden HayalOS'a izin ver." }
            return
        }
        phase = Phase.DOWNLOADING; progress = 0f; message = ""
        withContext(Dispatchers.IO) { if (download(ctx, r)) install(ctx) }
    }

    private fun download(ctx: Context, r: Release): Boolean {
        val f = apk(ctx); f.parentFile?.mkdirs(); f.delete()
        var conn: java.net.HttpURLConnection? = null
        try {
            conn = (java.net.URL(r.assetUrl).openConnection() as java.net.HttpURLConnection).apply { connectTimeout = 10000; readTimeout = 20000; setRequestProperty("User-Agent", "HayalOS-Updater") }
            if (conn.responseCode != 200) { fail("İndirme başarısız (sunucu yanıtı " + conn.responseCode + ")"); return false }
            if (conn.url.protocol != "https") { fail("Güvenli olmayan yönlendirme, indirme durduruldu."); return false }
            val total = if (conn.contentLengthLong > 0) conn.contentLengthLong else r.assetSize
            if (total > 300L * 1024 * 1024) { fail("Dosya beklenenden çok büyük, indirme durduruldu."); return false }
            val md = java.security.MessageDigest.getInstance("SHA-256")
            var got = 0L
            conn.inputStream.use { ins -> f.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = ins.read(buf); if (n < 0) break
                    out.write(buf, 0, n); md.update(buf, 0, n); got += n
                    if (total > 0) progress = (got.toFloat() / total).coerceIn(0f, 1f)
                }
            } }
            if (r.digest.startsWith("sha256:") && !r.digest.removePrefix("sha256:").equals(md.digest().joinToString("") { "%02x".format(it) }, true)) {
                f.delete(); fail("Dosya özeti uyuşmuyor, güncelleme kurulmadı."); return false
            }
            val info = ctx.packageManager.getPackageArchiveInfo(f.absolutePath, 0)
            val cur = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
            if (info == null || info.packageName != ctx.packageName) { f.delete(); fail("İndirilen dosya HayalOS APK'sı değil."); return false }
            if (info.longVersionCode <= cur.longVersionCode) { f.delete(); fail("İndirilen sürüm yüklü sürümden yeni değil."); return false }
            return true
        } catch (e: Exception) { f.delete(); fail("İndirme sırasında hata: " + (e.message ?: "bağlantı kesildi")); return false }
        finally { conn?.disconnect() }
    }

    private fun install(ctx: Context) {
        try {
            phase = Phase.INSTALLING; message = "Android kurulum onayı bekleniyor…"
            val app = ctx.applicationContext
            ensureReceiver(app)
            val f = apk(ctx)
            val pi = app.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(app.packageName) }
            val id = pi.createSession(params)
            pi.openSession(id).use { s ->
                f.inputStream().use { ins -> s.openWrite("hayalos.apk", 0, f.length()).use { out -> ins.copyTo(out); s.fsync(out) } }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                s.commit(PendingIntent.getBroadcast(app, id, Intent(ACTION).setPackage(app.packageName), flags).intentSender)
            }
        } catch (e: Exception) { fail("Kurulum başlatılamadı: " + (e.message ?: "bilinmeyen hata")) }
    }

    private fun ensureReceiver(app: Context) {
        if (receiverOn) return
        val rc = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                when (val st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                        @Suppress("DEPRECATION") val a = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                        try { if (a != null) { a.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(a) } } catch (e: Exception) { fail("Kurulum onay ekranı açılamadı.") }
                    }
                    PackageInstaller.STATUS_SUCCESS -> { phase = Phase.DONE; message = "Güncelleme kuruldu."; apk(c).delete() }
                    else -> {
                        apk(c).delete()
                        fail(when (st) {
                            PackageInstaller.STATUS_FAILURE_ABORTED -> "Kurulumu onaylamadın, güncelleme yapılmadı."
                            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "İmza uyuşmuyor: yüklü HayalOS farklı bir anahtarla imzalı. Bir kez kaldırıp yeni APK'yı elle kurman gerekir; sonraki güncellemeler uygulama içinden yapılır."
                            PackageInstaller.STATUS_FAILURE_STORAGE -> "Cihazda yeterli depolama alanı yok."
                            else -> "Kurulum başarısız: " + (i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "kod $st")
                        })
                    }
                }
            }
        }
        val f = IntentFilter(ACTION)
        if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(rc, f, Context.RECEIVER_NOT_EXPORTED) else app.registerReceiver(rc, f)
        receiverOn = true
    }
}
