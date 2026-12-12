package com.hayalos.launcher

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// ───────────────────────── Katalog ─────────────────────────
/**
 * HayStore kaydı. [repo] doluysa uygulama o GitHub deposunun son sürümünden doğrudan kurulabilir;
 * [play] doluysa Google Play sayfası açılabilir. Paket adları ve depolar yayımlandıkları kaynaklardan alınmıştır.
 */
data class MarketApp(
    val id: String, val name: String, val pkg: String, val desc: String, val cat: String, val tv: Boolean, val license: String,
    val repo: String = "", val prefer: String = "", val play: Boolean = true, val note: String = ""
)

val MarketCats = listOf("Video", "Yayın", "Oyun", "Tarayıcı", "Araçlar", "Ağ")

val MarketCatalog = listOf(
    MarketApp("smarttube", "SmartTube", "org.smarttube.stable", "Android TV için kumandayla rahat kullanılan YouTube istemcisi.", "Video", true, "GPL-3.0", repo = "yuliskov/SmartTube", prefer = "stable", play = false,
        note = "YouTube'un resmî uygulaması değildir; üçüncü taraf açık kaynak bir istemcidir."),
    MarketApp("newpipe", "NewPipe", "org.schabi.newpipe", "Hafif, açık kaynaklı YouTube arayüzü; arka planda oynatma ve indirme.", "Video", false, "GPL-3.0", repo = "TeamNewPipe/NewPipe", play = false,
        note = "TV kumandasıyla kullanım sınırlıdır; YouTube'un resmî uygulaması değildir."),
    MarketApp("jellyfin", "Jellyfin", "org.jellyfin.androidtv", "Kendi Jellyfin medya sunucunun film, dizi ve müziklerini TV'de açar.", "Video", true, "GPL-2.0", repo = "jellyfin/jellyfin-androidtv"),
    MarketApp("kodi", "Kodi", "org.xbmc.kodi", "Yerel dosyalar ve ağ paylaşımları için medya merkezi.", "Video", true, "GPL-2.0"),
    MarketApp("vlc", "VLC", "org.videolan.vlc", "Hemen her ses ve video biçimini oynatan çok biçimli oynatıcı.", "Video", true, "GPL-2.0"),
    MarketApp("justplayer", "Just Player", "com.brouken.player", "Sade, ExoPlayer tabanlı video oynatıcı.", "Video", true, "GPL-3.0"),
    MarketApp("plex", "Plex", "com.plexapp.android", "Kendi Plex sunucundaki kitaplığı TV'de açar.", "Video", true, "Resmî uygulama"),
    MarketApp("netflix", "Netflix", "com.netflix.ninja", "Netflix'in Android TV uygulaması.", "Yayın", true, "Resmî uygulama", note = "Abonelik gerekir. HayStore yalnızca Play Store sayfasını açar."),
    MarketApp("youtube", "YouTube", "com.google.android.youtube.tv", "YouTube'un Android TV uygulaması.", "Yayın", true, "Resmî uygulama"),
    MarketApp("prime", "Prime Video", "com.amazon.amazonvideo.livingroom", "Amazon Prime Video'nun Android TV uygulaması.", "Yayın", true, "Resmî uygulama", note = "Abonelik gerekir."),
    MarketApp("disney", "Disney+", "com.disney.disneyplus", "Disney+ uygulaması.", "Yayın", true, "Resmî uygulama", note = "Abonelik gerekir."),
    MarketApp("spotify", "Spotify", "com.spotify.tv.android", "Spotify'ın Android TV uygulaması.", "Yayın", true, "Resmî uygulama"),
    MarketApp("twitch", "Twitch", "tv.twitch.android.app", "Twitch canlı yayınları.", "Yayın", true, "Resmî uygulama"),
    MarketApp("lemuroid", "Lemuroid", "com.swordfish.lemuroid", "Retro oyun emülatörü; kendi yasal oyun dosyalarınla gamepad ve kumandayla oynanır.", "Oyun", true, "GPL-3.0", repo = "Swordfish90/Lemuroid",
        note = "Oyun dosyaları (ROM) uygulamayla gelmez; yalnızca sahip olduğun yasal dosyaları kullan."),
    MarketApp("moonlight", "Moonlight", "com.limelight", "Bilgisayarındaki oyunları ağ üzerinden TV'ye yayınlar (NVIDIA / Sunshine).", "Oyun", true, "GPL-3.0"),
    MarketApp("steamlink", "Steam Link", "com.valvesoftware.steamlink", "Steam kitaplığını yerel ağdan TV'ye aktarır.", "Oyun", true, "Resmî uygulama"),
    MarketApp("tvbro", "TV Bro", "com.phlox.tvwebbrowser", "Kumandayla kullanılmak için tasarlanmış web tarayıcısı.", "Tarayıcı", true, "Açık kaynak", repo = "truefedex/tv-bro"),
    MarketApp("downloader", "Downloader", "com.esaba.downloader", "Adresten dosya indirme aracı; TV'de APK indirmek için yaygın kullanılır.", "Araçlar", true, "Ücretsiz"),
    MarketApp("localsend", "LocalSend", "org.localsend.localsend_app", "Aynı ağdaki cihazlar arasında şifreli dosya paylaşımı.", "Araçlar", true, "Apache-2.0"),
    MarketApp("keymapper", "Key Mapper", "io.github.sds100.keymapper", "Kumanda ve gamepad tuşlarını yeniden eşler.", "Araçlar", true, "GPL-3.0"),
    MarketApp("aerial", "Aerial Views", "com.neilturner.aerialviews", "Havadan çekilmiş videolardan ekran koruyucu.", "Araçlar", true, "Açık kaynak"),
    MarketApp("tailscale", "Tailscale", "com.tailscale.ipn", "Cihazlarını güvenli özel ağda birleştiren VPN.", "Ağ", true, "BSD-3-Clause"),
    MarketApp("openvpn", "OpenVPN", "de.blinkt.openvpn", "OpenVPN profilleriyle VPN bağlantısı.", "Ağ", true, "GPL-2.0")
)

// ───────────────────────── Saf yardımcılar (JVM'de test edilir) ─────────────────────────
data class GhAsset(val name: String, val size: Long, val url: String, val digest: String)
data class GhRelease(val tag: String, val assets: List<GhAsset>)

/** GitHub "releases/latest" yanıtını okur; etiket yoksa null. */
fun parseGhRelease(json: String): GhRelease? = try {
    val o = org.json.JSONObject(json)
    val tag = if (o.isNull("tag_name")) "" else o.getString("tag_name")
    if (tag.isBlank()) null else {
        val arr = o.optJSONArray("assets"); val out = ArrayList<GhAsset>()
        if (arr != null) for (i in 0 until arr.length()) {
            val a = arr.getJSONObject(i)
            out.add(GhAsset(a.optString("name"), a.optLong("size"), a.optString("browser_download_url"), if (a.isNull("digest")) "" else a.getString("digest")))
        }
        GhRelease(tag, out)
    }
} catch (_: Exception) { null }

/** Dosya adının işaret ettiği işlemci mimarisi; belirtmiyorsa null. */
fun nameAbi(name: String): String? {
    val n = name.lowercase()
    return when {
        Regex("x86_64|x64|amd64").containsMatchIn(n) -> "x86_64"
        Regex("arm64|aarch64|v8a").containsMatchIn(n) -> "arm64-v8a"
        Regex("armeabi|armv7|v7a").containsMatchIn(n) -> "armeabi-v7a"
        Regex("x86|i386").containsMatchIn(n) -> "x86"
        else -> null
    }
}

/**
 * Sürüm dosyaları arasından cihaza uyan APK'yı seçer: hata ayıklama/kaynak dosyaları elenir, [prefer] ile eşleşenler öne alınır,
 * cihazın mimarileri sırayla denenir, yoksa "universal" ya da mimari belirtmeyen dosya. Uygun dosya yoksa null.
 */
fun pickApk(assets: List<GhAsset>, abis: List<String>, prefer: String = ""): GhAsset? {
    val bad = Regex("debug|sources|unsigned|nightly|[-_.]test|\\.aab", RegexOption.IGNORE_CASE)
    var c = assets.filter { it.name.endsWith(".apk", true) && !bad.containsMatchIn(it.name) && it.url.startsWith("https://") }
    if (prefer.isNotBlank()) { val p = Regex(prefer, RegexOption.IGNORE_CASE); val m = c.filter { p.containsMatchIn(it.name) }; if (m.isNotEmpty()) c = m }
    if (c.isEmpty()) return null
    for (abi in abis) c.firstOrNull { nameAbi(it.name) == abi }?.let { return it }
    c.firstOrNull { it.name.contains("universal", true) }?.let { return it }
    return c.firstOrNull { nameAbi(it.name) == null }
}

/** GitHub'ın verdiği "sha256:…" özeti yoksa doğrulama atlanır; varsa eşleşmesi gerekir. */
fun digestOk(expected: String, actualHex: String): Boolean = !expected.startsWith("sha256:") || expected.removePrefix("sha256:").equals(actualHex, true)

/** "32.80s" / "v1.2.3" gibi etiketlerden yalnızca sayısal sürümü alır. */
fun normVer(s: String): String = Regex("\\d+(?:\\.\\d+)*").find(s)?.value ?: ""

/** Etiket, yüklü sürüm adından yeni mi? Biri okunamazsa false (yanlış "güncelleme var" demez). */
fun hasNewer(tag: String, installedName: String): Boolean {
    val a = normVer(tag); val b = normVer(installedName)
    return a.isNotEmpty() && b.isNotEmpty() && isNewer(a, b)
}

/** İndirme yalnızca GitHub'ın kendi alan adlarından yapılır. */
fun trustedHost(host: String): Boolean = host == "github.com" || host.endsWith(".github.com") || host.endsWith(".githubusercontent.com")

fun filterMarket(all: List<MarketApp>, tab: String, q: String, installedPkgs: Set<String>): List<MarketApp> {
    val tokens = q.lowercase().split(' ').filter { it.isNotBlank() }
    return all.filter { a ->
        val inTab = when (tab) { "Tümü" -> true; "Kurulu" -> a.pkg in installedPkgs; else -> a.cat == tab }
        inTab && tokens.all { t -> (a.name + " " + a.desc + " " + a.pkg + " " + a.cat).lowercase().contains(t) }
    }
}

enum class MPhase { IDLE, RESOLVING, DOWNLOADING, INSTALLING, DONE, FAILED }
data class MSt(val phase: MPhase = MPhase.IDLE, val progress: Float = 0f, val msg: String = "")

/** Kartın alt satırı: işlem durumu, güncelleme, kurulu sürüm ya da kategori/lisans. */
fun marketStatus(app: MarketApp, inst: Pair<Long, String>?, updTag: String?, st: MSt): String = when {
    st.phase == MPhase.RESOLVING -> "Sürüm aranıyor…"
    st.phase == MPhase.DOWNLOADING -> "İndiriliyor %" + (st.progress * 100).toInt()
    st.phase == MPhase.INSTALLING -> "Android onayı bekleniyor…"
    st.phase == MPhase.FAILED -> "Başarısız: " + st.msg
    updTag != null -> "Güncelleme var (" + updTag + ")"
    inst != null -> "Kurulu" + (if (inst.second.isNotBlank()) " • v" + inst.second else "")
    else -> app.cat + " • " + app.license + (if (app.tv) " • TV uyumlu" else "")
}

// ───────────────────────── Yükleyici ─────────────────────────
object Market {
    val states = mutableStateMapOf<String, MSt>()
    val latest = mutableStateMapOf<String, String>()
    var rev by mutableIntStateOf(0)
    var checking by mutableStateOf(false)
    var checkMsg by mutableStateOf("")

    private const val ACTION = "com.hayalos.launcher.MARKET_RESULT"
    private val sessions = java.util.concurrent.ConcurrentHashMap<Int, String>()
    private var receiverOn = false
    @Volatile private var busy: String? = null

    fun st(id: String): MSt = states[id] ?: MSt()
    private fun put(id: String, p: MPhase, prog: Float = 0f, m: String = "") { states[id] = MSt(p, prog, m) }
    private fun end(id: String, p: MPhase, m: String) { states[id] = MSt(p, 0f, m); if (busy == id) busy = null }

    fun installed(ctx: Context, pkg: String): Pair<Long, String>? = try {
        val i = ctx.packageManager.getPackageInfo(pkg, 0); i.longVersionCode to (i.versionName ?: "")
    } catch (_: Exception) { null }

    /** Yeni sürüm etiketi varsa ve yüklü sürümden yeniyse etiketi döndürür. */
    fun updateTag(app: MarketApp, inst: Pair<Long, String>?): String? {
        val t = latest[app.id] ?: return null
        return if (inst != null && hasNewer(t, inst.second)) t else null
    }

    fun launch(ctx: Context, pkg: String): Boolean = try {
        val pm = ctx.packageManager
        val i = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
        if (i == null) false else { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }
    } catch (_: Exception) { false }

    fun openPlay(ctx: Context, pkg: String): Boolean = listOf("market://details?id=$pkg", "https://play.google.com/store/apps/details?id=$pkg").any { u ->
        try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (_: Exception) { false }
    }

    private fun fetchRelease(repo: String): GhRelease? {
        var c: HttpURLConnection? = null
        return try {
            c = (URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000; readTimeout = 15000
                setRequestProperty("Accept", "application/vnd.github+json"); setRequestProperty("User-Agent", "HayalOS-HayStore")
            }
            if (c.responseCode != 200) null else parseGhRelease(c.inputStream.bufferedReader().use { it.readText() })
        } catch (_: Exception) { null } finally { c?.disconnect() }
    }

    /** Kuruluysa GitHub'daki son sürüm etiketlerini okur; "Güncelleme var" bilgisi buradan gelir. */
    suspend fun checkUpdates(ctx: Context) {
        if (checking) return
        checking = true; checkMsg = ""
        val targets = MarketCatalog.filter { it.repo.isNotBlank() && installed(ctx, it.pkg) != null }
        val r = withContext(Dispatchers.IO) {
            var ok = 0; var bad = 0
            targets.forEach { a -> val rel = fetchRelease(a.repo); if (rel != null) { latest[a.id] = rel.tag; ok++ } else bad++ }
            ok to bad
        }
        checkMsg = when {
            targets.isEmpty() -> "GitHub'dan kurulu uygulama yok."
            r.second > 0 -> "${r.first} uygulama denetlendi, ${r.second} tanesi için GitHub'a ulaşılamadı."
            else -> "${r.first} uygulama denetlendi."
        }
        checking = false
        rev++
    }

    suspend fun install(ctx: Context, app: MarketApp) {
        if (app.repo.isBlank()) return
        val ph = st(app.id).phase
        if (ph == MPhase.RESOLVING || ph == MPhase.DOWNLOADING || ph == MPhase.INSTALLING) return
        if (busy != null) { put(app.id, MPhase.FAILED, 0f, "Başka bir kurulum sürüyor, bitince tekrar dene."); return }
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            put(app.id, MPhase.FAILED, 0f, "Önce HayalOS'a \"bu kaynaktan uygulama yükleme\" izni ver, sonra tekrar dene.")
            try { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (_: Exception) { put(app.id, MPhase.FAILED, 0f, "İzin ekranı açılamadı: Ayarlar → Güvenlik ve kısıtlamalar → Bilinmeyen kaynaklar bölümünden HayalOS'a izin ver.") }
            return
        }
        busy = app.id
        withContext(Dispatchers.IO) { doInstall(ctx.applicationContext, app) }
    }

    private fun doInstall(ctx: Context, app: MarketApp) {
        put(app.id, MPhase.RESOLVING, 0f)
        val rel = fetchRelease(app.repo) ?: return end(app.id, MPhase.FAILED, "GitHub'dan sürüm bilgisi alınamadı (bağlantı ya da istek sınırı).")
        latest[app.id] = rel.tag
        val asset = pickApk(rel.assets, Build.SUPPORTED_ABIS.toList(), app.prefer)
            ?: return end(app.id, MPhase.FAILED, "Bu sürümde cihazına uygun APK yok" + (if (app.play) "; Play Store'da aç seçeneğini dene." else "."))
        val f = File(ctx.cacheDir, "market/" + app.id + ".apk"); f.parentFile?.mkdirs(); f.delete()
        if (!download(app, asset, f)) return
        val info = ctx.packageManager.getPackageArchiveInfo(f.absolutePath, 0)
        if (info == null || info.packageName != app.pkg) { f.delete(); return end(app.id, MPhase.FAILED, "İndirilen dosya beklenen uygulama değil (" + (info?.packageName ?: "geçersiz APK") + "), kurulmadı.") }
        val cur = installed(ctx, app.pkg)
        if (cur != null && info.longVersionCode <= cur.first) { f.delete(); return end(app.id, MPhase.DONE, "Yüklü sürüm zaten güncel.") }
        commit(ctx, app, f)
    }

    private fun download(app: MarketApp, a: GhAsset, f: File): Boolean {
        var c: HttpURLConnection? = null
        try {
            if (!trustedHost(URL(a.url).host)) { end(app.id, MPhase.FAILED, "İndirme adresi güvenilir kaynakta değil."); return false }
            c = (URL(a.url).openConnection() as HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 30000; instanceFollowRedirects = true; setRequestProperty("User-Agent", "HayalOS-HayStore") }
            if (c.responseCode != 200) { end(app.id, MPhase.FAILED, "İndirme başarısız (sunucu yanıtı " + c.responseCode + ")."); return false }
            if (c.url.protocol != "https" || !trustedHost(c.url.host)) { end(app.id, MPhase.FAILED, "Güvenli olmayan yönlendirme, indirme durduruldu."); return false }
            val total = if (c.contentLengthLong > 0) c.contentLengthLong else a.size
            if (total > 400L * 1024 * 1024) { end(app.id, MPhase.FAILED, "Dosya beklenenden çok büyük, indirme durduruldu."); return false }
            val md = java.security.MessageDigest.getInstance("SHA-256")
            var got = 0L; var shown = 0f
            c.inputStream.use { ins -> f.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = ins.read(buf); if (n < 0) break
                    out.write(buf, 0, n); md.update(buf, 0, n); got += n
                    if (total > 0) { val p = (got.toFloat() / total).coerceIn(0f, 1f); if (p - shown >= 0.01f) { shown = p; put(app.id, MPhase.DOWNLOADING, p) } }
                }
            } }
            if (!digestOk(a.digest, md.digest().joinToString("") { "%02x".format(it) })) { f.delete(); end(app.id, MPhase.FAILED, "Dosya özeti uyuşmuyor, kurulmadı."); return false }
            return true
        } catch (e: Exception) { f.delete(); end(app.id, MPhase.FAILED, "İndirme sırasında hata: " + (e.message ?: "bağlantı kesildi")); return false }
        finally { c?.disconnect() }
    }

    private fun commit(ctx: Context, app: MarketApp, f: File) {
        try {
            put(app.id, MPhase.INSTALLING, 1f)
            ensureReceiver(ctx)
            val pi = ctx.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(app.pkg) }
            val id = pi.createSession(params); sessions[id] = app.id
            pi.openSession(id).use { s ->
                f.inputStream().use { ins -> s.openWrite("app.apk", 0, f.length()).use { out -> ins.copyTo(out); s.fsync(out) } }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                s.commit(PendingIntent.getBroadcast(ctx, id, Intent(ACTION).setPackage(ctx.packageName), flags).intentSender)
            }
        } catch (e: Exception) { end(app.id, MPhase.FAILED, "Kurulum başlatılamadı: " + (e.message ?: "bilinmeyen hata")) }
    }

    private fun ensureReceiver(app: Context) {
        if (receiverOn) return
        val rc = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val sid = i.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
                val id = sessions[sid] ?: return
                when (val st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
                    PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                        @Suppress("DEPRECATION") val a = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                        try { if (a != null) { a.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(a) } } catch (_: Exception) { end(id, MPhase.FAILED, "Kurulum onay ekranı açılamadı.") }
                    }
                    PackageInstaller.STATUS_SUCCESS -> { sessions.remove(sid); File(c.cacheDir, "market/$id.apk").delete(); end(id, MPhase.DONE, "Kuruldu."); rev++ }
                    else -> {
                        sessions.remove(sid); File(c.cacheDir, "market/$id.apk").delete()
                        end(id, MPhase.FAILED, when (st) {
                            PackageInstaller.STATUS_FAILURE_ABORTED -> "Kurulumu onaylamadın, uygulama kurulmadı."
                            PackageInstaller.STATUS_FAILURE_CONFLICT, PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "Yüklü sürüm farklı bir anahtarla imzalı (ör. Play Store sürümü). Önce Kaldır'ı kullan, sonra tekrar kur."
                            PackageInstaller.STATUS_FAILURE_STORAGE -> "Cihazda yeterli depolama alanı yok."
                            PackageInstaller.STATUS_FAILURE_BLOCKED -> "Kurulum cihaz ya da ebeveyn denetimi tarafından engellendi."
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

// ───────────────────────── Arayüz ─────────────────────────
private fun tabIcon(t: String): ImageVector = when (t) {
    "Tümü" -> Icons.Rounded.Apps; "Kurulu" -> Icons.Rounded.CheckCircle; "Video" -> Icons.Rounded.Movie; "Yayın" -> Icons.Rounded.LiveTv
    "Oyun" -> Icons.Rounded.SportsEsports; "Tarayıcı" -> Icons.Rounded.Public; "Araçlar" -> Icons.Rounded.Build; else -> Icons.Rounded.VpnKey
}

@Composable
fun MarketPage(ui: UiCtx, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf("Tümü") }
    var q by remember { mutableStateOf("") }
    var askQ by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<MarketApp?>(null) }
    val rev = Market.rev
    val inst = remember(rev, Market.states.values.count { it.phase == MPhase.DONE }) { MarketCatalog.associate { it.id to Market.installed(ctx, it.pkg) } }
    val pk = MarketCatalog.filter { inst[it.id] != null }.map { it.pkg }.toSet()
    val list = filterMarket(MarketCatalog, tab, q, pk)
    val icons = remember(ui.apps) { ui.apps.associate { it.pkg to it.icon } }
    Column(Modifier.fillMaxSize().padding(horizontal = 30.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageHeader("HayStore", "Açık kaynaklı ve resmî TV uygulamaları • kurulum her zaman Android onayıyla", onBack)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Tümü", "Kurulu") + MarketCats) { t -> GlassButton(t + (if (t == "Kurulu") " (" + pk.size + ")" else ""), tabIcon(t), selected = tab == t) { tab = t } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassButton(if (q.isBlank()) "Ara" else "Ara: $q", Icons.Rounded.Search) { askQ = true }
            GlassButton(if (Market.checking) "Denetleniyor…" else "Güncellemeleri denetle", Icons.Rounded.SystemUpdate) { if (!Market.checking) scope.launch { Market.checkUpdates(ctx) } }
            if (Market.checkMsg.isNotBlank()) Text(Market.checkMsg, color = Ink.muted, fontSize = 11.sp)
        }
        if (list.isEmpty()) Text(if (tab == "Kurulu") "Katalogdaki uygulamalardan hiçbiri kurulu değil." else "Bu filtrede uygulama yok.", color = Ink.muted, fontSize = 13.sp)
        else LazyVerticalGrid(GridCells.Adaptive(270.dp), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(4.dp)) {
            items(list, key = { it.id }) { app ->
                val i = inst[app.id]
                MarketCard(app, icons[app.pkg], Market.st(app.id), marketStatus(app, i, Market.updateTag(app, i), Market.st(app.id))) { detail = app }
            }
        }
        Text("Doğrudan kurulum yalnızca listedeki projelerin kendi GitHub sürümlerinden yapılır; paket adı ve (GitHub verirse) SHA-256 özeti doğrulanır. Play Store düğmeleri resmî mağazayı açar.", color = Ink.muted, fontSize = 10.sp)
    }
    if (askQ) TextEditDialog("Uygulama ara", "Ad, açıklama ya da paket adı", q, { q = it }, { askQ = false })
    detail?.let { app ->
        val i = inst[app.id]
        MarketDetail(app, icons[app.pkg], i, Market.updateTag(app, i)) { detail = null }
    }
}

@Composable
private fun MarketCard(app: MarketApp, icon: ImageBitmap?, st: MSt, status: String, onClick: () -> Unit) {
    val h = LocalHues.current
    FocusBox(Modifier.fillMaxWidth().height(112.dp), RoundedCornerShape(16.dp), onClick = onClick) {
        Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(h.a.copy(alpha = 0.9f), h.b.copy(alpha = 0.9f)))), Alignment.Center) {
                if (icon != null) Image(icon, app.name, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                else Text(app.name.take(1), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(app.name, color = Ink.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.desc, color = Ink.muted, fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(status, color = if (st.phase == MPhase.FAILED) Color(0xFFFF6B6B) else h.a, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (st.phase == MPhase.DOWNLOADING) LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth().height(3.dp), color = h.a, trackColor = Color(0x33FFFFFF))
            }
        }
    }
}

private class MAct(val label: String, val icon: ImageVector, val run: () -> Unit)

@Composable
private fun MarketDetail(app: MarketApp, icon: ImageBitmap?, inst: Pair<Long, String>?, updTag: String?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val h = LocalHues.current
    val st = Market.st(app.id)
    val working = st.phase == MPhase.RESOLVING || st.phase == MPhase.DOWNLOADING || st.phase == MPhase.INSTALLING
    val acts = ArrayList<MAct>()
    if (!working) {
        if (inst != null) {
            acts.add(MAct("Aç", Icons.Rounded.PlayArrow) { if (!Market.launch(ctx, app.pkg)) Toast.makeText(ctx, "Uygulama açılamadı", Toast.LENGTH_SHORT).show() })
            if (updTag != null && app.repo.isNotBlank()) acts.add(MAct("Güncelle", Icons.Rounded.SystemUpdate) { scope.launch { Market.install(ctx, app) } })
            acts.add(MAct("Kaldır", Icons.Rounded.Delete) { uninstall(ctx, app.pkg) })
        } else if (app.repo.isNotBlank()) acts.add(MAct("Kur (GitHub)", Icons.Rounded.Download) { scope.launch { Market.install(ctx, app) } })
        if (app.play) acts.add(MAct("Play Store'da aç", Icons.Rounded.Store) { if (!Market.openPlay(ctx, app.pkg)) Toast.makeText(ctx, "Bu cihazda Play Store yok", Toast.LENGTH_LONG).show() })
    }
    acts.add(MAct("Kapat", Icons.Rounded.Close) { onClose() })
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(150); try { fr.requestFocus() } catch (_: Exception) {} }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.width(520.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF2101828)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(h.a.copy(alpha = 0.9f), h.b.copy(alpha = 0.9f)))), Alignment.Center) {
                    if (icon != null) Image(icon, app.name, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) else Text(app.name.take(1), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(12.dp))
                Column { Text(app.name, color = Ink.text, fontSize = 20.sp, fontWeight = FontWeight.Bold); Text(app.pkg, color = Ink.muted, fontSize = 10.sp) }
            }
            Text(app.desc, color = Ink.text, fontSize = 13.sp)
            Text("Kategori: " + app.cat + " • Lisans: " + app.license + (if (app.tv) " • TV için uygun" else " • TV'de sınırlı") + "\nKaynak: " +
                (if (app.repo.isNotBlank()) "github.com/" + app.repo else "") + (if (app.repo.isNotBlank() && app.play) " ve " else "") + (if (app.play) "Google Play" else ""), color = Ink.muted, fontSize = 11.sp)
            if (app.note.isNotBlank()) Text(app.note, color = Color(0xFFFFC21A), fontSize = 11.sp)
            Text(marketStatus(app, inst, updTag, st), color = if (st.phase == MPhase.FAILED) Color(0xFFFF6B6B) else h.a, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            if (st.phase == MPhase.DOWNLOADING) LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth().height(5.dp), color = h.a, trackColor = Color(0x33FFFFFF))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                acts.forEachIndexed { idx, a -> GlassButton(a.label, a.icon, if (idx == 0) Modifier.focusRequester(fr) else Modifier) { a.run() } }
            }
        }
    }
}
